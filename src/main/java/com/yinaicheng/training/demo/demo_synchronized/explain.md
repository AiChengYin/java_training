synchronized 本质 = 对象头 + Monitor（监视器） + CAS + 阻塞队列 + JVM 指令（monitorenter / monitorexit）
它不是一把“Java 锁对象”，而是 JVM 对对象头的状态机控制。

每个 Java 对象都有「对象头（Object Header）」

关键部分：Mark Word

Mark Word 里存的不是字段数据，而是：

锁状态

线程 ID

偏向时间戳

HashCode

GC 信息

synchronized 的“锁”，就藏在这里。

真实 JVM Monitor 结构（简化）
Monitor {
owner        // 当前持锁线程
entryList    // 阻塞线程队列
recursions   // 重入次数
}