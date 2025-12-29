package com.yinaicheng.training.spring.consistent_hash_mock;

/**
 一致性哈希的核心思想：

 ❝ 不对“节点数”取模，而是把 节点和数据都映射到一个环上 ❞

 整个 hash 空间：0 ~ 2^32-1

 形成一个 环（Hash Ring）

 数据顺时针找到第一个节点 存放

 👉 节点变化时，只影响环上一小段数据
 */
public class Test {

    public static void main(String[] args) {
        ConsistentHash ch = new ConsistentHash();
        /*
        效果：

数据分布更均匀

负载更平衡

节点上下线影响更小
         */
        for (int i = 0; i < 100; i++) {
            // 添加节点
            ch.addNode("dfgadgffg" + i);
            ch.addNode("wvfvfgfgf" + i);
            ch.addNode("htgdsadf" + i);
        }


        String[] keys = {"dfgadgffg", "wvfvfgfgf", "htgdsadf", "dfdggjdsasf"};

        System.out.println("\n=== 初始映射 ===");
        for (String key : keys) {
            System.out.println(key + " -> " + ch.getNode(key));
        }

        // 新增节点
        for (int i = 0; i < 100; i++) {
            // 添加节点
            ch.addNode("dfdggjdsasf" + i);
        }

        System.out.println("\n=== 新增节点后 ===");
        for (String key : keys) {
            System.out.println(key + " -> " + ch.getNode(key));
        }
    }
}
