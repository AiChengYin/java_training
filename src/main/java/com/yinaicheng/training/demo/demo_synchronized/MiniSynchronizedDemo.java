package com.yinaicheng.training.demo.demo_synchronized;
public class MiniSynchronizedDemo {

    private static final MiniMonitor MONITOR = new MiniMonitor();

    public static void main(String[] args) {

        Runnable task = () -> {
            MONITOR.enter();
            try {
                System.out.println(Thread.currentThread().getName() + " 进入临界区");
                sleep(1000);
                reEnter(); // 验证可重入
            } finally {
                MONITOR.exit();
            }
        };

        new Thread(task, "T1").start();
        new Thread(task, "T2").start();
        new Thread(task, "T3").start();
    }

    private static void reEnter() {
        MONITOR.enter();
        try {
            System.out.println(Thread.currentThread().getName() + " 重入成功");
        } finally {
            MONITOR.exit();
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {}
    }
}
