package com.yinaicheng.concurrent.aqs; // 声明包名，规划代码结构

import java.util.concurrent.ConcurrentLinkedQueue; // 引入线程安全队列，用于模拟 AQS 的等待队列
import java.util.concurrent.atomic.AtomicInteger; // 引入原子整型类，用于实现 AQS 的状态变量
import java.util.concurrent.locks.LockSupport; // 引入 LockSupport 工具类，用于阻塞和唤醒线程

/**
 * 极简版 AQS (AbstractQueuedSynchronizer) 手写实现及使用 Demo
 * 帮助理解面试八股文：AQS 的核心结构（State、CAS、等待队列、LockSupport）
 */
public class SimpleAQSDemo { // 定义演示主类

    /**
     * 极简版 AQS 核心抽象类
     * 面试考点：AQS 是一个抽象模板类，定义了同步器的骨架，具体的抢锁/释放锁逻辑由子类实现。
     */
    public static abstract class SimpleAQS { // 定义极简版 AQS 内部抽象类
        
        // 面试考点 1：AQS 核心要素一 —— 同步状态 (State)。volatile 保证多线程可见性。
        private AtomicInteger state = new AtomicInteger(0); // 初始化状态变量 state 为 0，表示当前没有线程占用资源

        // 面试考点 2：AQS 核心要素二 —— 等待队列。实际 AQS 使用双向链表(CLH)，这里使用现成的并发队列简化演示 FIFO 特性。
        private ConcurrentLinkedQueue<Thread> waitQueue = new ConcurrentLinkedQueue<>(); // 实例化并发安全队列作为等待队列，存放因抢不到锁而阻塞的线程

        // 供子类调用的模板方法：获取当前状态值
        protected int getState() { // 定义获取状态的方法
            return state.get(); // 返回当前 state 的原子值
        } // 结束 getState 方法

        // 面试考点 3：AQS 如何保证状态修改的安全？答：CAS (Compare And Swap) 机制。
        protected boolean compareAndSetState(int expect, int update) { // 定义 CAS 更新状态的方法
            return state.compareAndSet(expect, update); // 底层调用 Unsafe 类的 CAS 操作，只有当前值等于期望值 expect 时，才更新为 update
        } // 结束 compareAndSetState 方法

        // 模板方法模式：交由具体的子类去实现“尝试获取锁”的业务逻辑
        protected boolean tryAcquire() { // 定义尝试获取锁的方法，默认抛出异常强制子类覆盖
            throw new UnsupportedOperationException(); // 如果子类不重写就调用，直接抛出不支持的操作异常
        } // 结束 tryAcquire 方法

        // 模板方法模式：交由具体的子类去实现“尝试释放锁”的业务逻辑
        protected boolean tryRelease() { // 定义尝试释放锁的方法，默认抛出异常强制子类覆盖
            throw new UnsupportedOperationException(); // 如果子类不重写就调用，直接抛出不支持的操作异常
        } // 结束 tryRelease 方法

        /**
         * AQS 的核心骨架方法：获取资源（对应加锁操作）
         * 面试必考：描述 AQS 的 acquire 流程
         */
        public void acquire() { // 定义获取资源的方法
            // 第一步：调用子类的 tryAcquire() 尝试直接抢锁。这体现了非公平锁的特性，一上来就先抢一把。
            if (tryAcquire()) { // 如果尝试获取资源成功（返回 true）
                return; // 直接返回，代表抢到锁了，继续执行业务代码
            } // 结束 if 判断
            
            // 第二步：抢锁失败，将当前线程加入等待队列
            Thread currentThread = Thread.currentThread(); // 获取当前正在执行的线程对象
            waitQueue.offer(currentThread); // 将当前线程放入等待队列的尾部排队

            // 第三步：进入自旋状态（死循环），在等待队列中不断寻找机会
            for (;;) { // 开启一个死循环，代表线程挂起前/唤醒后的自旋过程
                
                // 第四步：检查自己是否在队首，只有队首的线程才有资格去尝试抢锁（公平性体现）
                Thread head = waitQueue.peek(); // 获取等待队列头部的线程，但不从队列中移除
                
                // 如果当前线程排在队首，并且再次尝试抢锁成功
                if (head == currentThread && tryAcquire()) { // 双重判断：是否是老大 且 是否抢锁成功
                    waitQueue.poll(); // 既然抢到锁了，就把自己从等待队列的头部移除
                    return; // 跳出死循环，成功获取资源，去执行业务逻辑
                } // 结束 if 判断
                
                // 第五步：如果抢锁失败，或者自己不是队首，就需要阻塞当前线程避免 CPU 空转
                // 面试考点 4：AQS 怎么阻塞线程？答：调用底层工具 LockSupport.park()
                LockSupport.park(this); // 阻塞当前线程，直到被别的线程调用 unpark 唤醒
            } // 结束 for 自旋循环
        } // 结束 acquire 方法

        /**
         * AQS 的核心骨架方法：释放资源（对应解锁操作）
         */
        public void release() { // 定义释放资源的方法
            // 第一步：调用子类实现的 tryRelease() 尝试释放锁
            if (tryRelease()) { // 如果子类释放锁成功（比如把 state 成功从 1 改回 0）
                // 第二步：唤醒等待队列中的下一个排队的线程
                Thread nextThread = waitQueue.peek(); // 获取等待队列头部的第一个等待线程
                if (nextThread != null) { // 如果等待队列不为空，说明有线程正在排队
                    // 面试考点 4 呼应：释放锁后如何唤醒下一个线程？答：LockSupport.unpark()
                    LockSupport.unpark(nextThread); // 唤醒队首的线程，让其在之前的 park() 处醒来，继续自旋抢锁
                } // 结束 if 判断
            } // 结束 if 判断
        } // 结束 release 方法
    } // 结束 SimpleAQS 内部类

    /**
     * 实战演练：基于极简 AQS 实现的自定义不可重入互斥锁 (Mutex)
     */
    public static class SimpleMutex extends SimpleAQS { // 定义简单互斥锁，继承自我们手写的 AQS
        
        // 重写 tryAcquire 方法，定义互斥锁的获取规则
        @Override // 重写父类方法注解
        protected boolean tryAcquire() { // 实现尝试获取锁逻辑
            // 互斥锁规则：只能有一个线程拿到锁。我们将状态从 0 改为 1 代表加锁成功。
            // 使用 CAS 确保并发下只有一个线程能成功把 0 变成 1
            return compareAndSetState(0, 1); // 如果当前 state 是 0，则改为 1 并返回 true，否则返回 false
        } // 结束 tryAcquire 方法

        // 重写 tryRelease 方法，定义互斥锁的释放规则
        @Override // 重写父类方法注解
        protected boolean tryRelease() { // 实现尝试释放锁逻辑
            // 释放锁很简单，直接把状态从 1 改回 0 即可。
            // 这里为了简化演示，没有判断当前释放锁的线程是否是当初加锁的线程。
            compareAndSetState(1, 0); // 使用 CAS 将 state 恢复为 0，代表锁已被释放
            return true; // 互斥锁释放一定成功，返回 true 告知父类 AQS 去唤醒排队线程
        } // 结束 tryRelease 方法

        // 包装一层对外的 lock 方法，方便使用者调用
        public void lock() { // 定义加锁 API
            acquire(); // 直接调用父类 AQS 提供的 acquire 骨架方法
        } // 结束 lock 方法

        // 包装一层对外的 unlock 方法，方便使用者调用
        public void unlock() { // 定义解锁 API
            release(); // 直接调用父类 AQS 提供的 release 骨架方法
        } // 结束 unlock 方法
    } // 结束 SimpleMutex 内部类

    // 运行测试方法，验证我们的极简 AQS 是否生效
    public static void main(String[] args) throws InterruptedException { // 定义主入口方法
        SimpleMutex lock = new SimpleMutex(); // 实例化我们自定义的互斥锁
        int[] counter = {0}; // 定义一个数组作为共享变量，模拟多个线程争抢修改的情况

        // 创建第一个线程（线程 A）
        Thread threadA = new Thread(() -> { // 实例化线程 A
            lock.lock(); // 线程 A 尝试加锁
            try { // 使用 try-finally 确保锁能被释放
                System.out.println("线程 A 获取到了锁"); // 打印提示信息
                for (int i = 0; i < 10000; i++) { // 循环 10000 次
                    counter[0]++; // 对共享变量进行自增操作
                } // 结束循环
            } finally { // finally 块中的代码一定会被执行
                System.out.println("线程 A 释放了锁"); // 打印提示信息
                lock.unlock(); // 线程 A 释放锁
            } // 结束 try-finally
        }); // 结束线程 A 定义

        // 创建第二个线程（线程 B）
        Thread threadB = new Thread(() -> { // 实例化线程 B
            lock.lock(); // 线程 B 尝试加锁
            try { // 使用 try-finally 确保锁能被释放
                System.out.println("线程 B 获取到了锁"); // 打印提示信息
                for (int i = 0; i < 10000; i++) { // 循环 10000 次
                    counter[0]++; // 对共享变量进行自增操作
                } // 结束循环
            } finally { // finally 块中的代码一定会被执行
                System.out.println("线程 B 释放了锁"); // 打印提示信息
                lock.unlock(); // 线程 B 释放锁
            } // 结束 try-finally
        }); // 结束线程 B 定义

        threadA.start(); // 启动线程 A
        threadB.start(); // 启动线程 B

        threadA.join(); // 主线程等待线程 A 执行完毕
        threadB.join(); // 主线程等待线程 B 执行完毕

        // 如果我们手写的 AQS 生效了，两个线程互斥执行，最终结果必然是 20000
        System.out.println("最终的 counter 值为: " + counter[0]); // 打印最终计算结果
    } // 结束 main 方法
} // 结束 SimpleAQSDemo 类
