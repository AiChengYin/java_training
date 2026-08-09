package com.yinaicheng.jvm;

/**
 * 演示：JVM 栈内存（Java Virtual Machine Stack）的本质
 * 
 * 💡 面试八股文核心考点：
 * 1. 线程私有：每个线程都有自己独立的栈空间，互不干扰。
 * 2. 栈帧 (Stack Frame)：线程每次调用一个方法，就会打包一个“栈帧”压入栈中。方法结束，栈帧出栈。
 * 3. 局部变量表：栈帧里存放了该方法的局部变量（基本数据类型如 int，以及对象的引用，注意：对象实例本身在堆里）。
 * 4. 天生线程安全：因为栈是线程私有的，所以操作局部变量绝对不会引发多线程并发安全问题！
 */
public class JvmStackMemoryDemo {

    // 【反面教材】：这是一个【堆/方法区】里的共享变量（所有线程可见）
    // 多个线程同时修改它，必定存在并发安全问题！
    private static int sharedHeapVar = 0;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== 深入理解 JVM 栈内存：线程私有 vs 线程共享 ===\n");

        // 创建两个线程，去并发执行同一个方法
        Thread t1 = new Thread(() -> executeMethod(), "线程 A");
        Thread t2 = new Thread(() -> executeMethod(), "线程 B");

        t1.start();
        t2.start();

        t1.join(); // 等待两线程执行完毕
        t2.join();

        System.out.println("\n=== 最终执行结果对比 ===");
        // 因为并发覆盖，共享变量的结果极大可能小于 20000
        System.out.println("🚨 堆内存共享变量 (sharedHeapVar) 的值：" + sharedHeapVar + " (发生数据丢失！)");
    }

    /**
     * 演示方法：当线程开始执行此方法时，JVM 会为该线程创建一个【栈帧 (Stack Frame)】并压入它的专属栈中。
     */
    private static void executeMethod() {
        
        // -------------------------------------------------------------
        // 【核心考点 1】：局部变量存在哪里？
        // localStackVar 是【局部变量】，物理上存放在当前线程的【栈帧 -> 局部变量表】中！
        // 因为每个线程都有自己的栈帧，所以线程 A 和线程 B 各自拥有一个完全独立的 localStackVar，互不干扰！
        // -------------------------------------------------------------
        int localStackVar = 0; 
        
        // -------------------------------------------------------------
        // 【核心考点 2】：对象到底在哪里？
        // objRef 这个“引用变量（指针）”存放在【栈内存（局部变量表）】里！
        // 但是通过 new 关键字创建出来的 Object 实例本身，却存放在【堆内存】里！
        // -------------------------------------------------------------
        Object objRef = new Object(); 

        // 模拟执行 10000 次耗时/累加操作
        for (int i = 0; i < 10000; i++) {
            
            // 场景 A：对栈内存的局部变量进行累加
            // 【天生线程安全】：不需要加任何锁（synchronized），最后每个线程自己算出来的一定是完整的 10000。
            localStackVar++; 
            
            // 场景 B：对堆内存的共享变量进行累加
            // 【线程不安全】：发生了竞态条件，多个线程互相覆盖了对方的计算结果。
            sharedHeapVar++; 
        }

        // 方法执行到结尾，当前【栈帧】准备出栈，局部变量被直接销毁（无需等待垃圾回收 GC）
        System.out.println(Thread.currentThread().getName() + " 运行结束。✅ 它的私有栈局部变量 (localStackVar) 值为：" + localStackVar);
    }
}
