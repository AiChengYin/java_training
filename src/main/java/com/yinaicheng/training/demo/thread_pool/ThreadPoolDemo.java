package com.yinaicheng.training.demo.thread_pool;
import java.util.concurrent.*;
/*
四、四种内置拒绝策略（必须会）
new ThreadPoolExecutor.AbortPolicy();        // 默认：直接抛异常
new ThreadPoolExecutor.CallerRunsPolicy();  // 调用者线程执行
new ThreadPoolExecutor.DiscardPolicy();     // 直接丢弃
new ThreadPoolExecutor.DiscardOldestPolicy(); // 丢弃队列最老任务

📌 面试级理解
策略	适用场景
AbortPolicy	严格业务，不能丢
CallerRunsPolicy	削峰限流（最常推荐）
DiscardPolicy	日志 / 监控
DiscardOldestPolicy	实时性高
 */
public class ThreadPoolDemo {

    public static void main(String[] args) {

        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                2,                      // corePoolSize
                3,                      // maximumPoolSize
                10,                     // keepAliveTime
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(1), // 工作队列
                Executors.defaultThreadFactory(),
                new MyRejectPolicy()    // 自定义拒绝策略
        );

        for (int i = 1; i <= 5; i++) {
            int taskId = i;
            executor.execute(() -> {
                System.out.println(
                        "任务" + taskId +
                                " 被线程 " + Thread.currentThread().getName() +
                                " 执行"
                );
                try {
                    Thread.sleep(5000); // 模拟耗时任务
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        executor.shutdown();
    }
}
