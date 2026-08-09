package com.yinaicheng.mysql; // 定义包名，规范归档于 mysql 模块目录下

import java.util.ArrayList; // 引入 ArrayList 用于演示范围查询收集结果
import java.util.List; // 引入 List 接口

/**
 * 【八股文核心精讲】MySQL 索引底层原理、B+ 树结构、B+ 树 vs B 树选型及磁盘 I/O 估算演示类
 *
 * 本 Demo 旨在通过纯 Java 原生逻辑模拟与数学量化推演，彻底讲透四大面试核心难题：
 * 1. InnoDB 索引底层 B+ 树的物理组织结构（非叶子节点只存索引键与指针，叶子节点存完整数据且由双向链表相连）。
 * 2. 经典面试数学题：为什么 3 层的 B+ 树能支持两千多万行数据？磁盘 I/O 次数如何精准估算？
 * 3. 为什么 MySQL 索引选择 B+ 树而不是 B 树（B-Tree）或哈希表/红黑树？
 * 4. 聚簇索引（主键索引）、二级索引（非主键索引）与“回表查询”的底层逻辑模拟。
 */
public class BPlusTreeIndexDemo { // 声明主演示类

    // InnoDB 默认数据页（Page）物理大小为 16KB（16384 字节）
    private static final int INNODB_PAGE_SIZE = 16 * 1024; // 16384 字节

    // 常见主键 BIGINT 占用的字节数（8 字节）
    private static final int BIGINT_KEY_SIZE = 8; // 8 字节

    // InnoDB 内部子节点指针占用的字节数（通常为 6 字节）
    private static final int CHILD_PAGE_POINTER_SIZE = 6; // 6 字节

    // 页头信息、Page Directory 等预留的元数据开销（约 128 字节）
    private static final int PAGE_METADATA_OVERHEAD = 128; // 128 字节

    /**
     * 模拟叶子节点存放的数据行（Record）
     */
    static class LeafRecord { // 声明叶子节点记录类
        final long id; // 主键 ID
        final String name; // 用户名
        final int age; // 年龄

        // 全参构造器
        public LeafRecord(long id, String name, int age) { // 构造方法
            this.id = id; // 赋值主键 ID
            this.name = name; // 赋值姓名
            this.age = age; // 赋值年龄
        } // 构造器结束

        // 格式化输出
        @Override // 覆写注解
        public String toString() { // toString 方法
            return String.format("[ID: %d | Name: %-6s | Age: %d]", this.id, this.name, this.age); // 格式化返回
        } // toString 结束
    } // LeafRecord 内部类结束

    /**
     * 模拟 B+ 树的叶子数据页（Leaf Page），包含双向链表指针
     */
    static class LeafPage { // 声明叶子页类
        final int pageId; // 数据页编号 PageNo
        final List<LeafRecord> records = new ArrayList<>(); // 页内存储的数据行集合
        LeafPage prevPage; // 指向前一个叶子页的双向链表指针
        LeafPage nextPage; // 指向后一个叶子页的双向链表指针

        // 构造器
        public LeafPage(int pageId) { // 构造方法
            this.pageId = pageId; // 赋值 pageId
        } // 构造器结束
    } // LeafPage 内部类结束

    /**
     * 程序运行主入口
     */
    public static void main(String[] args) { // 主入口 main 方法
        // 打印分界线与标题
        System.out.println("================================================================================"); // 分割线
        System.out.println(">>> 1. 深度推演：B+ 树磁盘 I/O 估算与 3 层树容纳 2000 万数据数学推导 <<<"); // 标题 1
        System.out.println("================================================================================"); // 分割线
        calculateBPlusTreeCapacityAndDiskIO(); // 调用容量与磁盘 IO 计算推导方法

        System.out.println("\n================================================================================"); // 分割线
        System.out.println(">>> 2. 深度剖析：为什么选择 B+ 树而不是 B 树？（范围查询与扇出对比） <<<"); // 标题 2
        System.out.println("================================================================================"); // 分割线
        demonstrateBPlusTreeVsBTreeRangeQuery(); // 调用演示 B+ 树 vs B 树对比方法

        System.out.println("\n================================================================================"); // 分割线
        System.out.println(">>> 3. 底层机制：聚簇索引、二级索引与“回表查询（Index Lookup）”演示 <<<"); // 标题 3
        System.out.println("================================================================================"); // 分割线
        demonstrateClusteredAndSecondaryIndex(); // 调用演示聚簇与二级索引回表演示方法

        System.out.println("\n================================================================================"); // 分割线
        System.out.println(">>> 4. 八股文核心考点极速总结与复习备忘录 <<<"); // 标题 4
        System.out.println("================================================================================"); // 分割线
        printInterviewSummary(); // 调用输出总结备忘录方法
    } // main 方法结束

    /**
     * 第一模块：精准计算 InnoDB B+ 树的扇出数、层数与磁盘 I/O 次数
     */
    private static void calculateBPlusTreeCapacityAndDiskIO() { // 计算树容量与 IO 方法
        // 1. 计算非叶子节点一个 16KB 数据页能够容纳的【索引键 + 指针】数量（即扇出数 Fan-out）
        int availableNonLeafBytes = INNODB_PAGE_SIZE - PAGE_METADATA_OVERHEAD; // 可用空间 = 16384 - 128 = 16256 字节
        int indexEntrySize = BIGINT_KEY_SIZE + CHILD_PAGE_POINTER_SIZE; // 单个索引项大小 = 8 字节(BigInt) + 6 字节(指针) = 14 字节
        int fanOut = availableNonLeafBytes / indexEntrySize; // 非叶子节点扇出数 = 16256 / 14 ≈ 1161 个

        // 2. 假设平均一条数据行（Row）占用 1KB（常见业务表大小）
        int avgRowSizeBytes = 1024; // 1KB
        int rowsPerLeafPage = (INNODB_PAGE_SIZE - PAGE_METADATA_OVERHEAD) / avgRowSizeBytes; // 每个叶子页存储行数 ≈ 15 行

        // 3. 计算不同层高（Height）下的总数据量容纳上限与磁盘 I/O 次数
        // 场景 A：树高 h = 1（只有 1 个根节点，既是根也是叶子）
        long capacityH1 = rowsPerLeafPage; // 1 层容纳数据行数

        // 场景 B：树高 h = 2（1 个根节点指向 fanOut 个叶子节点）
        long capacityH2 = (long) fanOut * rowsPerLeafPage; // 2 层容纳数据行数

        // 场景 C：树高 h = 3（1 个根节点 -> fanOut 个二级索引页 -> fanOut^2 个叶子节点）
        long capacityH3 = (long) fanOut * fanOut * rowsPerLeafPage; // 3 层容纳数据行数

        // 场景 D：树高 h = 4（极端超大表）
        long capacityH4 = (long) fanOut * fanOut * fanOut * rowsPerLeafPage; // 4 层容纳数据行数

        System.out.println("【InnoDB 默认参数设定】："); // 输出参数说明
        System.out.printf("  * 默认页大小 (innodb_page_size)  : %d 字节 (16 KB)%n", INNODB_PAGE_SIZE); // 打印页大小
        System.out.printf("  * 主键索引大小 (BIGINT)         : %d 字节%n", BIGINT_KEY_SIZE); // 打印主键大小
        System.out.printf("  * 子节点指针大小 (Page Pointer)  : %d 字节%n", CHILD_PAGE_POINTER_SIZE); // 打印指针大小
        System.out.printf("  * 非叶子节点单个 Entry 大小      : %d 字节 (8B Key + 6B Pointer)%n", indexEntrySize); // 打印 Entry 大小
        System.out.printf("  * 非叶子节点单个页的扇出 (Fan-out): %d 个指针/子页%n", fanOut); // 打印扇出数
        System.out.printf("  * 假设每行业务数据平均大小       : %d 字节 (1 KB) -> 单个叶子页可放 %d 条记录%n\n", avgRowSizeBytes, rowsPerLeafPage); // 打印叶子页容纳数

        System.out.println("【树高与总容量及磁盘 I/O 对应关系表】："); // 输出关系表标题
        System.out.printf("%-10s | %-24s | %-22s | %-26s%n", "B+树层高 (h)", "最大容纳行数 (Rows)", "理论最大磁盘 I/O 次数", "实际生产磁盘 I/O (考虑缓存)"); // 打印表头
        System.out.println("-----------+--------------------------+------------------------+---------------------------"); // 分割线
        System.out.printf("%-10s | %-24s | %-22s | %-26s%n", "h = 1 层", capacityH1 + " 行", "1 次 I/O", "0 次 I/O (常驻 Buffer Pool)"); // 打印 1 层数据
        System.out.printf("%-10s | %-24s | %-22s | %-26s%n", "h = 2 层", String.format("%,d 行 (约 %.1f 万)", capacityH2, capacityH2 / 10000.0), "2 次 I/O", "1 次 I/O (根节点常驻内存)"); // 打印 2 层数据
        System.out.printf("%-10s | %-24s | %-22s | %-26s%n", "h = 3 层", String.format("%,d 行 (约 %.1f 万)", capacityH3, capacityH3 / 10000.0), "3 次 I/O", "1 ~ 2 次 I/O (上层节点高频缓存)"); // 打印 3 层数据
        System.out.printf("%-10s | %-24s | %-22s | %-26s%n", "h = 4 层", String.format("%,d 行 (约 %.1f 亿)", capacityH4, capacityH4 / 100000000.0), "4 次 I/O", "2 ~ 3 次 I/O"); // 打印 4 层数据
        System.out.println("-----------+--------------------------+------------------------+---------------------------"); // 分割线

        System.out.println("\n【面试精粹结论】："); // 输出结论
        System.out.println("  1. 为什么业内常说 MySQL 单表建议在 2000 万行以内？"); // 提问 1
        System.out.println("     - 因为当单表达到 2000 万行左右时，3 层 B+ 树刚好能完全覆盖。只需 3 次磁盘 I/O 即可定位任意记录！"); // 解释 2000 万行
        System.out.println("     - 如果超过此数量，树高将升至 4 层，磁盘 I/O 次数增加，且随着非叶子节点增多，Buffer Pool 缓存命中率下降，查询性能出现明显拐点。"); // 解释性能拐点
    } // calculateBPlusTreeCapacityAndDiskIO 结束

    /**
     * 第二模块：深度对比 —— 为什么选择 B+ 树而不是 B 树？（B+ 树双向链表范围查询模拟）
     */
    private static void demonstrateBPlusTreeVsBTreeRangeQuery() { // 演示选型对比
        System.out.println("【为什么不用 B 树（B-Tree）而用 B+ 树？四大决定性优势】：\n"); // 打印说明

        // 模拟构造 3 个通过双向链表相连的叶子页（LeafPage），每个页存储一段连续 ID 的记录
        LeafPage page1 = new LeafPage(101); // 构造第 1 页
        page1.records.add(new LeafRecord(1, "Alice", 20)); // 添加记录 1
        page1.records.add(new LeafRecord(2, "Bob", 22)); // 添加记录 2
        page1.records.add(new LeafRecord(3, "Charlie", 25)); // 添加记录 3

        LeafPage page2 = new LeafPage(102); // 构造第 2 页
        page2.records.add(new LeafRecord(4, "David", 28)); // 添加记录 4
        page2.records.add(new LeafRecord(5, "Eva", 31)); // 添加记录 5
        page2.records.add(new LeafRecord(6, "Frank", 33)); // 添加记录 6

        LeafPage page3 = new LeafPage(103); // 构造第 3 页
        page3.records.add(new LeafRecord(7, "Grace", 35)); // 添加记录 7
        page3.records.add(new LeafRecord(8, "Helen", 38)); // 添加记录 8
        page3.records.add(new LeafRecord(9, "Ivan", 40)); // 添加记录 9

        // 建立叶子节点之间的双向指针连接
        page1.nextPage = page2; // page1 -> page2
        page2.prevPage = page1; // page2 -> page1
        page2.nextPage = page3; // page2 -> page3
        page3.prevPage = page2; // page3 -> page2

        // 模拟 SQL: SELECT * FROM user WHERE id BETWEEN 2 AND 7;
        long startId = 2; // 起始 ID
        long endId = 7; // 结束 ID
        System.out.printf("模拟执行范围查询 SQL: SELECT * FROM user WHERE id BETWEEN %d AND %d;%n", startId, endId); // 打印模拟 SQL

        System.out.println("  [B+ 树执行过程]："); // B+ 树过程
        System.out.println("    1. 从根节点出发做二分查找，仅需 1 次纵向路径下探，精准命中起点 id=2 所在的 Page 101。"); // 第一步下探
        System.out.println("    2. 定位到 Page 101 后，完全脱离树上层结构，直接【沿着叶子节点双向链表做顺序遍历（Sequential I/O）】！"); // 第二步顺序遍历

        List<LeafRecord> queryResults = new ArrayList<>(); // 存放查询结果
        LeafPage currentPage = page1; // 起点页
        boolean finished = false; // 结束标志
        while (currentPage != null && !finished) { // 遍历叶子页链表
            for (LeafRecord record : currentPage.records) { // 遍历当前页记录
                if (record.id >= startId && record.id <= endId) { // 命中范围
                    queryResults.add(record); // 加入结果集
                } else if (record.id > endId) { // 超过范围上限
                    finished = true; // 标记结束
                    break; // 跳出当前页循环
                } // 条件结束
            } // 当前页循环结束
            currentPage = currentPage.nextPage; // 沿 nextPage 链表指针快速跳到下一个物理页
        } // 链表遍历结束

        System.out.println("    3. 查询完成，命中结果集: " + queryResults); // 打印结果

        System.out.println("\n  [B 树对比痛点]："); // B 树痛点
        System.out.println("    ❌ B 树的所有非叶子节点都存数据行，叶子节点之间【没有双向链表】！"); // 痛点 1
        System.out.println("    ❌ 执行范围查询时，必须在整棵树上做中序遍历（In-order Traversal），在父节点与子节点之间不断上下回溯，产生大量随机磁盘 I/O！"); // 痛点 2
        System.out.println("    ❌ 非叶子节点存了 Data，导致每个 Page 能存的 Key 极少，树变得很高（例如同样数据量 B 树需要 5~6 层），导致点查也需要更多次磁盘 I/O！"); // 痛点 3
    } // demonstrateBPlusTreeVsBTreeRangeQuery 结束

    /**
     * 第三模块：演示聚簇索引与二级索引回表查询（Index Lookup）机制
     */
    private static void demonstrateClusteredAndSecondaryIndex() { // 演示回表机制
        System.out.println("【聚簇索引（Clustered）与二级索引（Secondary）核心差异】：\n"); // 打印标题
        System.out.println("  1. 聚簇索引 (主键索引)："); // 聚簇索引说明
        System.out.println("     - 叶子节点直接存放【整行完整业务数据（Data Row）】。"); // 叶子存整行
        System.out.println("     - 一张表只有一个聚簇索引（默认主键，无主键则选首个 NOT NULL 唯一键，否则生成隐藏 row_id）。\n"); // 唯一性

        System.out.println("  2. 二级索引 / 辅助索引 (如 CREATE INDEX idx_name ON user(name))："); // 二级索引说明
        System.out.println("     - 叶子节点存放的是【索引字段值 (name) + 对应主键 ID】，而不是整行数据！"); // 叶子存键和主键
        System.out.println("     - 为什么不直接存整行数据？答：节省存储空间，且避免行数据更新时维护多份副本导致数据不一致。\n"); // 为什么不存整行

        System.out.println("  3. 什么是【回表查询（Bookmark Lookup）】？"); // 回表说明
        System.out.println("     - 当执行 `SELECT id, name, age FROM user WHERE name = 'Alice';`："); // 示例 SQL
        System.out.println("       * 步骤 1：先在 `idx_name` 二级索引树上查找，得到主键 ID = 1（此时拿不到 age 字段）。"); // 步骤 1
        System.out.println("       * 步骤 2：拿着 ID = 1 回到【主键聚簇索引树】再查一次，读取包含 age 的完整行数据！这个过程就是【回表】！"); // 步骤 2
        System.out.println("       * 代价：走两次索引树，磁盘 I/O 翻倍（例如 2次 + 2次 = 4次 I/O）。\n"); // 回表代价

        System.out.println("  4. 如何避免回表？——【覆盖索引（Covering Index）】："); // 覆盖索引说明
        System.out.println("     - 若执行 `SELECT id, name FROM user WHERE name = 'Alice';` 或建立联合索引 `idx_name_age(name, age)`；"); // 优化方案
        System.out.println("     - 查询所需的字段已经在二级索引叶子节点中全部包含了，直接返回，无需回表，性能大幅飙升！"); // 性能优势
    } // demonstrateClusteredAndSecondaryIndex 结束

    /**
     * 第四模块：八股文面试要点快速提炼与速记
     */
    private static void printInterviewSummary() { // 打印八股文总结
        System.out.println("  ★ 1. B+ 树物理结构：非叶子节点仅存 (Key + Page Pointer)，叶子节点存完整 Data 且通过双向链表相连。"); // 要点 1
        System.out.println("  ★ 2. 为什么不用 B 树：B 树非叶子节点存 Data 导致扇出小、树层高、IO 多；且 B 树叶子无链表，范围查询需频繁回溯上下跳跃。"); // 要点 2
        System.out.println("  ★ 3. 为什么不用 Hash 索引：Hash 虽然 O(1) 但不支持范围查询（BETWEEN/ > / < ）及 ORDER BY 排序。"); // 要点 3
        System.out.println("  ★ 4. 为什么不用红黑树：红黑树是二叉树，数据量大时树高几十层，每次下探都是一次昂贵的磁盘 I/O，严重劣化吞吐量。"); // 要点 4
        System.out.println("  ★ 5. 磁盘 I/O 估算公式：16KB 页 / (8B Key + 6B 指针) ≈ 1170 扇出；1170 * 1170 * 16 ≈ 2190 万行（仅需 3 次 I/O，上层缓存后实际仅 1~2 次）。"); // 要点 5
        System.out.println("  ★ 6. 索引优化精要：优先利用【覆盖索引】避免回表，利用【最左前缀原则】设计联合索引，避免索引失效。"); // 要点 6
    } // printInterviewSummary 结束

} // BPlusTreeIndexDemo 类结束
