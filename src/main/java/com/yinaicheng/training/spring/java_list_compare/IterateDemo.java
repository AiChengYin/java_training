package com.yinaicheng.training.spring.java_list_compare;
import java.util.*;
/*
🔍 关键点（高级）

ArrayList 内存连续

CPU cache 命中率高

LinkedList 节点离散

📌 即使是遍历，ArrayList 通常也更快
 */
public class IterateDemo {

    public static void main(String[] args) {
        List<Integer> arrayList = new ArrayList<>();
        List<Integer> linkedList = new LinkedList<>();

        for (int i = 0; i < 100_000; i++) {
            arrayList.add(i);
            linkedList.add(i);
        }

        long start = System.nanoTime();
        for (Integer i : arrayList) {
            // nothing
        }
        System.out.println("ArrayList foreach: " + (System.nanoTime() - start));

        start = System.nanoTime();
        for (Integer i : linkedList) {
            // nothing
        }
        System.out.println("LinkedList foreach: " + (System.nanoTime() - start));
    }
}
