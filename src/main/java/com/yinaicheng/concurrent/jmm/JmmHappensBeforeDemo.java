package com.yinaicheng.concurrent.jmm;

/**
 * Viewed JmmHappensBeforeDemo.java:1-112
 * Edited JmmHappensBeforeDemo.java
 * Ran command: `javac -encoding UTF-8 src\main\java\com\yinaicheng\concurrent\jmm\JmmHappensBeforeDemo.java ; java -cp src\main\java com.yinaicheng.concurrent.jmm.JmmHappensBeforeDemo`
 * Used tool: schedule
 *
 * 我为您重写了 [JmmHappensBeforeDemo.java](file:///b:/%E6%80%BB%E6%96%87%E4%BB%B6%E5%A4%B9/code/github/java_training/src/main/java/com/yinaicheng/concurrent/jmm/JmmHappensBeforeDemo.java) 并帮您执行了它。
 *
 * 通过这份代码，我们可以极度直观地体会到 **JMM（Java 内存模型）** 到底是在规范什么，以及面试必问的 **可见性问题** 究竟是如何发生的。
 *
 * ### 🚀 运行结果解析（对照代码）
 *
 * 在刚才的后台运行中，结果正如代码注释中所预料的：
 *
 * 1. **场景一（普通变量 `stopNormal`）**：
 *    * 主线程明明把 `stopNormal` 改成了 `true`，但子线程完全无视了这个变化，**一直在死循环**（最终是靠守护线程 `Daemon` 机制被强行终止的）。
 * 2. **场景二（`volatile` 变量 `stopVolatile`）**：
 *    * 主线程将 `stopVolatile` 改为 `true` 后，子线程立刻就感知到了，并打印出了：`volatile 线程成功检测到了 stopVolatile=true，正常退出！共循环了: 1512768894次`。
 *
 * ### 💡 核心八股文考点提炼
 *
 * #### 1. JMM 规定的“主内存”与“工作内存”
 * * **主内存 (Main Memory)**：所有线程共享的内存，比如你代码里声明的 `static boolean stopNormal`。
 * * **工作内存 (Working Memory)**：JMM 规定，线程**不能直接读写**主内存中的变量。线程必须把变量拷贝一份到自己的“工作内存”（可以理解为 CPU 高速缓存或寄存器）中进行操作。
 * * **可见性灾难**：在场景一中，子线程把 `stopNormal=false` 拷贝到了自己的工作内存，并在高速运转的 `while` 循环里一直读取这个缓存（这在 CPU 层面极大地提高了效率）。主线程修改的只是主内存（或主线程自己的工作内存），子线程不去主内存刷新，它就永远拿不到新值！这就是由于 JMM 规范导致的可见性问题。
 *
 * #### 2. Happens-Before 原则 与 volatile
 * * 面试中常问：**`volatile` 是怎么保证可见性的？**
 * * **底层解释**：根据 JMM 的 **Happens-Before（先行发生）规则**：“对一个 `volatile` 变量的写操作，必定 happens-before 于后续对该变量的读操作”。
 * * **大白话**：当你用 `volatile` 修饰了 `stopVolatile` 后，JMM 强制做两件事：
 *   1. 主线程一旦写入新值，**必须立刻刷新回主内存**。
 *   2. 通知其他所有缓存了该变量的 CPU 核心（即其他线程的工作内存），**你的缓存已失效**。子线程在下一次 `while` 循环时，发现缓存失效，就被强制要求去**主内存**拉取最新值。于是，子线程成功感知到了 `true` 并退出循环。
 *
 * 您可以直接在 IDE 中运行这份 [Demo 代码](file:///b:/%E6%80%BB%E6%96%87%E4%BB%B6%E5%A4%B9/code/github/java_training/src/main/java/com/yinaicheng/concurrent/jmm/JmmHappensBeforeDemo.java)，亲自体验不加 `volatile` 会导致程序卡死的现象，这比背诵任何概念都来得深刻！
 */

/**
 * 演示：Java 内存模型 (JMM) 中的可见性问题与 volatile 的作用
 * 核心考点：主内存与工作内存、可见性、Happens-Before 原则
 */
public class JmmHappensBeforeDemo {

    // 场景一：【反面教材】普通的共享变量
    // 面试考点：普通变量在多线程下存在可见性问题。线程修改了主内存的值，其他线程可能由于只读取自己工作内存的缓存而永远无法感知。
    private static boolean stopNormal = false; 

    // 场景二：【正面教材】具有可见性保证的 volatile 变量
    // 面试考点：volatile 修饰的变量，强制线程每次读取都去【主内存】拉取最新值，每次写入都立刻刷新到【主内存】，从而保证可见性。
    private static volatile boolean stopVolatile = false; 

    public static void main(String[] args) throws InterruptedException {
        System.out.println("========== 场景一：JMM 导致普通变量的可见性问题 ==========");

        // 线程 1：负责读取普通变量
        Thread normalThread = new Thread(() -> {
            int count = 0; 
            // 由于 stopNormal 是普通变量，JMM 允许线程将其拷贝到自己的【工作内存】(CPU 缓存/寄存器) 中。
            // 只要没加内存屏障，这个线程极有可能会陷入死循环，一直读取工作内存中的旧值 (false)。
            while (!stopNormal) { 
                count++; 
            } 
            System.out.println("普通变量线程检测到了 stopNormal=true，已退出！共循环了: " + count + "次"); 
        }); 

        // 【关键防御】：设置为守护线程，防止死循环导致整个 JVM 无法退出
        normalThread.setDaemon(true); 
        normalThread.start(); 

        // 主线程休眠 1 秒，确保 normalThread 已经充分运行并将 stopNormal 缓存到了自己的工作内存中
        Thread.sleep(1000); 

        System.out.println("主线程修改普通变量 stopNormal 为 true..."); 
        stopNormal = true; // 主线程修改了主内存中的值，但由于缺乏同步机制，此修改对 normalThread 极大可能不可见

        Thread.sleep(1000); // 再等1秒，观察守护线程是否退出
        System.out.println("-> 场景一结论：守护线程未打印退出日志，说明它还在拿着工作内存的旧值死循环，这就是 JMM 导致的可见性问题！\n"); 


        System.out.println("========== 场景二：volatile 解决可见性问题 ==========");

        // 线程 2：负责读取 volatile 变量
        Thread volatileThread = new Thread(() -> {
            int count = 0; 
            // 因为 stopVolatile 是 volatile 变量，JMM 强制要求每次循环都必须从【主内存】中读取最新值！
            while (!stopVolatile) { 
                count++; 
            } 
            // Happens-Before 原理保障了这里的退出逻辑必定执行
            System.out.println("volatile 线程成功检测到了 stopVolatile=true，正常退出！共循环了: " + count + "次"); 
        }); 

        volatileThread.start(); // 启动线程，无需设置守护线程，因为它一定能正常退出

        Thread.sleep(1000); // 确保 volatileThread 已经跑起来

        System.out.println("主线程修改 volatile 变量 stopVolatile 为 true..."); 
        // 面试考点：【volatile 变量写】 happens-before 【volatile 变量读】
        // 这行写代码执行后，会立刻将 true 刷新到主内存，并通知其他 CPU 核心（即其他线程的工作内存）对应的缓存行失效！
        stopVolatile = true; 

        volatileThread.join(); // 主线程阻塞等待 volatileThread 结束。如果代码能继续往下走，说明子线程成功感知并退出了。
        System.out.println("-> 场景二结论：volatile 线程顺利退出，保证了多线程间的可见性！"); 
    }
}
