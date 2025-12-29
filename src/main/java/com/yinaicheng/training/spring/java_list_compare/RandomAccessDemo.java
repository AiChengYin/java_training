package com.yinaicheng.training.spring.java_list_compare;
import java.util.*;
/*
🔍 原理解释

ArrayList.get(i) → 直接数组下标

LinkedList.get(i) → 从头 / 尾遍历到第 i 个节点

📌 LinkedList 在随机访问上是“灾难级别”
 */
public class RandomAccessDemo {

    public static void main(String[] args) {
        List<Integer> arrayList = new ArrayList<>();
        List<Integer> linkedList = new LinkedList<>();

        for (int i = 0; i < 100_000; i++) {
            arrayList.add(i);
            linkedList.add(i);
        }

        // 随机访问测试
        long start = System.nanoTime();
        for (int i = 0; i < 100_000; i++) {
            arrayList.get(i);
        }
        System.out.println("ArrayList get 耗时: " + (System.nanoTime() - start));

        start = System.nanoTime();
        for (int i = 0; i < 100_000; i++) {
            linkedList.get(i);
        }
        System.out.println("LinkedList get 耗时: " + (System.nanoTime() - start));
    }
}

