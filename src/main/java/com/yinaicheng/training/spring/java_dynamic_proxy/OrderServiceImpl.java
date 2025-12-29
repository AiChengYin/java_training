package com.yinaicheng.training.spring.java_dynamic_proxy;

public class OrderServiceImpl implements OrderService {
    @Override
    public void createOrder() {
        System.out.println("创建订单");
    }
}
