package com.yinaicheng.concurrent.lock;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;

/**
 * 演示：手写最简版的 ReentrantLock (可重入锁)
 * 面试八股文核心技术点：CAS 抢锁 + 线程独占标记 (实现可重入) + 等待队列 + LockSupport 阻塞/唤醒。
 */
public class SimpleReentrantLockDemo {

    /**
     * 手写的简化版可重入锁
     */
    static class SimpleReentrantLock {

        // 核心属性 1：记录当前是哪个线程独占了这把锁（初始为 null，表示没有线程占有）
        // 使用 AtomicReference 是为了后续能够使用 CAS (Compare-And-Set) 进行原子操作抢锁
        private final AtomicReference<Thread> owner = new AtomicReference<>(null);

        // 核心属性 2：记录锁的重入次数。
        // 因为只有独占锁的线程才能修改它，所以不需要用 AtomicInteger，普通的 int 即可。
        private int count = 0;

        // 核心属性 3：等待队列。用来存放那些没抢到锁，只能排队挂起的线程。
        // （底层真实的 AQS 是双向链表，这里为了简化理解，使用 Java 原生的并发队列）
        private final Queue<Thread> waiters = new ConcurrentLinkedQueue<>();


        /**
         * 加锁方法
         */
        public void lock() {
            Thread current = Thread.currentThread(); // 获取当前来抢锁的线程

            // 步骤 1：第一次尝试抢锁
            // 使用 CAS 操作：期望当前 owner 是 null（没人拿锁），如果是，就将其设置为 current（我拿到了！）
            if (owner.compareAndSet(null, current)) {
                count = 1; // 抢锁成功，重入次数记为 1
                return;    // 直接返回，业务代码可以继续执行了
            }

            // 步骤 2：判断是否是“可重入”
            // 如果抢锁失败，看看是不是自己已经拿着这把锁了？
            if (owner.get() == current) {
                count++; // 如果是自己，直接把重入次数加 1 即可，无需再次阻塞
                return;  // 这就是“可重入”的底层原理！
            }

            // 步骤 3：抢锁失败，且不是重入，只能乖乖排队了
            waiters.add(current); // 将当前线程加入等待队列

            // 步骤 4：自旋 + 阻塞（真实 AQS 也是这种机制）
            // 只要拿不到锁，就一直在这个循环里挂起；被唤醒后就继续尝试抢
            while (!owner.compareAndSet(null, current)) {
                // 如果还没抢到，调用 LockSupport 把当前线程挂起（睡眠），让出 CPU
                LockSupport.park(); 
                
                // 【注意】走到这里，说明线程被其他人的 unlock() 唤醒了（unpark）。
                // 唤醒后，while 循环会再次通过 compareAndSet 尝试抢锁！
            }

            // 步骤 5：最终走出了 while 循环，说明抢锁成功！
            waiters.remove(current); // 把自己从排队队列里移除
            count = 1;               // 初始化重入次数
        }

        /**
         * 解锁方法
         */
        public void unlock() {
            Thread current = Thread.currentThread(); // 获取当前要求解锁的线程

            // 步骤 1：合法性校验。必须是拿了锁的线程，才能释放锁。
            if (owner.get() != current) {
                throw new IllegalMonitorStateException("你不是锁的持有者，无权释放锁！");
            }

            // 步骤 2：重入次数减 1
            count--; 

            // 步骤 3：判断是否彻底释放了锁
            if (count == 0) {
                // 当重入次数归 0 时，说明锁真的可以交给别人了。
                owner.set(null); // 释放独占状态，owner 置为 null

                // 步骤 4：唤醒等待队列里的下一个线程
                Thread next = waiters.poll(); // 从队列里拉出一个正在苦苦等待的线程
                if (next != null) {
                    LockSupport.unpark(next); // 唤醒它！(让它的 park() 方法不再阻塞，继续去 while 里抢锁)
                }
            }
        }
    }


    /**
     * 测试代码：模拟多个线程抢锁和可重入现象
     */
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== 手写最简 ReentrantLock 测试 ===\n");
        SimpleReentrantLock lock = new SimpleReentrantLock();

        // 测试 1：主线程演示“可重入性”
        System.out.println("[主线程] 准备第一次加锁...");
        lock.lock();
        System.out.println("[主线程] 第一次加锁成功！此时 count=" + lock.count);

        System.out.println("[主线程] 准备第二次加锁 (测试可重入)...");
        lock.lock();
        System.out.println("[主线程] 第二次加锁成功！(未被阻塞) 此时 count=" + lock.count);


        // 测试 2：开一个新的线程去抢锁，演示“阻塞和唤醒”
        Thread t1 = new Thread(() -> {
            System.out.println("\n  [线程 t1] 尝试获取锁...");
            lock.lock(); // 这里会被阻塞，因为主线程拿着锁还没放
            System.out.println("  [线程 t1] 终于获取到了锁！开始工作...");
            
            try {
                Thread.sleep(1000); // 模拟工作耗时
            } catch (InterruptedException e) {
                e.printStackTrace();
            }

            System.out.println("  [线程 t1] 工作结束，释放锁。");
            lock.unlock();
        });
        t1.start();


        // 主线程睡眠一会儿，让 t1 确保进入队列被 park 阻塞
        Thread.sleep(500);

        // 主线程开始释放锁
        System.out.println("\n[主线程] 准备第一次释放锁...");
        lock.unlock();
        System.out.println("[主线程] 第一次释放完毕，此时锁的 owner=" + lock.owner.get() + ", count=" + lock.count);
        System.out.println("[主线程] (此时 t1 依然处于阻塞状态，因为 count 还没归零)");

        Thread.sleep(500);

        System.out.println("\n[主线程] 准备彻底释放锁...");
        lock.unlock(); // 这次释放后 count 归零，会唤醒 t1
        System.out.println("[主线程] 彻底释放完毕，等待 t1 被唤醒...\n");

        // 主线程等待 t1 运行完毕
        t1.join();
        System.out.println("\n=== 演示结束 ===");
    }
}
