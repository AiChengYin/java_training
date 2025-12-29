package com.yinaicheng.training.spring.java_static_proxy;
/*
优点

思想清晰

不依赖反射

易于理解

缺点（为什么后来用动态代理 / AOP）

接口一多，代理类爆炸

每个方法都要手写一遍

不灵活

👉 所以：

静态代理 = 原理

动态代理 / Spring AOP = 工业化方案
 */
public class Main {
    public static void main(String[] args) {
        // 真实对象
        UserService userService = new UserServiceImpl();

        // 代理对象（包了一层）
        /*
        代理类 = 实现同一接口
       + 持有真实对象
       + 在方法中包一层增强逻辑

         */
        UserService proxy = new UserServiceProxy(userService);

        // 调用代理
        proxy.register("Alice");
    }
}
