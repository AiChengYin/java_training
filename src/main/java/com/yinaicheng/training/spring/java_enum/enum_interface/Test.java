package com.yinaicheng.training.spring.java_enum.enum_interface;

/**
 * Java 枚举本质是继承自 Enum 的受限单例类，
 * 不能继承其他类，但可以实现接口；
 */
public class Test {
    public static void main(String[] args) {
        System.out.println(Calculator.ADD.apply(2, 3)); // 5
        System.out.println(Calculator.MUL.apply(2, 3)); // 6
    }
}
