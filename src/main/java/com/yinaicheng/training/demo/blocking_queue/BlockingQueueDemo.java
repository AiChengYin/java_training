package com.yinaicheng.training.demo.blocking_queue;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
/*
BlockingQueue = 线程安全 + 队列 + “没数据就等 / 满了就等”

取不到元素 → 线程阻塞

放不进去元素 → 线程阻塞

内部已经帮你做好了 锁 + 条件等待（wait/notify / Condition）

👉 常用于 生产者-消费者模型、线程池、消息队列
 */
public class BlockingQueueDemo {

    // 容量为 3 的阻塞队列
    private static final BlockingQueue<String> queue =
            new ArrayBlockingQueue<>(1);

    public static void main(String[] args) {

        // 生产者线程
        new Thread(() -> {
            try {
                for (int i = 1; i <= 5; i++) {
                    System.out.println("生产数据：" + i);
                    queue.put("数据" + i); // 满了会阻塞
                    System.out.println("当前队列：" + queue);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Producer").start();

        // 消费者线程
        new Thread(() -> {
            try {
                while (true) {
                    Thread.sleep(1000);
                    String data = queue.take(); // 空了会阻塞
                    System.out.println("消费数据：" + data);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Consumer").start();
    }
}
