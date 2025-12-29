package com.yinaicheng.training.spring.java_enum.enum_single;
public enum EnumSingleton {
    INSTANCE;

    public void doSomething() {
        System.out.println("working...");
    }
}
