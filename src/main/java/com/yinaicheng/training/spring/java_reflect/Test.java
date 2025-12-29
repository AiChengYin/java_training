package com.yinaicheng.training.spring.java_reflect;
/**
反射修改私有字段，本质是绕过 Java 语言层的访问控制，
直接通过 JVM 元数据（Field）操作内存中的字段值。
 */
public class Test {

    public static void main(String[] args) throws Exception {

        User user = new User();

        // 修改 private 实例字段
        ReflectUtil.setFieldValue(
                user,
                User.class,
                "name",
                "Jerry"
        );

        System.out.println(user); // User{name='Jerry'}

        // 修改 private static 字段，static 字段 属于类，不属于某一个实例，所以target是null
        ReflectUtil.setFieldValue(
                null,          // static 字段，target 可以是 null
                User.class,
                "count",
                99
        );

        System.out.println(user); // User{name='Jerry'}
    }
}
