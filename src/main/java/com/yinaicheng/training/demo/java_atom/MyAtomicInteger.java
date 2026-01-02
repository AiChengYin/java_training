package com.yinaicheng.training.demo.java_atom;
public class MyAtomicInteger {

    // 1️⃣ 真正存值的地方
    private volatile int value;

    // 2️⃣ Unsafe 对象（JDK 内部类）
    private static final sun.misc.Unsafe UNSAFE;

    // 3️⃣ value 字段在对象内存中的偏移量
    private static final long VALUE_OFFSET;

    static {
        try {
            // 反射获取 Unsafe
            java.lang.reflect.Field f =
                    sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            UNSAFE = (sun.misc.Unsafe) f.get(null);

            // 获取 value 在对象中的内存地址偏移
            VALUE_OFFSET = UNSAFE.objectFieldOffset(
                    MyAtomicInteger.class.getDeclaredField("value"));
        } catch (Exception e) {
            throw new Error(e);
        }
    }

    public MyAtomicInteger(int initialValue) {
        this.value = initialValue;
    }

    // 4️⃣ 核心方法：CAS 自旋
    public int incrementAndGet() {
        int prev;
        int next;
        do {
            prev = value;       // 读取旧值
            next = prev + 1;    // 计算新值
            // CAS：如果 value == prev，则更新为 next
        } while (!UNSAFE.compareAndSwapInt(
                this, VALUE_OFFSET, prev, next));

        return next;
    }

    public int get() {
        return value;
    }

    public static void main(String[] args) {
        System.out.println(new MyAtomicInteger(5).incrementAndGet());
    }
}
