package com.yinaicheng.training.spring.java_dynamic_proxy;
import java.lang.reflect.Proxy;
/*
Java 动态代理 = 在不改原代码的情况下，给方法“自动加一层逻辑”

典型用途：

方法前：打日志

方法后：统计耗时

异常时：回滚事务

权限校验 / 埋点 / 监控

👉 Spring AOP、事务、RPC、MyBatis 全靠它
 */
public class Main {
    public static void main(String[] args) {

        OrderService target = new OrderServiceImpl();

        /*
            Proxy.newProxyInstance(
                类加载器,
                实现的接口,
                你想拦截的方法逻辑
            )
         */
        OrderService proxy = (OrderService) Proxy.newProxyInstance(
                target.getClass().getClassLoader(),
                target.getClass().getInterfaces(),
                new LogInvocationHandler(target)
        );

        proxy.createOrder();
    }
}
