package com.yinaicheng.training.demo.demo_synchronized;
import java.util.LinkedList;
import java.util.Queue;

public class MiniMonitor {

    // 当前持有锁的线程
    private Thread owner;

    // 可重入次数
    private int holdCount = 0;

    // 等待队列（模拟 entryList）
    private final Queue<Thread> entryList = new LinkedList<>();

    /**
     * 模拟 monitorenter
     */
    public synchronized void enter() {
        Thread current = Thread.currentThread();

        // 1️⃣ 可重入锁
        if (current == owner) {
            holdCount++;
            return;
        }

        // 2️⃣ 锁空闲，直接获取
        while (owner != null) {
            try {
                entryList.add(current);
                this.wait(); // 阻塞
            } catch (InterruptedException ignored) {}
        }

        // 3️⃣ 成功获取锁
        entryList.remove(current);
        owner = current;
        holdCount = 1;
    }

    /**
     * 模拟 monitorexit
     */
    public synchronized void exit() {
        if (Thread.currentThread() != owner) {
            throw new IllegalMonitorStateException("非法释放锁");
        }

        holdCount--;

        if (holdCount == 0) {
            owner = null;
            this.notifyAll(); // 唤醒阻塞线程
        }
    }
}
