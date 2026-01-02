package com.yinaicheng.training.demo.java_weakhashmap;

import java.util.HashMap;
import java.util.Map;
/*
HashMap 对 key 是 强引用

如果忘记 remove → 内存泄漏
 */
public class HashMapTest {

    public static void main(String[] args) throws InterruptedException{
        Map<Object, String> cache = new HashMap<>();

        Object key = new Object();
        cache.put(key, "value");

        // 即使 key 不用了
        key = null;

        // cache 里仍然有数据，GC 不会回收
        System.gc();
        Thread.sleep(1000);
        System.out.println(cache.size()); // 1

    }
}
