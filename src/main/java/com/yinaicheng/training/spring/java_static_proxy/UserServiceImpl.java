package com.yinaicheng.training.spring.java_static_proxy;
public class UserServiceImpl implements UserService {

    @Override
    public void register(String username) {
        System.out.println("用户【" + username + "】正在注册...");
        // 模拟业务逻辑
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        System.out.println("用户【" + username + "】注册成功！");
    }
}
