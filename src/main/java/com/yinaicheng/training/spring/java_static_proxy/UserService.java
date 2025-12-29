package com.yinaicheng.training.spring.java_static_proxy;
/*
📌 为什么一定要有接口？

静态代理必须面向接口

代理类和真实类都实现同一个接口
 */
public interface UserService {
    void register(String username);
}
