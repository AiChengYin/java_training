package com.yinaicheng.spring.lifecycle; // 声明包名，将代码组织在 spring.lifecycle 目录下

import org.springframework.beans.BeansException; // 引入 Spring 异常基类
import org.springframework.beans.factory.BeanFactory; // 引入 BeanFactory 接口
import org.springframework.beans.factory.BeanFactoryAware; // 引入获取 BeanFactory 的 Aware 接口
import org.springframework.beans.factory.BeanNameAware; // 引入获取 Bean 名字的 Aware 接口
import org.springframework.beans.factory.DisposableBean; // 引入提供销毁回调的接口
import org.springframework.beans.factory.InitializingBean; // 引入提供初始化回调的接口
import org.springframework.beans.factory.config.BeanPostProcessor; // 引入可以拦截 Bean 初始化的后置处理器接口
import org.springframework.context.ApplicationContext; // 引入应用上下文接口（高级容器）
import org.springframework.context.ApplicationContextAware; // 引入获取 ApplicationContext 的 Aware 接口
import org.springframework.context.annotation.AnnotationConfigApplicationContext; // 引入基于注解配置的上下文实现类
import org.springframework.context.annotation.Bean; // 引入 @Bean 注解，用于在配置类中声明 Bean
import org.springframework.context.annotation.Configuration; // 引入 @Configuration 注解，表示这是一个配置类

import javax.annotation.PostConstruct; // 引入 JSR-250 标准的初始化注解
import javax.annotation.PreDestroy; // 引入 JSR-250 标准的销毁注解

// 这是一个演示 Spring Bean 完整生命周期的主类
public class SpringBeanLifecycleDemo {

    // 第一步：我们定义一个内部类作为被 Spring 管理的 Bean，并实现一系列生命周期接口
    public static class MyBean implements BeanNameAware, BeanFactoryAware, ApplicationContextAware, InitializingBean, DisposableBean {

        // 定义一个普通属性，用于演示 Spring 的依赖注入（属性赋值）阶段
        private String name;

        // 【生命周期第一阶段：实例化】
        // 容器在创建 Bean 时，首先会调用它的构造方法来实例化对象
        public MyBean() {
            // 打印日志，证明实例化发生
            System.out.println("1. [实例化 Instantiation]: 调用 MyBean 的无参构造方法");
        }

        // 【生命周期第二阶段：属性赋值（依赖注入）】
        // 实例化后，Spring 会通过 Setter 方法或者反射字段来注入属性
        public void setName(String name) {
            // 将传入的值赋给成员变量
            this.name = name;
            // 打印日志，证明属性注入发生
            System.out.println("2. [属性赋值 Populate Properties]: 调用 setter 方法注入属性 name = " + name);
        }

        // 【生命周期第三阶段：初始化 - 调用 Aware 接口】
        // 1. 调用 BeanNameAware 接口方法，让 Bean 知道自己在 Spring 容器里的名字
        @Override
        public void setBeanName(String name) {
            // 打印日志，证明获取到了 Bean 名字
            System.out.println("3. [Aware 注入]: 调用 BeanNameAware.setBeanName()，Bean 的名字是: " + name);
        }

        // 2. 调用 BeanFactoryAware 接口方法，让 Bean 拿到创建它的工厂对象
        @Override
        public void setBeanFactory(BeanFactory beanFactory) throws BeansException {
            // 打印日志，证明获取到了 BeanFactory
            System.out.println("4. [Aware 注入]: 调用 BeanFactoryAware.setBeanFactory()");
        }

        // 3. 调用 ApplicationContextAware 接口方法，让 Bean 拿到应用上下文
        @Override
        public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
            // 打印日志，证明获取到了 ApplicationContext
            System.out.println("5. [Aware 注入]: 调用 ApplicationContextAware.setApplicationContext()");
        }

        // 【生命周期第四阶段：初始化 - 执行初始化方法】
        // 1. 执行 @PostConstruct 注解标注的方法（JDK 标准注解）
        @PostConstruct
        public void postConstruct() {
            // 这是初始化最常被使用的注解，打印日志证明其执行
            System.out.println("6. [初始化 Initialization]: 调用 @PostConstruct 标注的方法");
        }

        // 2. 执行 InitializingBean 接口自带的 afterPropertiesSet 方法
        @Override
        public void afterPropertiesSet() throws Exception {
            // 打印日志，表示属性赋值之后开始初始化
            System.out.println("7. [初始化 Initialization]: 调用 InitializingBean.afterPropertiesSet() 方法");
        }

        // 3. 执行在 @Bean 注解或 XML 中自定义的 init-method 方法
        public void customInit() {
            // 打印日志，证明自定义初始化方法被调用
            System.out.println("8. [初始化 Initialization]: 调用自定义的 initMethod 方法");
        }

        // 【生命周期第五阶段：使用 Bean】
        // 此时 Bean 已经准备就绪，可以执行其真正的业务逻辑了
        public void doSomething() {
            // 打印日志，表示业务方法正在执行，并展示之前注入的属性
            System.out.println(">>> 业务逻辑: 我们的 MyBean 正在工作，name = " + this.name);
        }

        // 【生命周期第六阶段：销毁】
        // 1. 容器关闭时，首先执行 @PreDestroy 注解标注的销毁方法
        @PreDestroy
        public void preDestroy() {
            // 打印日志，证明销毁前置方法被调用
            System.out.println("9. [销毁 Destruction]: 调用 @PreDestroy 标注的方法");
        }

        // 2. 接着执行 DisposableBean 接口的 destroy 方法
        @Override
        public void destroy() throws Exception {
            // 打印日志，证明标准销毁方法被调用
            System.out.println("10. [销毁 Destruction]: 调用 DisposableBean.destroy() 方法");
        }

        // 3. 最后执行在 @Bean 注解或 XML 中自定义的 destroy-method 方法
        public void customDestroy() {
            // 打印日志，证明自定义销毁方法被调用
            System.out.println("11. [销毁 Destruction]: 调用自定义的 destroyMethod 方法");
        }
    }

    // 第二步：定义一个 BeanPostProcessor（后置处理器）
    // 【八股文核心考点】：Spring AOP 和各种动态代理拦截，就是利用了这个接口
    public static class MyBeanPostProcessor implements BeanPostProcessor {

        // 这个方法会在 Bean 的初始化方法（如 @PostConstruct）执行【之前】被 Spring 容器调用
        @Override
        public Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
            // 为了防止打印太多 Spring 内置 Bean 的信息，我们只拦截 MyBean
            if (bean instanceof MyBean) {
                // 打印日志，证明后置处理器的 before 逻辑执行了
                System.out.println("=== BeanPostProcessor 拦截: postProcessBeforeInitialization (在所有初始化方法前执行) ===");
            }
            // 必须返回处理后的 bean（此处原样返回），否则后面的流程就拿不到这个 Bean 了
            return bean;
        }

        // 这个方法会在 Bean 的初始化方法（如 customInit）执行【之后】被 Spring 容器调用
        @Override
        public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
            // 同样只拦截 MyBean
            if (bean instanceof MyBean) {
                // 打印日志，证明后置处理器的 after 逻辑执行了
                System.out.println("=== BeanPostProcessor 拦截: postProcessAfterInitialization (在所有初始化方法后执行) ===");
            }
            // 返回 bean，这里就是 AOP 生成代理对象并返回出去的最佳时机
            return bean;
        }
    }

    // 第三步：定义 Spring 的配置类，相当于以前的 applicationContext.xml
    @Configuration
    public static class AppConfig {

        // 使用 @Bean 注解将 MyBean 注册到容器中
        // 通过 initMethod 属性指定自定义初始化方法，通过 destroyMethod 指定自定义销毁方法
        @Bean(initMethod = "customInit", destroyMethod = "customDestroy")
        public MyBean myBean() {
            // 虽然这里是我们手动 new 的，但这只是【实例化】的一部分，后续生命周期仍由 Spring 接管
            MyBean bean = new MyBean();
            // 手动调用 setter，模拟 Spring XML 中的 <property> 依赖注入
            bean.setName("Baguwen-Demo");
            // 返回实例交由 Spring 管理
            return bean;
        }

        // 将自定义的后置处理器也注册到容器中，Spring 会自动识别它并作用于其他所有的 Bean
        @Bean
        public MyBeanPostProcessor myBeanPostProcessor() {
            // 实例化后置处理器并返回
            return new MyBeanPostProcessor();
        }
    }

    // 第四步：程序的入口主函数
    public static void main(String[] args) {
        // 打印边界提示，说明即将启动容器
        System.out.println("---------------- 容器准备启动 ----------------");

        // 基于注解的配置类创建 Spring 应用上下文（即启动 Spring 容器）
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(AppConfig.class);
        
        // 打印边界提示，说明容器启动并且 Bean 已经全部初始化完毕
        System.out.println("---------------- 容器启动完毕 ----------------\n");

        // 从容器中获取类型为 MyBean 的实例
        MyBean myBean = context.getBean(MyBean.class);
        
        // 调用 Bean 的业务方法，验证 Bean 可以正常使用
        myBean.doSomething();

        // 打印边界提示，说明准备关闭容器
        System.out.println("\n---------------- 容器准备关闭 ----------------");
        
        // 显式关闭容器，这会触发所有单例 Bean 的销毁生命周期回调
        context.close();
        
        // 打印边界提示，说明程序结束
        System.out.println("---------------- 容器关闭完毕 ----------------");
    }
}
