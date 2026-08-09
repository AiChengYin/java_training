package com.yinaicheng.concurrent.deadlock; // 声明包名，按并发主题组织代码

/*
Created DeadlockDemo.java

演示代码已经为您生成完毕，您可以直接在开发工具中运行来体会这个经典的死锁现象！

### 1. 演示代码位置
点击此处即可查看并运行代码：
[DeadlockDemo.java](file:///b:/%E6%80%BB%E6%96%87%E4%BB%B6%E5%A4%B9/code/github/java_training/src/main/java/com/yinaicheng/concurrent/deadlock/DeadlockDemo.java)

*注意：运行后，由于发生了死锁，程序会永久卡死，不会抛出异常也不会退出，您需要手动点击 IDEA 的红点（停止按钮）来结束程序。*

### 2. 八股文核心总结：什么是死锁？如何预防和排查？

在面试中遇到这个问题，您可以结合代码中的例子，按这三个模块清晰地回答：

#### 一、 什么是死锁？
死锁是指两个或两个以上的线程在执行过程中，**因为争夺资源而造成的一种互相等待的现象**。
产生死锁必须同时满足四个条件（打破其中一个即可破坏死锁）：
1. **互斥**：资源只能被一个线程占用（代码里的 `synchronized`）。
2. **请求与保持**：线程 1 拿着 A 锁的同时，还去请求 B 锁，且不释放 A 锁。
3. **不可剥夺**：线程拿到的锁在自己用完之前，不能被别的线程强行抢走。
4. **循环等待**：线程 1 等待 线程 2 占有的资源，线程 2 也在等待 线程 1 占有的资源，形成了一个死循环。

#### 二、 如何排查死锁？（实战考点）
如果生产环境发生了死锁，CPU 使用率不一定会飙高（因为线程在挂起等待），但是程序会失去响应。排查步骤如下：
1. **获取进程号 (PID)**：在终端执行 `jps` 或 `jps -l` 命令，找到当前卡死的 Java 程序的 PID。
2. **导出线程快照**：执行 `jstack <PID>` 命令。
3. **分析日志**：JDK 的 `jstack` 工具非常智能，如果你拉到日志的最下面，它会明确地打印出一行大字：**`Found one Java-level deadlock:`**，并且会指出哪几个线程卡在了哪一行代码、互相在等待什么内存地址的锁，一目了然。
4. *补充*：如果你有可视化界面，使用 `JConsole` 或 `VisualVM`，点击“线程”面板里的“检测死锁”按钮也能立刻查出来。

#### 三、 如何预防死锁？
在代码设计上，通常有三种手段：
1. **固定加锁顺序**（最常用）：规定所有线程必须严格按照 `先获取 lockA，再获取 lockB` 的顺序进行，消除“循环等待”条件（您可以尝试把代码里线程 2 的加锁顺序改一改，死锁就消失了）。
2. **设置超时时间**：放弃使用底层的 `synchronized`，改用 `java.util.concurrent` 包下的 `ReentrantLock`。它提供了一个 `tryLock(long time, TimeUnit unit)` 方法。如果拿不到锁，过一会就超时返回，释放自己已有的锁，从而打破“请求与保持”条件。
3. **尽量减小锁的粒度**：不要把一堆无关的操作放在一个大锁里面，更不要在持有一把锁的时候去调用其他模块的未知代码。
 */

// 这是一个演示 Java 线程死锁（Deadlock）产生原因及排查方式的主类
public class DeadlockDemo {

    // 资源 A，可以看作是数据库中的一张表，或者内存中的一个共享对象
    private static final Object lockA = new Object();
    
    // 资源 B，可以看作是另一张表，或者另一个共享对象
    private static final Object lockB = new Object();

    // 程序的入口主函数
    public static void main(String[] args) {
        
        System.out.println(">>> 程序启动，准备模拟死锁场景...");
        System.out.println(">>> 运行后，程序将永远不会自动退出，请手动停止。");
        System.out.println(">>> 请在控制台或终端使用 jstack 排查死锁。");

        // 【考点：死锁的产生条件】
        // 死锁通常发生在多个线程试图以【不同的顺序】获取多个【互斥的资源】时。

        // 线程 1：先获取 lockA，再获取 lockB
        Thread thread1 = new Thread(() -> {
            // 尝试获取资源 A 的锁（互斥且不可抢占）
            synchronized (lockA) {
                System.out.println("线程 1: 成功获取到了 lockA，正在处理...");
                
                try {
                    // 休眠 1 秒钟，确保线程 2 有足够的时间去获取 lockB
                    // 这一步是为了让线程调度导致资源请求发生交叉（请求与保持条件）
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                
                System.out.println("线程 1: 尝试获取 lockB...");
                // 尝试获取资源 B 的锁。此时 lockB 已经被线程 2 占有，所以线程 1 阻塞等待
                synchronized (lockB) {
                    System.out.println("线程 1: 成功获取到了 lockB！（如果死锁，这句话永远打不出来）");
                }
            }
        }, "Thread-Demo-1");

        // 线程 2：先获取 lockB，再获取 lockA (顺序与线程 1 刚好相反，这就形成了【循环等待】)
        Thread thread2 = new Thread(() -> {
            // 尝试获取资源 B 的锁
            synchronized (lockB) {
                System.out.println("线程 2: 成功获取到了 lockB，正在处理...");
                
                try {
                    // 同样休眠 1 秒钟，确保线程 1 获取了 lockA
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                
                System.out.println("线程 2: 尝试获取 lockA...");
                // 尝试获取资源 A 的锁。此时 lockA 已经被线程 1 占有，所以线程 2 阻塞等待
                synchronized (lockA) {
                    System.out.println("线程 2: 成功获取到了 lockA！（如果死锁，这句话永远打不出来）");
                }
            }
        }, "Thread-Demo-2");

        // 启动线程 1
        thread1.start();
        // 启动线程 2
        thread2.start();

        // 此时，线程 1 拿着 A 等 B，线程 2 拿着 B 等 A，谁都不松手，造成了经典的死锁现象。
    }
}
