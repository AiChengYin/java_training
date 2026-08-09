package com.yinaicheng.concurrent.threadlocal; // 定义包名，规范归档于 concurrent.threadlocal 目录下

import java.util.concurrent.ExecutorService; // 引入线程池接口
import java.util.concurrent.Executors; // 引入线程池工厂工具类
import java.util.concurrent.TimeUnit; // 引入时间单位类

/**




 * 【八股文核心精讲】ThreadLocal 底层原理、弱引用与内存泄漏（Memory Leak）排查及规避演示类
 *
 * 本 Demo 旨在通过纯 Java 原生逻辑模拟与真实场景演示，彻底讲透四大面试核心难题：
 * 1. ThreadLocal 底层存储模型（Thread 内部持有 ThreadLocalMap，Key 为弱引用 WeakReference）。
 * 2. 内存泄漏的底层引用链成因（Thread -> ThreadLocalMap -> Entry -> Value 强引用链）。
 * 3. 为什么 Key 要设计为弱引用？（配合启发式清理 expungeStaleEntry 尽最大努力兜底）。
 * 4. 线程池复用场景下的【脏数据读取】与【内存泄漏】问题，以及标准最佳实践（try...finally -> remove()）。
 */
public class ThreadLocalMemoryLeakDemo { // 声明主演示类

    // 声明一个静态的 ThreadLocal 变量用于存放用户会话信息（规范：private static final 修饰）
    private static final ThreadLocal<UserContext> USER_CONTEXT_HOLDER = new ThreadLocal<>(); // 初始化 ThreadLocal 容器

    /**
     * 模拟一个占用较大内存的对象（用于清晰观察内存泄漏与脏数据）
     */
    static class UserContext { // 用户上下文实体类
        private final String userId; // 用户 ID 属性
        private final String userName; // 用户姓名属性
        private final byte[] mockBigData; // 模拟占用 1MB 堆内存的字节数组

        // 构造方法
        public UserContext(String userId, String userName) { // 全参构造器
            this.userId = userId; // 初始化 userId
            this.userName = userName; // 初始化 userName
            this.mockBigData = new byte[1024 * 1024]; // 分配 1MB 内存模拟大对象
        } // 构造器结束

        // 重写 toString 便于控制台格式化打印
        @Override // 覆写注解
        public String toString() { // toString 方法
            return String.format("UserContext{userId='%s', userName='%s', 占用内存=1MB}", this.userId, this.userName); // 返回格式化描述
        } // toString 结束
    } // UserContext 内部类结束

    /**
     * 程序运行主入口
     */
    public static void main(String[] args) throws InterruptedException { // 主入口 main 方法
        // 打印分界线与标题
        System.out.println("================================================================================"); // 分割线
        System.out.println(">>> 1. 深度解析：ThreadLocal 底层存储模型与引用关系链 <<<"); // 标题 1
        System.out.println("================================================================================"); // 分割线
        explainThreadLocalReferenceArchitecture(); // 打印底层引用链与存储架构解析

        System.out.println("\n================================================================================"); // 分割线
        System.out.println(">>> 2. 真实场景复现：线程池复用导致的【脏数据串号】与【内存泄漏】问题 <<<"); // 标题 2
        System.out.println("================================================================================"); // 分割线
        demonstrateThreadPoolDirtyDataAndLeak(); // 演示线程池脏数据与内存泄漏风险

        System.out.println("\n================================================================================"); // 分割线
        System.out.println(">>> 3. 正确规范：try-finally 配合 remove() 杜绝泄漏与脏读的标准写法 <<<"); // 标题 3
        System.out.println("================================================================================"); // 分割线
        demonstrateCorrectStandardUsage(); // 演示标准 try-finally 用法

        System.out.println("\n================================================================================"); // 分割线
        System.out.println(">>> 4. 深度追问：为什么 Key 要设计成弱引用 WeakReference？ <<<"); // 标题 4
        System.out.println("================================================================================"); // 分割线
        explainWhyKeyIsWeakReference(); // 解释弱引用设计意图与探测式清理机制

        System.out.println("\n================================================================================"); // 分割线
        System.out.println(">>> 5. 八股文核心考点极速总结与复习备忘录 <<<"); // 标题 5
        System.out.println("================================================================================"); // 分割线
        printInterviewSummary(); // 打印八股文速记总结
    } // main 方法结束

    /**
     * 第一模块：讲解 ThreadLocal 底层存储结构与引用链
     */
    private static void explainThreadLocalReferenceArchitecture() { // 解释存储架构
        System.out.println("【ThreadLocal 核心数据结构与引用模型】："); // 打印提示
        System.out.println("  1. 数据真正存在哪里？"); // 提问 1
        System.out.println("     - 数据并不是存放在 ThreadLocal 实例内部，而是存放在【当前线程 Thread 对象的 threadLocals 成员变量】中！"); // 说明存储位置
        System.out.println("     - 每个 Thread 对象内部都有一个 `ThreadLocal.ThreadLocalMap threadLocals = null;`。"); // 说明 ThreadLocalMap
        System.out.println("  2. ThreadLocalMap 的 Entry 结构："); // 说明 Entry 结构
        System.out.println("     - `static class Entry extends WeakReference<ThreadLocal<?>> { Object value; }`"); // 弱引用 Entry
        System.out.println("     - Entry 的 Key 是对 ThreadLocal 实例的【弱引用（WeakReference）】。"); // Key 为弱引用
        System.out.println("     - Entry 的 Value 是对业务对象（如 UserContext）的【强引用（StrongReference）】。\n"); // Value 为强引用

        System.out.println("【内存泄漏的底层引用链分析】："); // 打印内存泄漏成因
        System.out.println("  * 强引用链路径：ThreadRef -> Current Thread -> ThreadLocalMap -> Entry[] -> Entry -> Value (业务对象)"); // 强引用链
        System.out.println("  * 当外部对 ThreadLocal 的强引用置为 null 时："); // 外部强引用置空
        System.out.println("    - 下一次 JVM 进行 GC 时，作为弱引用的 Key (ThreadLocal) 会被【垃圾回收器自动回收】，Entry 的 key 变为 null！"); // Key 被回收
        System.out.println("    - 但是！只要当前线程（Thread）没有销毁，Value 就依然存在一条强引用链直达 GC Roots，永远无法被回收！"); // Value 无法回收
        System.out.println("    - 这就产生了 Key 为 null 但 Value 永远常驻内存的【无用 Entry】，造成严重的内存泄漏（Memory Leak）！"); // 总结泄漏
    } // explainThreadLocalReferenceArchitecture 结束

    /**
     * 第二模块：复现线程池中不调用 remove() 导致的脏数据串号与内存泄漏风险
     */
    private static void demonstrateThreadPoolDirtyDataAndLeak() throws InterruptedException { // 演示脏数据与泄漏
        // 创建一个核心线程数和最大线程数均为 1 的单线程池，便于精确观察线程复用现象
        ExecutorService singleThreadPool = Executors.newFixedThreadPool(1); // 初始化单线程池

        System.out.println("【测试场景】：单线程池先后执行两个用户的请求任务："); // 场景介绍

        // 任务 1：模拟用户 A 登录请求，向 ThreadLocal 写入了用户 A 的上下文，但【粗心遗漏了 remove()】
        singleThreadPool.submit(() -> { // 提交任务 1
            String threadName = Thread.currentThread().getName(); // 获取当前执行线程名称
            UserContext userA = new UserContext("1001", "张三 (用户A)"); // 创建用户 A 实体
            USER_CONTEXT_HOLDER.set(userA); // 存入 ThreadLocal 中
            System.out.printf("  [任务1 - %s] 用户 A 登录，已设置 ThreadLocal: %s%n", threadName, USER_CONTEXT_HOLDER.get()); // 打印设置信息
            // 故意不写 USER_CONTEXT_HOLDER.remove(); 模拟业务开发中的常见遗忘 Bug
        }); // 任务 1 结束

        // 主线程休眠 500 毫秒，确保任务 1 完全执行完毕
        TimeUnit.MILLISECONDS.sleep(500); // 休眠等待

        // 任务 2：模拟用户 B 的请求到达，由同一个工作线程处理，但用户 B 本身没有登录信息
        singleThreadPool.submit(() -> { // 提交任务 2
            String threadName = Thread.currentThread().getName(); // 获取当前执行线程名称
            // 用户 B 期望读取自己的信息（预期应该为 null），但由于线程复用且任务 1 未清理：
            UserContext leakedContext = USER_CONTEXT_HOLDER.get(); // 尝试获取 ThreadLocal 数据
            System.out.printf("  [任务2 - %s] 用户 B 到达（未登录），读取 ThreadLocal 结果: %s%n", threadName, leakedContext); // 打印结果
            if (leakedContext != null && "1001".equals(leakedContext.userId)) { // 判断是否串号
                System.out.println("  ❌【严重缺陷警报】：用户 B 居然读到了用户 A (张三) 的敏感数据！发生了【数据串号/脏读】！"); // 打印告警
                System.out.println("  ❌【内存泄漏警报】：由于线程池中的核心线程永远不会死亡，张三占用的 1MB 内存将永久驻留堆中！"); // 打印泄漏告警
            } // 判断结束
            USER_CONTEXT_HOLDER.remove(); // 任务 2 执行完毕后清理，避免影响后续测试
        }); // 任务 2 结束

        singleThreadPool.shutdown(); // 关闭线程池
        singleThreadPool.awaitTermination(2, TimeUnit.SECONDS); // 等待任务完成
    } // demonstrateThreadPoolDirtyDataAndLeak 结束

    /**
     * 第三模块：演示 ThreadLocal 的标准正确使用规范（try-finally 模式）
     */
    private static void demonstrateCorrectStandardUsage() throws InterruptedException { // 演示标准写法
        // 创建单线程池
        ExecutorService executor = Executors.newFixedThreadPool(1); // 初始化单线程池

        System.out.println("【最佳实践标准范式】：使用 try...finally 确保在方法结束前 100% 触发 remove()"); // 打印范式说明

        // 任务 1：使用标准范式处理用户 C 的业务
        executor.submit(() -> { // 提交任务 1
            try { // 开启 try 代码块
                String threadName = Thread.currentThread().getName(); // 获取线程名
                UserContext userC = new UserContext("1002", "李四 (用户C)"); // 创建用户 C 实体
                USER_CONTEXT_HOLDER.set(userC); // 写入 ThreadLocal
                System.out.printf("  [任务1 - %s] 业务处理中，当前用户: %s%n", threadName, USER_CONTEXT_HOLDER.get()); // 打印业务处理日志
                // 模拟业务逻辑执行...
            } finally { // 必须在 finally 代码块中执行清理
                USER_CONTEXT_HOLDER.remove(); // 核心规范：调用 remove() 彻底斩断 Entry 引用
                System.out.printf("  [任务1 - %s] 业务结束，已在 finally 中安全执行 remove()%n", Thread.currentThread().getName()); // 打印清理完成日志
            } // finally 结束
        }); // 任务 1 结束

        TimeUnit.MILLISECONDS.sleep(500); // 等待任务 1 执行完

        // 任务 2：验证线程复用时是否干净
        executor.submit(() -> { // 提交任务 2
            String threadName = Thread.currentThread().getName(); // 获取线程名
            UserContext contextAfterClean = USER_CONTEXT_HOLDER.get(); // 获取上下文
            System.out.printf("  [任务2 - %s] 任务2 获取 ThreadLocal 结果: %s%n", threadName, contextAfterClean); // 打印结果
            if (contextAfterClean == null) { // 检查是否为 null
                System.out.println("  ✅【安全验证通过】：ThreadLocal 为空，无脏数据串读，内存已完全释放！"); // 打印验证通过信息
            } // 判断结束
        }); // 任务 2 结束

        executor.shutdown(); // 关闭线程池
        executor.awaitTermination(2, TimeUnit.SECONDS); // 等待关闭
    } // demonstrateCorrectStandardUsage 结束

    /**
     * 第四模块：深度追问 —— 为什么 Entry 的 Key 要设计为弱引用 WeakReference？
     */
    private static void explainWhyKeyIsWeakReference() { // 解释弱引用设计
        System.out.println("【深度八股追问：为什么 Entry 的 Key 要用弱引用，不用强引用？】：\n"); // 打印标题
        System.out.println("  假设 1：如果 Key 设计为【强引用】："); // 假设强引用
        System.out.println("    - 如果开发者在使用完 ThreadLocal 后，业务代码中把 ThreadLocalRef = null 了，但忘记了调用 remove()。"); // 描述遗忘场景
        System.out.println("    - 因为 Entry.key 对 ThreadLocal 拥有强引用，导致 ThreadLocal 实例【永远无法被 GC 回收】！"); // 强引用后果
        System.out.println("    - 此时：Key 泄露 + Value 泄露（双重泄露，更加致命）。\n"); // 严重后果

        System.out.println("  事实：JDK 设计为【弱引用】："); // 事实弱引用
        System.out.println("    - 当 ThreadLocalRef = null 且外部无其他强引用时，GC 可以直接回收 ThreadLocal 实例，使 Entry.key = null。"); // 弱引用优势
        System.out.println("    - JDK 在 ThreadLocalMap 的 `get()`, `set()`, `remove()` 以及扩容方法中，都内置了【探测式清理（expungeStaleEntry）】和【启发式清理】！"); // 自动清理机制
        System.out.println("    - 当这些方法执行时，如果扫描到 `entry.get() == null` 的过期 Entry，会自动将 `entry.value = null` 并把整个 Entry 剔除！"); // 自动清理过程
        System.out.println("    - 结论：弱引用是 JDK 作者提供的一种【防御性兜底保障】，但兜底并不保证 100% 触发（若之后不再调用 get/set 依然会泄漏），因此**业务代码必须显式调用 remove()**！"); // 结论
    } // explainWhyKeyIsWeakReference 结束

    /**
     * 第五模块：八股文面试要点快速提炼与速记
     */
    private static void printInterviewSummary() { // 打印八股文总结
        System.out.println("  ★ 1. 存储原理：数据存在 Thread 对象的 ThreadLocalMap 中，以 ThreadLocal 为 Key，以变量为 Value。"); // 要点 1
        System.out.println("  ★ 2. 内存泄漏根因：Thread 强引用 ThreadLocalMap，ThreadLocalMap 强引用 Entry.value。线程不结束（如线程池），Value 无法回收。"); // 要点 2
        System.out.println("  ★ 3. 弱引用作用：Entry 的 Key 是弱引用，保证 ThreadLocal 外部强引用消失后能被 GC；配合 expungeStaleEntry 清理过期节点。"); // 要点 3
        System.out.println("  ★ 4. 线程池两大危害：不清理会导致【数据串号（读到脏数据）】和【内存泄漏（大对象常驻）】。"); // 要点 4
        System.out.println("  ★ 5. 唯一黄金解法：将 ThreadLocal 定义为 `private static final`，且在所有业务逻辑中使用 `try { ... } finally { threadLocal.remove(); }`！"); // 要点 5
    } // printInterviewSummary 结束

} // ThreadLocalMemoryLeakDemo 声明结束
