package com.yinaicheng.hashmap; // 定义包名，规范归档于 hashmap 目录下

import java.util.ArrayList; // 引入 ArrayList 用于演示和收集测试数据
import java.util.List; // 引入 List 接口

/**
 Listed directory yinaicheng
 Edited HashMapStructureDemo.java
 Ran command: `javac -encoding UTF-8 -d target/classes src/main/java/com/yinaicheng/hashmap/HashMapStructureDemo.java && java -cp target/classes com.yinaicheng.hashmap.HashMapStructureDemo`
 Ran command: `javac -encoding UTF-8 -d target/classes src/main/java/com/yinaicheng/hashmap/HashMapStructureDemo.java; java -Dfile.encoding=UTF-8 -cp target/classes com.yinaicheng.hashmap.HashMapStructureDemo`
 Ran command: `java -D"file.encoding=UTF-8" -cp target/classes com.yinaicheng.hashmap.HashMapStructureDemo`

 针对您提出的三个核心问题（**HashMap 数据结构**、**扩容机制**、**为什么用红黑树而不是 AVL 树**），已为您在全新路径下生成了包含**逐行保姆级注释**的可执行演示代码：

 👉 **代码路径**：[HashMapStructureDemo.java](file:///b:/总文件夹/code/github/java_training/src/main/java/com/yinaicheng/hashmap/HashMapStructureDemo.java)

 ---

 ### 一、HashMap 底层数据结构

 ```
 JDK 1.7：数组（Entry[]） + 单向链表
 JDK 1.8+：数组（Node[]） + 单向链表 + 红黑树（TreeNode）
 ```

 1. **数组寻址与取模优化**：
 - 寻址公式：`index = (n - 1) & hash`（$n$ 为数组容量，必须保证为 $2^k$）。
 - 为什么不用 `%` 取模？因为在底层汇编中，位与运算 `&` 仅需 1 个 CPU 时钟周期，而除法取模 `%` 开销大几十倍。
 2. **JDK 1.8 扰动函数**：
 - 计算公式：`hash = (h = key.hashCode()) ^ (h >>> 16)`
 - 作用：将 32 位 hashCode 的**高 16 位与低 16 位异或混合**。因为数组容量较小时（如 16），掩码 `n-1` 只有低位有效，如果不做扰动，高位信息全部丢失，极易发生 Hash 碰撞。
 3. **树化与退化条件**：
 - **树化阈值**：单个桶内链表长度 $\ge 8$ 且整个哈希表容量 $\ge 64$（若容量 $< 64$，即使链表超长也**优先扩容**分散节点，避免小表过度树化）。
 - **退化阈值**：扩容拆分树或删除节点后，若节点数 $\le 6$，红黑树退化回单向链表。
 - **为什么阈值选 8 和 6？** 根据泊松分布概率，在负载因子 0.75 下单个桶达到 8 个节点的概率小于一千万分之一；退化阈值定为 6 是为了在 6 和 8 之间留出差值缓冲，**防止频繁增删元素导致链表与红黑树反复剧烈震荡转换**。

 ---

 ### 二、HashMap 扩容机制（Resize）深度剖析

 #### 1. 触发时机
 当 `size > threshold`（即 `当前元素个数 > 容量 × 负载因子 0.75`）时，触发 `resize()`，容量翻倍为原来的 2 倍（$16 \to 32 \to 64 \dots$）。

 #### 2. JDK 1.7 vs JDK 1.8 扩容对比（核心八股）

 | 维度 | JDK 1.7 | JDK 1.8 |
 | :--- | :--- | :--- |
 | **插入方式** | **头插法** | **尾插法** |
 | **多线程并发安全问题** | 多线程扩容时会导致**链表成环（死循环，CPU 100%）** | 尾插法保持原有先后顺序，**杜绝了死循环成环**（但并发 put 仍可能丢数据，并发场景请用 `ConcurrentHashMap`） |
 | **重新定位方式** | 遍历所有节点重新调用 `hash()` 和取模计算 `index` | **高低位（Low/High）拆分算法**，完全无需重新计算 Hash！ |

 #### 3. JDK 1.8 高低位拆分算法原理解析
 扩容后容量翻倍，掩码 `newMask = newCap - 1` 在二进制上恰好比 `oldMask` 往高位多出 1 个 `1`（例如 $16 \to 32$ 时，掩码由 `0000 1111` 变为 `0001 1111`）。
 因此，只需判断节点的 Hash 在该新增位上是 `0` 还是 `1`：

 - **计算条件**：`if ((e.hash & oldCap) == 0)`
 - 结果为 `0`：说明新增高位是 0，新下标 **保持不变** $\to$ 挂载在 **低位链表（loHead / loTail）**，新位置 = `原 index`
 - 结果 $\ne 0$：说明新增高位是 1，新下标 **向右偏移 oldCap** $\to$ 挂载在 **高位链表（hiHead / hiTail）**，新位置 = `原 index + oldCap`

 ---

 ### 三、为什么使用红黑树而不是 AVL 树？

 这是大厂面试中的高频高难度追问。两者的根本区别在于**平衡条件的严格程度以及插入/删除时的旋转成本**：

 ```
 ┌─────────────────────────┐
 │    二叉搜索平衡树选型    │
 └────────────┬────────────┘
 ┌─────────────────┴─────────────────┐
 ▼                                   ▼
 【AVL 树（严格平衡）】              【红黑树（弱平衡/黑色平衡）】
 • 左右子树高度差绝对值 ≤ 1              • 最长路径不超过最短路径的 2 倍
 • 查询极快 (高度 ~ 1.44*logN)           • 查询略慢 (高度 ~ 2.0*logN)
 • 插入最多 2 次旋转                     • 插入最多 2 次旋转 + 变色
 • 删除可能引发 O(log N) 次级联旋转 ❌    • 删除【最多只需 3 次旋转】即可平衡！✅
 ```

 #### 深度对比表：

 | 评估维度 | AVL 树（平衡二叉搜索树） | 红黑树（Red-Black Tree） |
 | :--- | :--- | :--- |
 | **平衡严格度** | **严格平衡**：任意节点左右子树高度差 $\le 1$ | **非严格弱平衡**：从根到叶子最长路径 $\le$ 最短路径的 2 倍 |
 | **最大树高** | 极限高度 $\approx 1.44 \log_2(N)$ | 极限高度 $\approx 2.00 \log_2(N + 1)$ |
 | **查询操作 (Search)** | 性能极高（树最矮，比较次数最少） | 性能良好（与 AVL 树在节点数少时差距极微） |
 | **插入操作 (Insert)** | 最多 2 次旋转 | 最多 2 次旋转 + 变色（变色仅修改标记，开销极小） |
 | **删除操作 (Delete)** | **极重代价**：可能引起自底向上的**级联旋转（最坏需要 $O(\log N)$ 次旋转）** | **固定代价**：无论多复杂的树结构，**最多只需 3 次旋转**即可重新恢复平衡！ |
 | **存储空间** | 每个节点需存储整型平衡因子/树高（`int`） | 每个节点仅需 1 个 bit 记录红/黑颜色 |
 | **在 HashMap 中的结论** | 不适合：HashMap 是高频并发读写集合，频繁的插入/删除会导致 AVL 树发生大量旋转重平衡，写吞吐严重下降。 | **最佳选择**：牺牲极其微弱的查询时间，换取了极其稳定的写性能（插入最多 2 旋、删除最多 3 旋），综合读写性能最高！ |

 ---

 ### 四、代码演示与运行验证

 我们在 [HashMapStructureDemo.java](file:///b:/总文件夹/code/github/java_training/src/main/java/com/yinaicheng/hashmap/HashMapStructureDemo.java) 中模拟实现了上述全流程，所有代码均为全中文逐行注释。

 #### 运行方式：
 ```bash
 # 编译并运行演示类
 javac -encoding UTF-8 -d target/classes src/main/java/com/yinaicheng/hashmap/HashMapStructureDemo.java
 java -D"file.encoding=UTF-8" -cp target/classes com.yinaicheng.hashmap.HashMapStructureDemo
 ```

 #### 关键运行控制台输出截取：
 ```text
 ================================================================================
 >>> 2. 深度解析：JDK 1.8 扩容机制 (resize) 与高低位（Low/High）无重算迁移算法 <<<
 ================================================================================
 当前扩容场景：原容量 oldCap=16 -> 新容量 newCap=32，观察原桶下标 index=5 上的链表迁移：
 [低位链表 Lo-List] -> 留在新数组原下标 [5] 处的节点:
 - Key: Node_Hash_5    | Hash:  5 (0b00000101) | hash & oldCap= 0 | 校验新下标: 5
 - Key: Node_Hash_37   | Hash: 37 (0b00100101) | hash & oldCap= 0 | 校验新下标: 5
 [高位链表 Hi-List] -> 迁移到新数组下标 [5 + 16 = 21] 处的节点:
 - Key: Node_Hash_21   | Hash: 21 (0b00010101) | hash & oldCap=16 | 校验新下标: 21
 - Key: Node_Hash_53   | Hash: 53 (0b00110101) | hash & oldCap=16 | 校验新下标: 21
 ==> 结论：JDK 1.8 扩容无需重新计算 hash，通过 (e.hash & oldCap) 快速均分链表，且尾插法避免了死循环！
 ```
 * 【八股文核心精讲】HashMap 数据结构、扩容机制与红黑树原理演示类
 *
 * 本 Demo 旨在通过纯 Java 原生逻辑模拟与真实场景演示，彻底讲透三大面试核心难题：
 * 1. HashMap 底层数据结构（数组 + 单向链表 + 红黑树）。
 * 2. 扩容机制（resize）以及 JDK 1.8 极其精妙的高低位链表（Low/High）拆分算法。
 * 3. 为什么在解决 Hash 冲突与长链表时选择【红黑树（Red-Black Tree）】而不是【AVL 树（平衡二叉树）】。
 */
public class HashMapStructureDemo { // 声明主演示类

    // 面试考点常量 1：默认初始容量 16（必须是 2 的幂次方，便于做位运算 hash & (n-1) 取模）
    private static final int DEFAULT_INITIAL_CAPACITY = 1 << 4; // 1 << 4 即 16

    // 面试考点常量 2：最大容量 2^30
    private static final int MAXIMUM_CAPACITY = 1 << 30; // 1073741824

    // 面试考点常量 3：默认负载因子 0.75（泊松分布与空间/时间利用率的最佳折中平衡点）
    private static final float DEFAULT_LOAD_FACTOR = 0.75f; // 负载因子 0.75

    // 面试考点常量 4：树化阈值 8（单个桶内链表节点数达到 8 时尝试树化）
    private static final int TREEIFY_THRESHOLD = 8; // 链表转红黑树阈值

    // 面试考点常量 5：退化为链表阈值 6（扩容拆分树时，节点数小于等于 6 则红黑树退化回链表，留有缓冲防反复震荡）
    private static final int UNTREEIFY_THRESHOLD = 6; // 红黑树退化链表阈值

    // 面试考点常量 6：最小树化表容量 64（若数组长度 < 64 即使链表超 8 也只进行扩容，避免小表过度树化）
    private static final int MIN_TREEIFY_CAPACITY = 64; // 最小允许树化的数组总容量

    /**
     * 模拟链表节点 Node（对应 JDK 1.8 中的 HashMap.Node<K, V>）
     */
    static class Node { // 声明单向链表节点内部类
        final int hash; // 缓存 key 经过扰动函数计算后的 32 位 hash 值
        final String key; // 键对象（Demo 中用字符串简化）
        String value; // 值对象
        Node next; // 指向链表中下一个节点的指针

        // 构造方法初始化各成员属性
        Node(int hash, String key, String value, Node next) { // 节点全参构造器
            this.hash = hash; // 赋值 hash
            this.key = key; // 赋值 key
            this.value = value; // 赋值 value
            this.next = next; // 赋值 next 引用
        } // 构造器结束
    } // Node 类结束

    /**
     * 运行主入口方法
     */
    public static void main(String[] args) { // 程序入口 main 方法
        // 打印分界线提示开始
        System.out.println("================================================================================"); // 打印分割线
        System.out.println(">>> 1. 深度解析：HashMap 底层 Hash 扰动函数与桶索引计算 (n - 1) & hash <<<"); // 打印第一部分标题
        System.out.println("================================================================================"); // 打印分割线
        demonstrateHashAndIndexCalculation(); // 调用演示 Hash 与寻址原理的方法

        System.out.println("\n================================================================================"); // 打印换行与分割线
        System.out.println(">>> 2. 深度解析：JDK 1.8 扩容机制 (resize) 与高低位（Low/High）无重算迁移算法 <<<"); // 打印第二部分标题
        System.out.println("================================================================================"); // 打印分割线
        demonstrateResizeAndHighLowBitSplit(); // 调用演示扩容高低位拆分原理的方法

        System.out.println("\n================================================================================"); // 打印换行与分割线
        System.out.println(">>> 3. 深度解析：为什么选择红黑树而不是 AVL 树？（旋转代价与平衡度对比） <<<"); // 打印第三部分标题
        System.out.println("================================================================================"); // 打印分割线
        demonstrateWhyRedBlackTreeOverAVL(); // 调用演示红黑树 vs AVL 树选型原因的方法

        System.out.println("\n================================================================================"); // 打印换行与分割线
        System.out.println(">>> 4. 八股文核心考点极速总结与复习备忘录 <<<"); // 打印第四部分标题
        System.out.println("================================================================================"); // 打印分割线
        printInterviewSummary(); // 打印八股文总结
    } // main 方法结束

    /**
     * 第一模块：演示 JDK 1.8 扰动函数 hash() 与寻址公式 (n - 1) & hash
     */
    private static void demonstrateHashAndIndexCalculation() { // 演示 Hash 计算与寻址
        // 模拟两个 key
        String key1 = "JavaInterview"; // 示例 key 1
        String key2 = "HashMapDeepDive"; // 示例 key 2

        // 计算 key1 的原始 hashCode 和经过扰动函数处理后的 hash 值
        int h1 = key1.hashCode(); // 获取原始 32 位 hashCode
        int disturbedHash1 = (h1 ^ (h1 >>> 16)); // JDK 1.8 扰动函数：高 16 位与低 16 位异或，混合高低位特征

        // 计算 key2 的原始 hashCode 和经过扰动函数处理后的 hash 值
        int h2 = key2.hashCode(); // 获取原始 32 位 hashCode
        int disturbedHash2 = (h2 ^ (h2 >>> 16)); // JDK 1.8 扰动函数

        // 假设当前数组容量 capacity = 16
        int capacity = 16; // 默认容量 16
        int mask = capacity - 1; // 掩码 15（二进制 0000...00001111）

        // 使用位运算 (capacity - 1) & hash 快速计算落入的桶下标 index
        int index1 = mask & disturbedHash1; // 计算 key1 对应的数组下标
        int index2 = mask & disturbedHash2; // 计算 key2 对应的数组下标

        // 输出演示信息
        System.out.println("【为什么用 (n - 1) & hash 代替 % 取模？】"); // 说明原因
        System.out.println("  1. 当容量 n 为 2 的整数次幂时，n - 1 的二进制全部低位都是 1。"); // 解释 2 的幂特性
        System.out.println("  2. 位与运算 & 比十进制除法取模 % 在 CPU 指令集层面效率高几十倍！"); // 解释性能优势
        System.out.println("  3. 扰动函数 (h ^ (h >>> 16)) 将高 16 位与低 16 位混合，防止低位特征过少导致严重 Hash 碰撞。\n"); // 解释扰动函数作用

        System.out.printf("Key1: '%s' -> 原始HashCode=%d, 扰动后Hash=%d, 数组索引(下标)=%d%n", // 格式化输出 key1 详情
                key1, h1, disturbedHash1, index1); // 参数传入
        System.out.printf("Key2: '%s' -> 原始HashCode=%d, 扰动后Hash=%d, 数组索引(下标)=%d%n", // 格式化输出 key2 详情
                key2, h2, disturbedHash2, index2); // 参数传入
    } // demonstrateHashAndIndexCalculation 结束

    /**
     * 第二模块：演示 JDK 1.8 的扩容机制与高低位链表拆分原理
     *
     * 【核心八股文问题】：
     * JDK 1.7 扩容时：需要对每个节点重新计算 index（重新 hash），且使用【头插法】导致并发 resize 时出现死循环环形链表。
     * JDK 1.8 扩容时：使用【尾插法】保持原有顺序（杜绝死循环），且通过 `(e.hash & oldCap) == 0` 的位运算巧妙将原链表一分为二！
     *   - 若 (e.hash & oldCap) == 0：新位置 = 原位置 index（低位链表 loHead / loTail）
     *   - 若 (e.hash & oldCap) != 0：新位置 = 原位置 index + oldCap（高位链表 hiHead / hiTail）
     */
    private static void demonstrateResizeAndHighLowBitSplit() { // 演示扩容高低位拆分
        int oldCap = 16; // 假设扩容前容量为 16（二进制: 0001 0000）
        int newCap = oldCap << 1; // 扩容后容量翻倍为 32（二进制: 0010 0000）
        int targetIndex = 5; // 假设我们研究原本都落在桶下标 5 的一条长链表

        System.out.printf("当前扩容场景：原容量 oldCap=%d -> 新容量 newCap=%d，观察原桶下标 index=%d 上的链表迁移：%n", // 打印场景介绍
                oldCap, newCap, targetIndex); // 参数传入

        // 构造几个原本落在 index 5 的模拟 Node 节点
        // 节点 1: hash 值为 5（二进制 0000 0101） -> 5 & 15 = 5
        Node n1 = new Node(5, "Node_Hash_5", "V1", null); // 创建节点 1
        // 节点 2: hash 值为 21（二进制 0001 0101） -> 21 & 15 = 5
        Node n2 = new Node(21, "Node_Hash_21", "V2", null); // 创建节点 2
        // 节点 3: hash 值为 37（二进制 0010 0101） -> 37 & 15 = 5
        Node n3 = new Node(37, "Node_Hash_37", "V3", null); // 创建节点 3
        // 节点 4: hash 值为 53（二进制 0011 0101） -> 53 & 15 = 5
        Node n4 = new Node(53, "Node_Hash_53", "V4", null); // 创建节点 4

        // 将它们串联成一条单向链表
        n1.next = n2; // n1 -> n2
        n2.next = n3; // n2 -> n3
        n3.next = n4; // n3 -> n4

        // JDK 1.8 扩容的核心双指针结构：低位链表（loHead/loTail）与高位链表（hiHead/hiTail）
        Node loHead = null, loTail = null; // 低位链表头尾指针（保留在原 index 位置）
        Node hiHead = null, hiTail = null; // 高位链表头尾指针（迁移到 index + oldCap 位置）

        // 遍历原桶下标上的整个单向链表
        Node current = n1; // 从头节点开始遍历
        while (current != null) { // 循环直到链表末尾
            Node nextNode = current.next; // 暂存下一个节点，防止指针修改后断链

            // 核心八股考点：判断 (e.hash & oldCap) 是否为 0
            // 为什么？因为扩容后掩码多了最高的一位（例如 16 的第 5 位为 1），只需看节点的该位是 0 还是 1
            if ((current.hash & oldCap) == 0) { // 如果与 oldCap 的与运算结果为 0
                if (loTail == null) { // 如果低位链表目前为空
                    loHead = current; // 头指针指向当前节点
                } else { // 如果低位链表已有节点
                    loTail.next = current; // 尾插法挂在末尾
                } // 条件分支结束
                loTail = current; // 更新低位尾指针为当前节点
            } else { // 如果 (current.hash & oldCap) != 0，说明新增加的位是 1
                if (hiTail == null) { // 如果高位链表目前为空
                    hiHead = current; // 头指针指向当前节点
                } else { // 如果高位链表已有节点
                    hiTail.next = current; // 尾插法挂在末尾
                } // 条件分支结束
                hiTail = current; // 更新高位尾指针为当前节点
            } // 条件分支结束

            current = nextNode; // 游标后移处理下一个节点
        } // while 循环结束

        // 切断尾节点的 next 引用，防止形成环或带有多余引用
        if (loTail != null) { // 如果低位链表非空
            loTail.next = null; // 显式置空低位尾节点的 next
        } // 检查结束
        if (hiTail != null) { // 如果高位链表非空
            hiTail.next = null; // 显式置空高位尾节点的 next
        } // 检查结束

        // 打印低位链表拆分结果
        System.out.printf("  [低位链表 Lo-List] -> 留在新数组原下标 [%d] 处的节点:%n", targetIndex); // 打印低位链表信息
        printNodeChain(loHead, oldCap, newCap, targetIndex); // 打印低位链表详情

        // 打印高位链表拆分结果
        int newHighIndex = targetIndex + oldCap; // 计算高位链表在新数组中的下标 (5 + 16 = 21)
        System.out.printf("  [高位链表 Hi-List] -> 迁移到新数组下标 [%d + %d = %d] 处的节点:%n", // 打印高位链表信息
                targetIndex, oldCap, newHighIndex); // 参数传入
        printNodeChain(hiHead, oldCap, newCap, newHighIndex); // 打印高位链表详情

        System.out.println("  ==> 结论：JDK 1.8 扩容无需重新计算 hash，通过 (e.hash & oldCap) 快速均分链表，且尾插法避免了死循环！"); // 打印结论
    } // demonstrateResizeAndHighLowBitSplit 结束

    /**
     * 辅助方法：打印一条链表上的所有节点详情及二进制验证
     */
    private static void printNodeChain(Node head, int oldCap, int newCap, int actualIndex) { // 打印链表节点详情
        Node curr = head; // 游标指向头节点
        while (curr != null) { // 循环遍历
            int bitResult = curr.hash & oldCap; // 计算与 oldCap 的与运算结果
            int newMask = newCap - 1; // 新掩码（31，即 0001 1111）
            int recomputedIndex = curr.hash & newMask; // 重新计算的新下标验证
            System.out.printf("    - Key: %-14s | Hash: %2d (0b%8s) | hash & oldCap=%2d | 校验新下标: %d%n", // 格式化打印
                    curr.key, curr.hash, String.format("%8s", Integer.toBinaryString(curr.hash)).replace(' ', '0'), bitResult, recomputedIndex); // 传入二进制与下标
            curr = curr.next; // 移至下一个节点
        } // 循环结束
    } // printNodeChain 结束

    /**
     * 第三模块：深度对比分析 —— 为什么 HashMap 选择【红黑树】而不是【AVL 树】？
     *
     * 【核心对比解析】：
     * 1. 平衡严格程度：
     *    - AVL 树：【严格平衡二叉搜索树】，任何节点的左右子树高度差绝对值 <= 1。树高极限控制在 ~ 1.44 * log2(N)。
     *    - 红黑树：【非严格（弱）平衡二叉搜索树】，从根到叶子的最长路径不超过最短路径的 2 倍（黑高相同）。树高极限在 ~ 2 * log2(N + 1)。
     *
     * 2. 查询性能：
     *    - AVL 树由于树高更矮，纯【查询】性能略优于红黑树（但优势微乎其微，尤其在 HashMap 一个桶内节点通常在几十以内）。
     *
     * 3. 插入与删除的重平衡代价（致命差异）：
     *    - 插入节点：
     *        * AVL 树：最多需要 2 次旋转。
     *        * 红黑树：最多需要 2 次旋转 + 若干次变色（变色只是改字段值，CPU 开销远低于树旋转）。
     *    - 删除节点：
     *        * AVL 树：可能引发一路向上追溯的多米诺骨牌式旋转，最坏情况下需要 O(log N) 次旋转调整！
     *        * 红黑树：最坏情况下也【仅需最多 3 次旋转】即可重新恢复红黑平衡！
     *
     * 4. 在 HashMap 场景下的选型总结：
     *    - HashMap 是一个读写混用、高频增删改查的数据结构。
     *    - 树化仅用于解决极端的 Hash 冲突，节点数通常很小（一般在 8 ~ 64 之间）。
     *    - AVL 树严格的平衡条件会导致每次 put/remove 伴随频繁甚至全树链式的旋转调整，写性能严重下降。
     *    - 红黑树以微弱的树高代价换取了极少的旋转次数（插入最多2次，删除最多3次），综合吞吐量远高于 AVL 树！
     */
    private static void demonstrateWhyRedBlackTreeOverAVL() { // 演示红黑树 vs AVL 树选型对比
        System.out.println("【为什么 HashMap 选用红黑树而不是 AVL 树？深度特性比对表】：\n"); // 打印说明

        // 打印表头
        System.out.printf("%-18s | %-28s | %-28s%n", "对比维度 / 考点", "AVL 树 (平衡二叉搜索树)", "红黑树 (Red-Black Tree)"); // 打印维度标题
        System.out.println("-------------------+------------------------------+------------------------------"); // 分割线

        // 维度 1：平衡严格度
        System.out.printf("%-18s | %-28s | %-28s%n", "平衡严格度", "严格平衡 (左右子树高度差 <= 1)", "近似弱平衡 (最长路径 <= 最短路径 2 倍)"); // 打印行 1

        // 维度 2：最大树高
        System.out.printf("%-18s | %-28s | %-28s%n", "最大树高 (N个节点)", "≈ 1.44 * log2(N)", "≈ 2.00 * log2(N + 1)"); // 打印行 2

        // 维度 3：查找性能
        System.out.printf("%-18s | %-28s | %-28s%n", "查找操作 (Search)", "极快 (O(log N)，树高度最低)", "很快 (O(log N)，常数因子稍大一点点)"); // 打印行 3

        // 维度 4：插入旋转代价
        System.out.printf("%-18s | %-28s | %-28s%n", "插入重平衡旋转次数", "最多 2 次旋转", "最多 2 次旋转 (伴随低成本颜色翻转)"); // 打印行 4

        // 维度 5：删除旋转代价（最关键差异）
        System.out.printf("%-18s | %-28s | %-28s%n", "删除重平衡旋转次数", "可能引发 O(log N) 次级联向上旋转", "【最多只需 3 次旋转】即可恢复平衡！"); // 打印行 5

        // 维度 6：内存占用
        System.out.printf("%-18s | %-28s | %-28s%n", "额外存储开销", "每个节点存高度差 int balance", "每个节点存 1 个 bit (红/黑颜色)"); // 打印行 6

        // 维度 7：适用场景
        System.out.printf("%-18s | %-28s | %-28s%n", "最佳适用场景", "以查询为主、极少插入删除的数据集", "增删改查高频并发的动态集合 (如 HashMap)"); // 打印行 7

        System.out.println("-------------------+------------------------------+------------------------------"); // 分割线

        System.out.println("\n【树化条件补充（为什么阈值是 8 和 64？）】："); // 树化阈值解释
        System.out.println("  1. 泊松分布概率：在负载因子 0.75 且良好 Hash 算法下，单个桶节点数达到 8 的概率不足一千万分之一（0.00000006）。"); // 概率考点
        System.out.println("  2. 如果链表长度真达到了 8，通常说明遇到了严重的 Hash 碰撞甚至 Hash 碰撞攻击，必须引入红黑树兜底将 O(N) 降为 O(log N)。"); // 性能兜底
        System.out.println("  3. 若总表容量 < 64（MIN_TREEIFY_CAPACITY），优先执行 resize() 扩容分散元素，只有容量达到 64 且链表长 >= 8 才真正树化。"); // 最小树化容量考点
        System.out.println("  4. 为什么退化阈值是 6 而不是 7？留出 6 到 8 的缓冲空间（差值为 2），防止在临界点频繁添加/删除导致【链表与树反复剧烈震荡转换】！"); // 震荡防护考点
    } // demonstrateWhyRedBlackTreeOverAVL 结束

    /**
     * 第四模块：八股文面试要点快速提炼与速记
     */
    private static void printInterviewSummary() { // 打印八股文总结
        List<String> keyPoints = new ArrayList<>(); // 创建要点列表收集信息
        keyPoints.add("1. 数据结构：JDK 1.7 是【数组 + 单向链表】，JDK 1.8 是【数组 + 单向链表 + 红黑树】。"); // 要点 1
        keyPoints.add("2. 寻址算法：(n - 1) & hash，保证数组长度 n 是 2 的幂次方，用位与代替取模提升性能。"); // 要点 2
        keyPoints.add("3. 扰动函数：(h ^ (h >>> 16))，将高 16 位与低 16 位混合，降低 Hash 碰撞概率。"); // 要点 3
        keyPoints.add("4. 扩容机制：容量扩大为 2 倍，JDK 1.8 通过 (hash & oldCap) == 0 划分高低位链表，尾插法杜绝了 1.7 的死循环。"); // 要点 4
        keyPoints.add("5. 树化阈值：链表节点数 >= 8 且 table 容量 >= 64 时树化；节点数 <= 6 时退化为链表（防止反复震荡）。"); // 要点 5
        keyPoints.add("6. 为什么选红黑树：红黑树在维持弱平衡的前提下，插入最多 2 次旋转，删除最多 3 次旋转，综合写性能与内存开销远优于频繁级联旋转的 AVL 树！"); // 要点 6

        // 遍历输出所有要点
        for (String point : keyPoints) { // 增强 for 循环
            System.out.println("  * " + point); // 逐条打印
        } // 循环结束
    } // printInterviewSummary 结束

} // HashMapStructureDemo 类结束
