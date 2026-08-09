package com.yinaicheng.concurrent.parallelstream; // 声明包名，按并发主题组织代码

import java.util.ArrayList; // 引入 ArrayList，用于演示非线程安全的坑
import java.util.List; // 引入 List 接口
import java.util.concurrent.CopyOnWriteArrayList; // 引入线程安全的 List，用于演示正确的并发收集
import java.util.stream.Collectors; // 引入 Collectors，推荐的并发流收集方式
import java.util.stream.IntStream; // 引入 IntStream 方便生成测试数据
/**

Created ParallelStreamDemo.java

这段演示代码已经为您生成完毕，依然是遵循极简和逐行注释的原则。由于您之前习惯直接在开发工具中运行代码，这次我就不再触发后台运行任务了。

### 1. 演示代码位置
请点击此处查看代码，您可以直接在 IDEA 中运行其 `main` 方法：
[ParallelStreamDemo.java](file:///b:/%E6%80%BB%E6%96%87%E4%BB%B6%E5%A4%B9/code/github/java_training/src/main/java/com/yinaicheng/concurrent/parallelstream/ParallelStreamDemo.java)

### 2. 八股文核心总结：`ParallelStream` 的原理和注意事项？

结合我为您生成的 Demo，在面试中遇到这个问题，您可以按这三个核心点来回答：

**一、 底层原理 (ForkJoinPool)**
`ParallelStream` 的底层使用的是 Java 7 引入的 **Fork/Join 框架**。默认情况下，所有的 `parallelStream()` 都会共享 JVM 全局唯一的 `ForkJoinPool.commonPool()`。这个线程池的默认线程数是 `CPU 核心数 - 1`。

**二、 注意事项一：非常容易踩坑的“线程安全”问题**
很多开发者为了图省事，直接把 `stream()` 改成 `parallelStream()`，但是在里面使用 `ArrayList.add()` 或者修改普通的外部变量。这是致命的！因为底层是多线程并发执行的，操作 `ArrayList` 这种非线程安全的集合会导致数据丢失、甚至引发数组越界异常（如演示代码中所示，1000 条数据加进去可能只剩几百条）。
* **正确做法**：使用 `Stream` 提供的 `.collect(Collectors.toList())` 进行规约收集，或者使用线程安全的集合（如 `CopyOnWriteArrayList`）。

**三、 注意事项二：切勿在里面执行“阻塞/耗时”操作（如 I/O、HTTP 请求）**
既然所有的 `parallelStream` 共享同一个 `commonPool`，如果某个流里面的任务执行了查数据库、调第三方 API 等耗时的网络/磁盘 I/O，就会把池子里的线程全部占满。这会导致 JVM 里其他完全不相干的、本来瞬间就能完成的并发流任务被迫排队等待，引发全局的性能问题（即所谓的“线程池饥饿”）。
* **正确做法**：`ParallelStream` 只适用于**纯 CPU 密集型计算**。如果有 I/O 阻塞任务，应该自己 `new` 一个独立的 `ThreadPoolExecutor` 或者 `CompletableFuture` 去处理，进行线程池隔离。


 */
// 这是一个演示 Java 8 ParallelStream (并行流) 原理与注意事项的主类
public class ParallelStreamDemo {

    // 程序的入口主函数
    public static void main(String[] args) {
        
        // 打印边界提示，准备演示第一个考点：ParallelStream 的底层线程池原理
        System.out.println("---------- 1. 原理：底层的 ForkJoinPool ----------");
        // 调用专门演示原理的方法
        demonstrateForkJoinPool();

        // 打印边界提示，准备演示第二个考点：线程安全问题（最容易踩的坑）
        System.out.println("\n---------- 2. 注意事项：共享状态的线程安全问题 ----------");
        // 调用专门演示线程安全的方法
        demonstrateThreadSafetyIssue();

        // 打印边界提示，准备演示第三个考点：阻塞操作导致的线程池饥饿
        System.out.println("\n---------- 3. 注意事项：避免在里面执行耗时阻塞操作 ----------");
        // 调用专门演示阻塞问题的说明方法
        explainBlockingIssue();
    }

    // 【考点1：底层原理演示】
    private static void demonstrateForkJoinPool() {
        // 创建一个包含 1 到 5 的数字流，并转为并行流 (parallel)
        IntStream.rangeClosed(1, 5).parallel().forEach(num -> {
            // 在流的操作中，打印当前执行任务的线程名字
            // 【八股文核心】：你会看到除了 main 线程外，其他都是 ForkJoinPool.commonPool-worker-x 线程
            System.out.println("处理数字 " + num + " 的线程是: " + Thread.currentThread().getName());
        });
        
        // 【原理总结】：ParallelStream 默认使用的是 JVM 全局共享的 ForkJoinPool.commonPool()。
        // 这个线程池的默认核心线程数是 Runtime.getRuntime().availableProcessors() - 1。
    }

    // 【考点2：线程安全问题演示】
    private static void demonstrateThreadSafetyIssue() {
        // 创建一个包含 1 到 1000 的集合
        List<Integer> numbers = IntStream.rangeClosed(1, 1000).boxed().collect(Collectors.toList());

        // 错误示范：在并行流中修改共享的非线程安全集合（如 ArrayList）
        List<Integer> unsafeList = new ArrayList<>();
        // 使用并行流遍历 numbers
        numbers.parallelStream().forEach(num -> {
            // 【坑！】多线程同时对 ArrayList 执行 add 操作，会导致数据丢失或数组越界异常 (IndexOutOfBoundsException)
            unsafeList.add(num); 
        });
        // 打印 unsafeList 的最终大小，通常会小于 1000，证明了数据丢失
        System.out.println("错误示范 (ArrayList) 的最终大小: " + unsafeList.size() + " (预期是 1000)");

        // 正确示范 A：使用线程安全的集合（如 CopyOnWriteArrayList，但不推荐用于高频写，因为每次写都会复制数组）
        List<Integer> threadSafeList = new CopyOnWriteArrayList<>();
        // 使用并行流遍历
        numbers.parallelStream().forEach(num -> {
            // CopyOnWriteArrayList 是线程安全的，不会丢失数据
            threadSafeList.add(num);
        });
        // 打印 threadSafeList 的大小，一定等于 1000
        System.out.println("正确示范 A (CopyOnWriteArrayList) 的大小: " + threadSafeList.size());

        // 正确示范 B（最佳实践）：不修改外部变量，而是利用 Stream 的 collect 方法
        // collect 底层做了规约(Reduction)处理，会自动帮我们安全地将并发结果合并成一个新的 List
        List<Integer> collectedList = numbers.parallelStream()
                // 直接收集到 List 中，这是最优雅、最推荐的线程安全做法
                .collect(Collectors.toList());
        // 打印 collectedList 的大小，一定等于 1000
        System.out.println("正确示范 B (Stream.collect) 的大小: " + collectedList.size());
    }

    // 【考点3：阻塞导致线程饥饿】
    private static void explainBlockingIssue() {
        // 打印理论解释，因为如果真的写 Thread.sleep 会让演示卡住
        System.out.println("由于所有 ParallelStream 默认共享同一个 commonPool：");
        System.out.println("如果在流的操作中执行了耗时的 I/O (如查数据库、HTTP 请求) 或 Thread.sleep，");
        System.out.println("会迅速耗尽 commonPool 中的有限线程。");
        System.out.println("这会导致 JVM 中其他本该瞬间完成的 ParallelStream 被迫排队等待，引发【全局性能问题】。");
        System.out.println("【结论】：ParallelStream 仅适用于纯 CPU 密集型的计算任务！");
    }
}
