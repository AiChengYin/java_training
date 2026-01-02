package com.yinaicheng.training.demo.java_weakhashmap;

import java.util.Map;
import java.util.WeakHashMap;

class ImageCache {
    private static final Map<Object, byte[]> CACHE = new WeakHashMap<>();

    public static byte[] get(Object key) {
        return CACHE.get(key);
    }

    public static void put(Object key, byte[] data) {
        CACHE.put(key, data);
    }
}
