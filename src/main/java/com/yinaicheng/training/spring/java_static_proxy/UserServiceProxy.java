package com.yinaicheng.training.spring.java_static_proxy;
public class UserServiceProxy implements UserService {

    // 持有真实对象
    private UserService target;

    public UserServiceProxy(UserService target) {
        this.target = target;
    }

    @Override
    public void register(String username) {
        // 1. 方法调用前（增强）
        System.out.println("[日志] 开始注册用户：" + username);
        long start = System.currentTimeMillis();

        // 2. 调用真实对象的方法
        target.register(username);

        // 3. 方法调用后（增强）
        long end = System.currentTimeMillis();
        System.out.println("[日志] 注册完成，耗时：" + (end - start) + " ms");
    }
}
