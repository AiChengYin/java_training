package com.yinaicheng.training.spring.consistent_hash_mock;
import java.util.SortedMap;
import java.util.TreeMap;
/*
六、真实应用场景（面试 / 实战必讲）

你在日本 IT 面试里可以这样说 👇

1️⃣ Redis 集群（Redis Cluster）

key → hash slot → 节点

减少扩容迁移成本

2️⃣ 分布式缓存（Memcached）

避免缓存雪崩

节点下线只丢部分缓存

3️⃣ 分布式任务 / 会话粘性

同一用户请求落到同一节点

减少 Session 共享开销
 */
public class ConsistentHash {

    // 使用 TreeMap 模拟 Hash 环（有序）
    private SortedMap<Integer, String> hashRing = new TreeMap<>();

    // 添加节点
    public void addNode(String node) {
        int hash = hash(node);
        hashRing.put(hash, node);
        System.out.println("添加节点: " + node + " hash=" + hash);
    }

    // 删除节点
    public void removeNode(String node) {
        int hash = hash(node);
        hashRing.remove(hash);
        System.out.println("移除节点: " + node);
    }

    // 根据 key 获取对应节点
    public String getNode(String key) {
        int hash = hash(key);

        // 顺时针查找第一个 >= keyHash 的节点
        SortedMap<Integer, String> tailMap = hashRing.tailMap(hash);

        if (!tailMap.isEmpty()) {
            return tailMap.get(tailMap.firstKey());
        }

        // 如果没找到，回到环的起点
        return hashRing.get(hashRing.firstKey());
    }

    // 简单 hash（演示用）
    private int hash(String key) {
        return Math.abs(key.hashCode());
    }
}
