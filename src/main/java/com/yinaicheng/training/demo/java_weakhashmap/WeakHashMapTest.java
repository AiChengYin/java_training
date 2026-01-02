package com.yinaicheng.training.demo.java_weakhashmap;

import java.util.Map;
import java.util.WeakHashMap;
/*
WeakHashMap 是一种：当 key 没有“强引用”时，会被 GC 自动回收的 Map

也就是说：

key 是弱引用（WeakReference）

value 不是弱引用

当 key 在 Map 外部没人再用 → GC 后自动从 Map 消失

👉 非常适合做 缓存、监听器、元数据映射 等“不想影响 GC 的关系表”。
 */
public class WeakHashMapTest {
    /*
    WeakHashMap 内部结构（简化）
Entry extends WeakReference<K>


也就是说：

WeakHashMap
   ↓
 Entry（弱引用 key）
   ↓
 ReferenceQueue（GC 回收后通知 Map）


当 GC 发生时：

key 被回收

Entry 被放入 ReferenceQueue

WeakHashMap 在下一次操作时清理该 Entry
     */
    public static void main(String[] args) throws InterruptedException {
        Map<Object, String> map = new WeakHashMap<>();

        Object key = new Object();
        map.put(key, "hello");

        System.out.println("GC 前 map.size = " + map.size());

        // 取消强引用
        key = null;

        // 主动触发 GC
        System.gc();
        Thread.sleep(1000);

        System.out.println("GC 后 map.size = " + map.size());
    }
}
