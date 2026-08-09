package com.yinaicheng.jvm;

import java.util.ArrayList;
import java.util.List;

/**
 *
 * Edited JmmHappensBeforeDemo.java
 * Created JvmMemoryStructureDemo.java
 * Ran command: `javac -encoding UTF-8 src\main\java\com\yinaicheng\jvm\JvmMemoryStructureDemo.java ; java -Xmx20m -Xss256k -cp src\main\java com.yinaicheng.jvm.JvmMemoryStructureDemo`
 *
 * 💡 **【面试避坑指南】**：在开始讲解之前，有一个极其重要的概念需要先澄清！
 * 很多初学者和面试者会把 **JMM (Java 内存模型)** 和 **JVM 内存结构 (运行时数据区)** 搞混。
 * 1. **JMM (Java Memory Model)**：也就是我们上一个 Demo 演示的。它管的是【多线程并发】，解决的是工作内存和主内存之间的**可见性**、指令重排等问题（如 `volatile` 的原理）。
 * 2. **JVM 内存结构 (JVM 内存管理机制)**：管的是【内存的分配与垃圾回收】。它包含的是堆、栈、方法区等。
 *
 * 当面试官问到“内存管理机制”或“垃圾回收、OOM”时，通常是指后者（JVM 内存结构）。为了帮您彻底理清这个概念，我基于 `Backend Demo Generator` 技能为您编写了全新的演示代码：[JvmMemoryStructureDemo.java](file:///b:/%E6%80%BB%E6%96%87%E4%BB%B6%E5%A4%B9/code/github/java_training/src/main/java/com/yinaicheng/jvm/JvmMemoryStructureDemo.java)。
 *
 * 这份代码通过**故意制造内存溢出**，极度直观地展示了 JVM 中两大最核心的内存区域是怎么管理的。
 *
 * ### 🚀 运行结果解析（对照代码）
 * 刚才我在后台为您执行了这段代码，并故意加了限制内存的启动参数：`java -Xmx20m -Xss256k ...`（把堆内存限制在 20MB，栈容量限制在 256KB）。
 *
 * 控制台成功输出了以下现象：
 *
 * #### 1. Java 虚拟机栈 (Stack) 溢出
 * * **它的管理机制**：**栈管运行**。线程每调用一个方法，JVM 就会创建一个“栈帧”（里面存着局部变量等），压入这个线程专属的栈内存中。方法执行完就出栈。
 * * **八股文考点（什么时候会溢出？）**：代码中通过无限递归调用 `testStackOverflow`，导致栈帧只入不出。最终栈空间被撑爆，成功抛出了 `java.lang.StackOverflowError`。
 *
 * #### 2. Java 堆 (Heap) 溢出
 * * **它的管理机制**：**堆管存储**。几乎所有的“对象实例”（如 `new` 出来的数组、对象）都存放在堆里。这也是 **GC（垃圾回收器）** 工作的核心区域。
 * * **八股文考点（什么情况会 OOM？）**：代码中在死循环里不断 `new` 出 1MB 大小的数组对象，而且致命的是把它们放进了 `staticList` 中。因为静态集合的生命周期很长，GC 发现这些对象“还在被引用”，所以**拒绝回收它们**。
 * * **结果**：当循环到第 9 次分配了约 9MB 左右时，原本就被限制只有 20MB 的堆空间直接被榨干，抛出了鼎鼎大名的 `java.lang.OutOfMemoryError : Java heap space`！
 *
 * ---
 *
 * 您可以直接在 IDE 中点开 [Demo 代码](file:///b:/%E6%80%BB%E6%96%87%E4%BB%B6%E5%A4%B9/code/github/java_training/src/main/java/com/yinaicheng/jvm/JvmMemoryStructureDemo.java) 查看详细的逐行注释。如果在 IDE 里想重现秒级 OOM 的效果，记得在 Run Configuration 中配置 VM options 为 `-Xmx20m -Xss256k` 哦！
 * 演示：JVM 内存管理机制（运行时数据区）
 * 
 * 💡【面试避坑指南】：
 * 很多面试者会把 "JMM (Java 内存模型)" 和 "JVM 内存结构" 搞混。
 * 1. JMM (Java Memory Model)：管的是【多线程并发】，即主内存、工作内存、可见性、指令重排（咱们上一个 Demo 讲的）。
 * 2. JVM 内存结构：管的是【内存管理与分配】，即堆、栈、方法区、垃圾回收等。
 * 当听到“内存管理机制”时，通常是指后者（JVM 运行时数据区）。
 *
 * 本 Demo 通过故意制造内存溢出（OOM / StackOverflow），直观展示两大核心内存区域的作用。
 */
public class JvmMemoryStructureDemo {

    // 静态变量：用于保持对象的强引用，防止被垃圾回收(GC)回收
    private static List<byte[]> staticList = new ArrayList<>();

    public static void main(String[] args) {
        System.out.println("=== JVM 内存管理机制实战演示 ===\n");
        System.out.println("⚠️ 友情提示：为了快速演示溢出现象，请在运行此 Demo 时添加 JVM 参数：-Xmx20m -Xss256k");
        
        try {
            // 场景 1：演示栈溢出 (StackOverflowError)
            System.out.println("\n[1] 开始演示 Java 虚拟机栈 (Stack) 溢出...");
            System.out.println("  -> 栈的作用：管理方法调用。每个方法的执行都会打包成一个'栈帧'压入栈中。");
            System.out.println("  -> 触发条件：无限递归导致栈帧撑爆了线程的栈空间。");
            testStackOverflow(1);
        } catch (Throwable e) { 
            // 注意：必须捕获 Throwable，因为 StackOverflowError 和 OutOfMemoryError 是 Error，不是 Exception
            System.out.println("  🚨 成功触发异常: " + e.getClass().getName());
        }

        try {
            // 场景 2：演示堆溢出 (OutOfMemoryError: Java heap space)
            System.out.println("\n[2] 开始演示 Java 堆 (Heap) 溢出...");
            System.out.println("  -> 堆的作用：存放几乎所有的'对象实例'，也是垃圾回收器(GC)管理的主要区域。");
            System.out.println("  -> 触发条件：不断 new 大对象，且不让 GC 回收（保持强引用），导致堆空间耗尽。");
            testHeapOOM();
        } catch (Throwable e) {
            System.out.println("  🚨 成功触发异常: " + e.getClass().getName() + " : " + e.getMessage());
        }
        
        System.out.println("\n=== 演示结束 ===");
    }

    /**
     * 场景一：测试栈溢出 (Stack)
     * 面试八股文考点：什么情况下会导致 StackOverflowError？
     * 答：当线程请求的栈深度大于虚拟机所允许的深度时（如无终止条件的递归）。
     */
    private static void testStackOverflow(int depth) {
        // 递归调用自己，每次调用都会把当前方法的信息（局部变量表、操作数栈等）作为一个栈帧压入栈中
        // 深度不断增加，最终必然超过 -Xss 参数设置的栈容量
        testStackOverflow(depth + 1); 
    }

    /**
     * 场景二：测试堆溢出 (Heap)
     * 面试八股文考点：什么情况下会导致 OutOfMemoryError: Java heap space？
     * 答：堆内存中存在大量存活的对象，且空间不足以分配新对象，同时 GC 也无法回收空间时。
     */
    private static void testHeapOOM() {
        int count = 1;
        while (true) {
            // 每次分配 1MB 的大数组对象（这些对象实例物理上分配在【堆】中）
            byte[] oneMB = new byte[1024 * 1024]; 
            
            // 将对象加入静态集合 staticList，保持强引用！
            // 因为 staticList 是类级别的，与类的生命周期一样长，
            // 导致 GC (垃圾回收器) 认为这些 1MB 的对象还在被使用，拒绝回收它们。
            staticList.add(oneMB); 
            
            System.out.println("     已分配 " + count + " MB 数据到堆内存...");
            count++;
        }
    }
}
