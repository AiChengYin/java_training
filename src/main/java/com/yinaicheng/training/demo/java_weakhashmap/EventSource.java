package com.yinaicheng.training.demo.java_weakhashmap;

import java.util.Map;
import java.util.WeakHashMap;

class EventSource {
    private final Map<Object, Runnable> listeners = new WeakHashMap<>();

    public void register(Object owner, Runnable listener) {
        listeners.put(owner, listener);
    }

    public void fireEvent() {
        listeners.values().forEach(Runnable::run);
    }
}
