package com.yinaicheng.training.spring.java_list_compare;
import java.util.*;
/*
🔍 原理解释

ArrayList：每次头插都要整体右移

LinkedList：只改前后指针

📌 这是 LinkedList 为数不多真正占优的场景
 */
public class HeadInsertDemo {

    public static void main(String[] args) {
        List<Integer> arrayList = new ArrayList<>();
        List<Integer> linkedList = new LinkedList<>();

        int count = 50_000;

        long start = System.nanoTime();
        for (int i = 0; i < count; i++) {
            arrayList.add(0, i); // 每次都要整体搬移
        }
        System.out.println("ArrayList 头插耗时: " + (System.nanoTime() - start));

        start = System.nanoTime();
        for (int i = 0; i < count; i++) {
            linkedList.add(0, i); // 改指针
        }
        System.out.println("LinkedList 头插耗时: " + (System.nanoTime() - start));
    }
}
