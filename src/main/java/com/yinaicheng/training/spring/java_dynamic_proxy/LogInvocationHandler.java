package com.yinaicheng.training.spring.java_dynamic_proxy;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;

public class LogInvocationHandler implements InvocationHandler {

    private final Object target;

    public LogInvocationHandler(Object target) {
        this.target = target;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        long start = System.currentTimeMillis();

        System.out.println("【日志】方法开始：" + method.getName());

        // ⭐ 真正调用原方法
        Object result = method.invoke(target, args);

        System.out.println("【日志】方法结束，耗时："
                + (System.currentTimeMillis() - start) + "ms");

        return result;
    }
}
