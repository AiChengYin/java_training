package com.yinaicheng.training.spring.java_enum.enum_single;

/**
 * 枚举实例在类加载期创建，天然线程安全；
 * JVM 从语言层面保证了枚举在序列化和反射场景下的唯一性。
 */
public class Test {

    public static void main(String[] args) {
        EnumSingleton s1 = EnumSingleton.INSTANCE;
        EnumSingleton s2 = EnumSingleton.INSTANCE;
        System.out.println(s1 == s2); // true
    }
}



