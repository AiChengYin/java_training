package com.yinaicheng.training.demo.thread_pool;
import java.util.concurrent.*;

public class MyRejectPolicy implements RejectedExecutionHandler {

    @Override
    public void rejectedExecution(Runnable r, ThreadPoolExecutor executor) {
        System.out.println(
                "【拒绝任务】" +
                        " 当前线程数=" + executor.getPoolSize() +
                        " 队列大小=" + executor.getQueue().size()
        );
    }
}
