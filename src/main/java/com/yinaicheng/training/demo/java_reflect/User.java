package com.yinaicheng.training.demo.java_reflect;
public class User {

    private String name = "Tom";

    private static int count = 1;

    @Override
    public String toString() {
        return "User{name='" + name + "'}"+"User{count='" + count + "'}";
    }
}
