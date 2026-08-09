package com.yinaicheng.redis;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 演示：Redis 缓存击穿 (Cache Breakdown) 的灾难现场及解决方案
 * 
 * 💡 面试八股文核心考点：
 * 1. 什么是缓存击穿？
 *    答：一个被【高并发访问】且缓存重建业务比较复杂的【热点 Key】突然过期了（缓存里没了）。
 *        于是，无数的并发请求会在瞬间“击穿”缓存，全部打在数据库上，导致数据库压力剧增甚至瘫痪。
 * 2. 怎么解决缓存击穿？
 *    答：最经典的方案是使用【互斥锁】（单机环境用 synchronized，分布式环境用 Redisson 分布式锁）。
 *        只让第一个发现缓存没数据的线程去查数据库并重建缓存，其他线程挂起等待。等第一个线程建好后，其他线程直接读缓存。
 */
public class CacheBreakdownDemo {

    // 1. 模拟 Redis 缓存（使用内存 Map 代替）
    private static final Map<String, String> cache = new ConcurrentHashMap<>();
    
    // 2. 模拟数据库的压力监控表（记录真实访问数据库的次数）
    private static final AtomicInteger dbQueryCount = new AtomicInteger(0);
    
    // 3. 互斥锁对象（演示用单机锁）
    private static final Object mutexLock = new Object();

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== 场景一：【裸奔无保护】引发的缓存击穿 ===");
        simulateHighConcurrency(false); // 不使用锁保护
        System.out.println("🚨 灾难：仅一个热点 Key 失效，数据库就被暴击了 " + dbQueryCount.get() + " 次！这就是缓存击穿。\n");

        // 重置环境，准备下一场测试
        cache.clear();
        dbQueryCount.set(0);

        System.out.println("=== 场景二：【互斥锁双重检查】完美挡住击穿 ===");
        simulateHighConcurrency(true); // 使用锁保护
        System.out.println("✅ 完美：100个并发并发抢夺，数据库仅被查询了 " + dbQueryCount.get() + " 次！其他线程都走了缓存。");
    }

    /**
     * 模拟高并发访问同一个刚好过期的热点 Key
     */
    private static void simulateHighConcurrency(boolean useLock) throws InterruptedException {
        int threadNum = 100; // 模拟瞬间涌入 100 个并发请求
        CountDownLatch latch = new CountDownLatch(threadNum); // 用于等待所有线程结束的工具

        for (int i = 0; i < threadNum; i++) {
            new Thread(() -> {
                String hotKey = "hot_item_iPhone15"; // 这是那个瞬间过期的热点 Key
                
                if (useLock) {
                    getDataWithMutexLock(hotKey); // 走带锁的方案
                } else {
                    getDataWithoutProtection(hotKey); // 走无保护的方案
                }
                
                latch.countDown();
            }).start();
        }
        latch.await(); // 主线程在这里死等，直到 100 个请求全部处理完
    }

    /**
     * 【反面教材】：没有任何保护，瞬间引发缓存击穿
     */
    private static String getDataWithoutProtection(String key) {
        // 第一步：查缓存
        String data = cache.get(key);
        if (data == null) {
            // 【极其危险】：因为没有锁拦截，在极短的时间内，100 个线程查到的 data 都是 null。
            // 它们会毫不犹豫地全部冲进下一行代码，疯狂查询数据库！
            
            // 第二步：查数据库，并重建缓存
            data = queryFromDatabase(key); 
            cache.put(key, data);
        }
        return data; // 如果能执行到这里返回，说明缓存已经有了（但此时数据库早已千疮百孔）
    }

    /**
     * 【正面教材】：使用互斥锁（双重检查锁 DCL 思想）防止击穿
     */
    private static String getDataWithMutexLock(String key) {
        // 第 1 次检查：查缓存
        String data = cache.get(key);
        if (data == null) {
            // 缓存没命中。此刻，100 个并发线程同时杀到这里，准备抢锁！
            
            synchronized (mutexLock) { // 【核心屏障】：这 100 个线程，只有 1 个能拿到锁，剩下的 99 个统统在此排队阻塞！
                
                // 第 2 次检查 (Double Check)：拿到锁的幸运儿，必须再查一次缓存！
                // 为什么？假设 1 号线程建好缓存释放锁后，2 号线程拿到了锁。
                // 如果 2 号线程不再次检查缓存，它又会傻傻地去查一次数据库！
                data = cache.get(key); 
                
                if (data == null) {
                    // 确认缓存里真的还是空的，这才放心地去查数据库
                    data = queryFromDatabase(key); 
                    
                    // 将热乎的数据塞进缓存。这样后面排队的 99 个线程陆续拿到锁时，上面的 get 就能拿到数据了，不会再查数据库。
                    cache.put(key, data);
                }
            }
        }
        return data;
    }

    /**
     * 模拟耗时的底层数据库查询操作
     */
    private static String queryFromDatabase(String key) {
        // 每调用一次，给数据库的压力计数器加一
        dbQueryCount.incrementAndGet(); 
        try {
            // 真实业务中，查库、反序列化、构建复杂对象可能要花费好几十毫秒甚至更长
            Thread.sleep(50); 
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        return "数据库里的真实数据：" + key;
    }
}
