package com.yinaicheng.kafka;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 演示：纯 Java 内存级模拟 Kafka 核心架构
 * 
 * 💡 面试八股文核心考点：
 * 1. Topic (主题) vs Partition (分区)：Topic 是逻辑分类，Partition 是真实的物理队列（追加写日志）。
 * 2. 顺序性：Kafka 只能保证【同一个 Partition 内】的消息是有序的，不保证全局有序。
 * 3. 负载均衡：Producer 通过 Key 的 Hash 取模，将消息散列到不同的 Partition。
 * 4. Consumer Group (消费组)：为了实现横向扩展，同一个消费组内的消费者瓜分 Topic 的所有 Partition。
 * 5. Offset (偏移量)：记录消费进度的指针，由 Consumer 提交给集群保存。
 */
public class KafkaArchitectureDemo {

    /**
     * 1. 消息实体 (Message)
     */
    static class Message {
        long offset;  // 偏移量（消息在 Partition 中的唯一且递增的序号）
        String key;   // 路由键（决定消息去哪个 Partition）
        String value; // 真实的消息内容
    }

    /**
     * 2. 分区 (Partition)
     * 面试重点：Partition 是 Kafka 吞吐量极高的根本原因！
     * 它本质上就是一个【只能追加写入】的顺序日志数组。
     */
    static class Partition {
        int partitionId; // 分区编号
        
        // 模拟磁盘上的日志文件 (追加写)
        List<Message> log = new ArrayList<>(); 
        
        // 模拟下一个即将分配的 Offset (严格递增)
        AtomicInteger nextOffset = new AtomicInteger(0);

        // 模拟生产者写入消息 (追加操作，极快)
        public synchronized void append(String key, String value) {
            Message msg = new Message();
            msg.offset = nextOffset.getAndIncrement(); // 分配 Offset
            msg.key = key;
            msg.value = value;
            log.add(msg); // 物理追加到日志末尾
            System.out.printf("  -> [Partition-%d] 追加成功: 消息=[%s], 分配到的 Offset=[%d]%n", partitionId, value, msg.offset);
        }

        // 模拟消费者拉取消息
        public synchronized List<Message> read(int fromOffset, int batchSize) {
            if (fromOffset >= log.size()) return Collections.emptyList(); // 还没新消息
            int end = Math.min(fromOffset + batchSize, log.size()); // 批量读取
            return new ArrayList<>(log.subList(fromOffset, end));
        }
    }

    /**
     * 3. 主题 (Topic)
     * 面试重点：逻辑概念。一个 Topic 在物理上由 N 个 Partition 组成。
     */
    static class Topic {
        String topicName; // 主题名，比如 "order_events"
        List<Partition> partitions; // 组成它的物理分区集合

        public Topic(String topicName, int partitionCount) {
            this.topicName = topicName;
            this.partitions = new ArrayList<>();
            // 创建 Topic 时，必须指定有几个 Partition
            for (int i = 0; i < partitionCount; i++) {
                Partition p = new Partition();
                p.partitionId = i;
                partitions.add(p);
            }
        }
    }

    /**
     * 4. 生产者 (Producer)
     */
    static class Producer {
        // 模拟发送消息
        public void send(Topic topic, String key, String value) {
            // 【核心架构原理】：路由策略！
            // 根据 Key 的 Hash 值取模，决定这条消息发送到哪个具体的 Partition。
            // 这样能保证：相同 Key 的消息一定进入同一个 Partition，从而保证它们的局部顺序性！
            int partitionIndex = Math.abs(key.hashCode()) % topic.partitions.size();
            Partition targetPartition = topic.partitions.get(partitionIndex);
            
            System.out.printf("[Producer] 发送消息: key=[%s], 被路由到了 Partition-%d%n", key, partitionIndex);
            targetPartition.append(key, value); // 写入对应的分区
        }
    }

    /**
     * 5. 消费组 (Consumer Group)
     * 面试重点：Kafka 的精髓设计之一。
     * 它是专门用来保存消费者“目前读到哪个 Offset”的地方。
     */
    static class ConsumerGroup {
        String groupId;
        // 记录格式：[Partition对象] -> [下一次该从哪个 Offset 开始读]
        Map<Partition, Integer> offsetMap = new ConcurrentHashMap<>();

        public ConsumerGroup(String groupId) {
            this.groupId = groupId;
        }

        // 获取当前组在这个 Partition 上的读取进度
        public int getCurrentOffset(Partition p) {
            return offsetMap.getOrDefault(p, 0); // 默认从 0 开始
        }

        // 模拟提交 Offset (告诉 Kafka：我这批处理完了，请帮我把进度指针往前挪)
        public void commitOffset(Partition p, int nextOffsetToRead) {
            offsetMap.put(p, nextOffsetToRead);
        }
    }

    /**
     * 6. 消费者 (Consumer)
     */
    static class Consumer {
        String consumerId;
        ConsumerGroup group; // 消费者必须属于某个消费组
        List<Partition> assignedPartitions = new ArrayList<>(); // 被分配给该消费者负责的 Partition 列表

        public Consumer(String consumerId, ConsumerGroup group) {
            this.consumerId = consumerId;
            this.group = group;
        }

        // 模拟 Rebalance(重平衡)：给消费者分配 Partition
        public void assign(Partition p) {
            assignedPartitions.add(p);
        }

        // 模拟消费者主动拉取 (Poll) 消息并处理
        public void pollAndProcess() {
            for (Partition p : assignedPartitions) {
                // 1. 去消费组里查：我之前读到哪儿了？
                int currentOffset = group.getCurrentOffset(p);
                
                // 2. 拿着 Offset 去对应的 Partition 读取数据
                List<Message> msgs = p.read(currentOffset, 10);
                
                for (Message msg : msgs) {
                    System.out.printf("[%s] 从 Partition-%d 成功消费: [%s] (处理完毕)%n", 
                        consumerId, p.partitionId, msg.value);
                }
                
                if (!msgs.isEmpty()) {
                    // 3. 处理完毕，主动提交最新的 Offset (防重复消费的关键)
                    group.commitOffset(p, currentOffset + msgs.size());
                    System.out.printf("  -> [%s] 提交 Offset 进度：Partition-%d 更新为 %d%n", 
                        consumerId, p.partitionId, currentOffset + msgs.size());
                }
            }
        }
    }

    public static void main(String[] args) {
        System.out.println("=== 纯 Java 模拟 Kafka 核心架构 ===\n");

        // 1. 创建名为 "order_topic" 的主题，拥有 2 个 Partition
        Topic orderTopic = new Topic("order_topic", 2);
        System.out.println("[系统] 成功创建主题 'order_topic'，包含 2 个 Partition。");

        // 2. 生产者发送订单消息
        Producer producer = new Producer();
        System.out.println("\n--- 生产者开始发送消息 ---");
        // 注意看日志：因为 key 相同（都是 user_123），所以这两条消息一定会被分配到同一个 Partition！
        producer.send(orderTopic, "user_123", "创建订单"); 
        producer.send(orderTopic, "user_123", "支付订单"); 
        // 换了一个 key，极大概率会被分配到另一个 Partition 去，实现负载均衡
        producer.send(orderTopic, "user_999", "创建退款"); 

        // 3. 创建消费者和消费组
        System.out.println("\n--- 消费者开始拉取并消费 ---");
        ConsumerGroup groupA = new ConsumerGroup("Group_A");
        
        // 模拟有两个消费者属于 Group_A
        Consumer consumer01 = new Consumer("Consumer-01", groupA);
        Consumer consumer02 = new Consumer("Consumer-02", groupA);
        
        // 【核心考点】：Partition 分配策略！
        // 消费组内的消费者会“瓜分”Partition，保证一个 Partition 只能被组内的一个消费者消费。
        consumer01.assign(orderTopic.partitions.get(0)); // 消费者 1 认领 Partition-0
        consumer02.assign(orderTopic.partitions.get(1)); // 消费者 2 认领 Partition-1

        // 消费者 1 去拉取属于自己的分区
        consumer01.pollAndProcess(); 
        System.out.println("---");
        // 消费者 2 去拉取属于自己的分区
        consumer02.pollAndProcess();
        
        System.out.println("\n=== 演示结束 ===");
    }
}
