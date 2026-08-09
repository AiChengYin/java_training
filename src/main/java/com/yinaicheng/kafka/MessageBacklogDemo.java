package com.yinaicheng.kafka;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * 
 * 
 * Created MessageBacklogDemo.java
 * Ran command: `javac -encoding UTF-8
 * src\main\java\com\yinaicheng\kafka\MessageBacklogDemo.java ; java -cp
 * src\main\java com.yinaicheng.kafka.MessageBacklogDemo`
 * 
 * 基于 `Backend Demo Generator`
 * 技能，我为您手写并运行了一个极其直观的演示代码：[MessageBacklogDemo.java](file:///b:/%E6%80%BB%E6%96%87%E4%BB%B6%E5%A4%B9/code/github/java_training/src/main/java/com/yinaicheng/kafka/MessageBacklogDemo.java)。
 * 
 * 这份代码模拟了 MQ（如 Kafka、RocketMQ）中最让人头疼的“消息积压”灾难现场，并用代码演示了业界最常用的几种实战处理方案。
 * 
 * ### 🚀 运行结果解析（对照代码）
 * 
 * 我在后台为您执行了这份代码。程序模拟了生产者一瞬间打进来了 100 条消息，来看看不同方案处理这 100 条消息的耗时对比：
 * 
 * 1. **场景一（单线程慢消费灾难版）**：
 * **现象**：处理 100 条消息竟然耗时 **1584 毫秒**！
 * **原因**：消费者收到单条消息后，去执行了一次耗时的慢 SQL（模拟耗时 10ms）。一条一条排队慢慢干，这就是导致线上 MQ 积压的最常见罪魁祸首。
 * 2. **场景二（方案一：内部多线程扩容）**：
 * **现象**：耗时骤降至 **190 毫秒**！
 * **原理**：我们在单个消费者进程内，开启了一个容量为 10 的线程池。主线程只管拉取，拉到消息就甩给线程池去并发处理。效率直接起飞。
 * 3. **场景三（方案二：批量消费）**：
 * **现象**：耗时达到了极致的 **61 毫秒**！
 * **原理**：性价比之王！我们将单条处理（比如 `for` 循环里一次次地 `Insert` 数据库）改成了把消息攒在一个 `List` 里，凑满 50
 * 条后，一次性 `Batch Insert` 到数据库！这省去了 49 次的网络通信开销和数据库事务开销。
 * 
 * ### 💡 核心八股文考点提炼
 * 
 * 如果在面试中，面试官问：**线上系统突然拉响警报，发现 Kafka 消息严重积压，你怎么紧急处理？**
 * 
 * 您可以结合咱们的 Demo，分步骤这样回答，直接拉满亮点：
 * 
 * 1. **先止损，查原因**：积压的本质永远是【消费跟不上生产】。第一时间去看是不是消费者的代码出了 Bug（比如死循环）、或者是依赖的下游数据库/RPC
 * 挂了导致超时卡死。
 * 2. **紧急修复与横向扩容**：
 * **理想情况（能加机器）**：如果 Kafka 的 Topic 原本就有多个 Partition
 * 还没分配完，直接启动几台新的消费者机器连上去，横向分担压力。
 * **极限情况（Partition 不够分了）**：Kafka 规定一个 Partition 只能给组内的一个消费者消费。如果机器数已经等于
 * Partition 数了，加机器也没用。这时候，要么紧急修改代码，在**消费者内部使用线程池并发处理**（就是咱们的**方案一**）；要么干脆新建一个带有
 * 10倍/20倍 Partition 的新 Topic，把老消费者当做“无情的搬运机器”，什么业务都不做，只负责把挤压的消息无脑转发到新 Topic
 * 中，再用 10 倍的机器去消费新 Topic！
 * 3. **优化日常吞吐量（治本）**：修改消费者代码逻辑，将单条处理改为**批量聚合处理**（就是咱们的**方案二**），极大降低底层 DB 的 I/O
 * 压力。
 * 4.
 * **服务降级（壮士断腕）**：如果是像用户行为打点、无关紧要的日志这种非核心业务，在系统濒临崩溃时，我会直接做降级处理——让消费者直接丢弃/清空这些消息，保全核心交易主干。
 * 
 * 建议您在 IDE 里点开
 * [MessageBacklogDemo.java](file:///b:/%E6%80%BB%E6%96%87%E4%BB%B6%E5%A4%B9/code/github/java_training/src/main/java/com/yinaicheng/kafka/MessageBacklogDemo.java)
 * 看看这三个场景的代码实现，这种落到代码上的理解是无可替代的！
 * 
 * 演示：MQ (如 Kafka/RocketMQ) 消息积压灾难现场，及常见的紧急处理方案
 *
 * 💡 面试八股文核心考点：
 * 1. 为什么会发生消息积压？
 * 答：本质上是【消费端速度】远小于【生产端速度】。比如大促期间流量激增，或者消费者代码里有慢 SQL、调用了超时的第三方接口等。
 * 
 * 2. 消息积压了怎么紧急处理？（请结合本 Demo 的代码实现回答）
 * 答：
 * - 【方案一：内部多线程】在消费者内部开启线程池并发处理。
 * - 【方案二：批量消费】将单条处理（如 for 循环单条 insert）改为批量聚合处理（如 batchInsert），极大降低 DB 与网络 I/O
 * 开销。
 * - 【方案三：紧急扩容】（本 Demo 无法直接演示环境）如果是 Kafka，马上新建一个具有 10 倍 Partition 数量的新
 * Topic。将原来卡住的老消费者代码改为“仅做消息搬运工”，迅速把积压消息转入新 Topic，然后启动 10 倍数量的新消费者去处理新 Topic。
 * - 【方案四：服务降级】如果是日志、埋点等非核心数据，在系统生死存亡之际，直接清空/丢弃积压消息，保全核心主干。
 */
public class MessageBacklogDemo {

    // 模拟 MQ 中的一个核心队列（比如 Kafka 的一个 Partition）
    private static final BlockingQueue<String> messageQueue = new LinkedBlockingQueue<>();
    // 模拟一瞬间打进来的 100 条消息
    private static final int TOTAL_MESSAGES = 100;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== 场景一：【发生消息积压】灾难现场 ===");
        runTest(new SlowSingleThreadConsumer());

        System.out.println("\n=== 场景二：【解决方案 1】开启内部多线程扩容 ===");
        runTest(new MultiThreadConsumer());

        System.out.println("\n=== 场景三：【解决方案 2】批量消费 (极大提升吞吐量) ===");
        runTest(new BatchConsumer());
    }

    /**
     * 测试启动器模块
     */
    private static void runTest(ConsumerStrategy strategy) throws InterruptedException {
        messageQueue.clear();

        // 1. 模拟上游生产者瞬间打入 100 条消息，这在内存中极快，只需要几毫秒
        for (int i = 1; i <= TOTAL_MESSAGES; i++) {
            messageQueue.add("Message-" + i);
        }
        System.out.println("[生产者] 瞬时发送完 " + TOTAL_MESSAGES + " 条消息，目前队列积压数：" + messageQueue.size());

        // 2. 开始记录消费者耗时
        long startTime = System.currentTimeMillis();

        // 3. 执行具体的消费策略
        strategy.consume(messageQueue, TOTAL_MESSAGES);

        long endTime = System.currentTimeMillis();
        System.out.println("✅ [" + strategy.getName() + "] 处理积压完毕！总耗时：" + (endTime - startTime) + " 毫秒。");
    }

    // 消费策略规范接口
    interface ConsumerStrategy {
        String getName();

        void consume(BlockingQueue<String> queue, int total) throws InterruptedException;
    }

    /**
     * 【反面教材】：单线程慢消费
     * 灾难原因：如果每次消费都要执行一次 10ms 的慢 SQL，100条消息就要卡 1000ms！
     */
    static class SlowSingleThreadConsumer implements ConsumerStrategy {
        public String getName() {
            return "单线程慢消费 (灾难版)";
        }

        public void consume(BlockingQueue<String> queue, int total) throws InterruptedException {
            for (int i = 0; i < total; i++) {
                String msg = queue.poll();

                // 【性能瓶颈】：模拟处理单条消息的业务耗时 (如单次 DB 插入耗时 10ms)
                // 这会导致后排队的消息一直在 MQ 里积压，越积越多。
                Thread.sleep(10);
            }
        }
    }

    /**
     * 【正面教材 1】：开启内部线程池，多线程并发消费
     * 解决思路：如果 Kafka 的 Partition 数量受限不能横向加机器，就在单个消费者进程内开启线程池！
     * 注意避坑：如果在消费者内开了线程池，Kafka 的 Offset 提交就会变得非常棘手，极易发生消息丢失，建议配合手工 ACK 使用。
     */
    static class MultiThreadConsumer implements ConsumerStrategy {
        public String getName() {
            return "内部多线程并发扩容";
        }

        public void consume(BlockingQueue<String> queue, int total) throws InterruptedException {
            // 建立一个 10 个核心线程的线程池来并发处理积压消息
            ExecutorService executor = Executors.newFixedThreadPool(10);
            CountDownLatch latch = new CountDownLatch(total);

            for (int i = 0; i < total; i++) {
                String msg = queue.poll();
                // 主线程只负责把拉取到的消息扔给线程池去异步处理，主线程本身不阻塞
                executor.submit(() -> {
                    try {
                        Thread.sleep(10); // 业务处理依然耗时 10ms，但现在是 10 个人在同时干活了！
                    } catch (InterruptedException e) {
                    } finally {
                        latch.countDown();
                    }
                });
            }
            latch.await(); // 阻塞等待这一批次的 100 条都被线程池处理完
            executor.shutdown();
        }
    }

    /**
     * 【正面教材 2】：批量消费（性价比最高，最常用）
     * 解决思路：与其一条条查/插数据库，不如攒满 50 条，一次性 Batch Insert。
     */
    static class BatchConsumer implements ConsumerStrategy {
        public String getName() {
            return "批量聚合消费";
        }

        public void consume(BlockingQueue<String> queue, int total) throws InterruptedException {
            List<String> batchList = new ArrayList<>();
            for (int i = 0; i < total; i++) {
                batchList.add(queue.poll());

                // 攒满 50 条（批次阈值），或者到了本次拉取的最后一条，就执行一次真正的底层业务处理
                if (batchList.size() == 50 || i == total - 1) {

                    // 【核心优势】：模拟批量插入数据库的耗时。
                    // 刚才单条插要 10ms，现在批量插 50 条，可能只需要 20ms。
                    // 因为省去了 49 次的网络建立连接、数据库事务开销和 IO 开销！极大地提升了吞吐量！
                    Thread.sleep(20);

                    batchList.clear(); // 清空批次，准备接纳下一批
                }
            }
        }
    }
}
