package com.yinaicheng.mysql; // 声明包名为 com.yinaicheng.mysql

import java.util.Arrays; // 引入 Arrays 工具类，用于构建列表
import java.util.List;   // 引入 List 接口，用于存储活跃事务 ID 列表

/**
 * 演示：MySQL 可重复读 (Repeatable Read, RR) 的底层原理
 * 核心技术：MVCC (多版本并发控制)，由 Undo Log (回滚日志) 和 Read View (读视图) 组成。
 */
public class MvccRepeatableReadDemo { // 定义演示主类

    /**
     * 内部类：模拟 Undo Log 版本链中的一个节点（即数据的一行历史版本）
     */
    static class UndoLogVersion { // 静态内部类，表示数据的历史版本
        int trxId;           // 记录是哪个事务 ID 产生了当前这行数据版本
        String value;        // 当前这行数据版本中实际存储的业务数据值
        UndoLogVersion next; // 回滚指针(roll_pointer)，指向更老的一个历史版本，从而形成链表

        public UndoLogVersion(int trxId, String value, UndoLogVersion next) { // 构造方法，用于初始化版本对象
            this.trxId = trxId; // 初始化产生该版本的事务 ID
            this.value = value; // 初始化该版本的业务数据值
            this.next = next;   // 初始化指向下一个老版本的指针
        }
    }

    /**
     * 内部类：模拟 Read View (读视图)
     * 关键八股文知识点：RR 级别下，事务在第一次 SELECT 时生成 Read View，并在整个事务期间复用。
     */
    static class ReadView { // 静态内部类，表示读视图对象
        int creatorTrxId;       // 记录是谁（当前事务的 ID）创建了这个 Read View
        List<Integer> mIds;     // 核心字段：记录在生成这个 Read View 的那一刻，MySQL 内部所有还【活跃（未提交）】的读写事务的 ID 列表
        int minLimitId;         // 活跃事务列表 (mIds) 中的最小事务 ID，小于它的事务都已经提交了
        int maxLimitId;         // 系统将要分配给下一个新事务的 ID（也就是当前最大事务 ID + 1），大于等于它的事务在生成 Read View 时还没开始

        public ReadView(int creatorTrxId, List<Integer> mIds, int maxLimitId) { // 构造方法，初始化 Read View
            this.creatorTrxId = creatorTrxId; // 记录创建者的事务 ID
            this.mIds = mIds;                 // 保存生成时刻的活跃事务 ID 列表
            // 计算最小活跃事务 ID，如果活跃列表为空，则等于 maxLimitId
            this.minLimitId = mIds.isEmpty() ? maxLimitId : mIds.stream().min(Integer::compareTo).get();
            this.maxLimitId = maxLimitId;     // 保存生成时刻的最大事务 ID 的下一个 ID
        }

        /**
         * 核心算法：判断某一个数据版本对当前的 Read View 是否可见
         */
        public boolean isVisible(int versionTrxId) { // 传入的是某个 Undo Log 版本上的事务 ID
            // 规则1：如果这个版本的事务 ID 等于创建该 Read View 的事务 ID，说明是自己修改的
            if (versionTrxId == creatorTrxId) { 
                return true; // 自己改的当然对自己可见
            }
            // 规则2：如果这个版本的事务 ID 小于活跃事务的最小值 (minLimitId)
            if (versionTrxId < minLimitId) {
                return true; // 说明产生该版本的事务在生成 Read View 前就已经提交了，所以绝对可见
            }
            // 规则3：如果这个版本的事务 ID 大于等于生成时刻的 maxLimitId
            if (versionTrxId >= maxLimitId) {
                return false; // 说明产生该版本的事务是在当前 Read View 生成【之后】才开启的，属于未来事务，绝对不可见
            }
            // 规则4：如果这个版本的事务 ID 介于 minLimitId 和 maxLimitId 之间
            if (mIds.contains(versionTrxId)) { // 需要判断它是否在活跃列表中
                return false; // 如果在，说明生成 Read View 时该事务还没提交，不能读到它的数据，不可见
            } else {
                return true;  // 如果不在，说明生成 Read View 时该事务已经提交了，可见
            }
        }
    }

    /**
     * 模拟查询操作：顺着 Undo Log 版本链，结合 Read View 寻找对当前事务可见的数据版本
     */
    public static String query(UndoLogVersion head, ReadView readView) { // 传入版本链的头节点和当前的 Read View
        UndoLogVersion currentVersion = head; // 从版本链的最前面（最新版本）开始找起
        while (currentVersion != null) { // 只要版本链还没遍历完
            // 调用核心算法，判断当前正在看的这个版本是否对当前事务可见
            if (readView.isVisible(currentVersion.trxId)) { 
                return currentVersion.value; // 如果可见，立刻返回这个版本的值
            }
            currentVersion = currentVersion.next; // 如果不可见，顺着 next (回滚指针) 继续看更老的一个版本
        }
        return "记录不存在"; // 如果遍历完了都没找到可见的版本，说明对该事务来说记录不存在
    }

    public static void main(String[] args) { // 主程序入口，用于模拟并运行
        System.out.println("=== MySQL RR 隔离级别底层原理模拟 (MVCC) ==="); // 打印标题

        // 步骤1：模拟之前已经有一个事务（假设 trxId=10）插入了一条数据并已经提交
        // 这是一切的初始状态。
        UndoLogVersion version1 = new UndoLogVersion(10, "余额: 100", null); 
        
        // 步骤2：模拟两个并发事务 A (trxId=100) 和 B (trxId=200) 同时开启
        // 此时系统里的活跃（未提交）事务就是 100 和 200，下一个新事务 ID 将会是 201
        
        // 步骤3：事务 A 执行第一次查询，在 RR 级别下，此时生成 Read View 并一直复用！
        // 此时活跃事务 mIds 包含 [100, 200]，下一个事务 ID maxLimitId=201
        ReadView readViewA = new ReadView(100, Arrays.asList(100, 200), 201); 
        
        System.out.println("\n[1] 事务 A 第一次查询:"); // 打印动作日志
        String result1 = query(version1, readViewA); // 事务 A 查询最新链表头(此时是 version1)
        System.out.println(" -> 结果: " + result1); // 毫无疑问，结果是 "余额: 100"

        // 步骤4：事务 B (trxId=200) 执行了更新操作，把余额改成 200，但【还没有 COMMIT 提交】
        // 这时会产生一个新的版本，并且其 next 指向老版本 version1，版本链形成！
        UndoLogVersion version2 = new UndoLogVersion(200, "余额: 200", version1); 
        
        System.out.println("\n[2] 事务 B 将余额修改为 200 (未提交)，Undo Log 产生新版本..."); // 打印动作日志

        // 步骤5：事务 A 执行第二次查询。注意：RR 级别下依然【复用】之前的 readViewA
        System.out.println("\n[3] 事务 A 第二次查询:"); // 打印动作日志
        String result2 = query(version2, readViewA); // 传入链表新头节点 version2 和 旧的 readViewA
        System.out.println(" -> 结果: " + result2 + " (没有读到事务 B 的未提交数据，防止了脏读)"); 

        // 步骤6：事务 B 现在执行了 COMMIT 提交操作！
        System.out.println("\n[4] 事务 B 执行 COMMIT 提交了它的修改！"); // 打印动作日志

        // 步骤7：事务 A 执行第三次查询。这是最核心的八股文考点！
        // 即使 B 已经提交，但在 RR 级别下，A 还是复用最初的 readViewA，所以依然读不到 B 的修改。
        System.out.println("\n[5] 事务 A 第三次查询:"); // 打印动作日志
        String result3 = query(version2, readViewA); // 依然传入 version2 和 旧的 readViewA
        System.out.println(" -> 结果: " + result3 + " (依然是 100，没有读到事务 B 的已提交数据，实现了可重复读！)"); 
    }
}
