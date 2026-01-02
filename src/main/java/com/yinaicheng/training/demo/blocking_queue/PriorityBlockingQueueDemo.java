package com.yinaicheng.training.demo.blocking_queue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.PriorityBlockingQueue;

public class PriorityBlockingQueueDemo {

    public static void main(String[] args) {

        BlockingQueue<Task> queue = new PriorityBlockingQueue<>();

        // 生产者
        new Thread(() -> {
            try {
                queue.put(new Task("普通任务", 5));
                queue.put(new Task("紧急任务", 1));
                queue.put(new Task("重要任务", 3));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();

        // 消费者
        new Thread(() -> {
            try {
                while (true) {
                    Task task = queue.take();
                    System.out.println("执行：" + task);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();
    }
}
