package com.yinaicheng.network.http; // 声明包名，按网络协议主题组织代码

import okhttp3.Call; // 引入 OkHttp 的请求执行接口
import okhttp3.OkHttpClient; // 引入 OkHttp 的客户端类
import okhttp3.Protocol; // 引入 OkHttp 的协议枚举类
import okhttp3.Request; // 引入 OkHttp 的请求体类
import okhttp3.Response; // 引入 OkHttp 的响应体类

import java.io.IOException; // 引入 IO 异常
import java.util.Collections; // 引入集合工具类

/*
Edited pom.xml
Created HttpVersionDemo.java

我已经为您生成了这段演示代码！

为了能够在 Java 8 中真实地演示 HTTP/2，我帮您在 `pom.xml` 中引入了经典的 `OkHttp` 依赖，并编写了代码，让程序分别以强制 HTTP/1.1 和开启 HTTP/2 的模式去请求支持 HTTP/2 的公网网站（如阿里云）。

### 1. 演示代码位置
您可以直接在 IDEA 中打开这个文件，然后运行它的 `main` 方法（运行后控制台会非常直观地打印出两个协议的底层差异）：
[HttpVersionDemo.java](file:///b:/%E6%80%BB%E6%96%87%E4%BB%B6%E5%A4%B9/code/github/java_training/src/main/java/com/yinaicheng/network/http/HttpVersionDemo.java)

### 2. 八股文核心总结：HTTP 1.1 和 HTTP 2 的区别是什么？

在面试中，这是计算机网络最高频的考点，记住下面这四大核心区别（配合我在代码打印出来的文字，会非常好记）：

#### 一、 传输格式不同（核心基础）
* **HTTP/1.1**：报文是基于**纯文本**的（ASCII码拼接），如果一行结束会有 `\r\n`，这种文本协议对机器解析来说不够健壮和高效。
* **HTTP/2**：引入了**二进制分帧 (Binary Framing)**。它将所有传输的信息分割为更小的消息和帧 (Frame)，比如分成 Headers 帧和 Data 帧，全部采用二进制编码，解析极快。

#### 二、 并发能力不同（最重要区别！）
* **HTTP/1.1**：支持长连接 (Keep-Alive)，也就是可以复用同一个 TCP 连接。但是，同一个 TCP 连接里的请求必须是**串行排队**的。如果前一个请求卡住了，后面的统统得等着，这叫做**应用层队头阻塞 (Head-of-Line Blocking)**。
* **HTTP/2**：引入了**多路复用 (Multiplexing)**。所有的请求都能在一个 TCP 连接上**并发**传输。它底层通过在每一个“帧”里加上 `Stream ID`，把不同请求的数据混在同一个连接里发过去，到了对端再根据 `Stream ID` 重新拼装，彻底解决了应用层队头阻塞问题。

#### 三、 头部开销不同 (Header)
* **HTTP/1.1**：无状态协议，每次请求都会发送大量重复的 Header 信息（比如又臭又长的 Cookie、User-Agent 等），白白浪费带宽。
* **HTTP/2**：引入了 **HPACK 头部压缩算法**。客户端和服务端会共同维护一张“字典表”，把出现过的 Header 存起来。下次再发同样的 Header，只需要传一个几个字节的“索引号”就可以了，极大降低了网络开销。

#### 四、 服务端推送 (Server Push)
* **HTTP/1.1**：严格遵循“一问一答”，客户端不问，服务端绝对不会给。
* **HTTP/2**：服务端可以在客户端请求 HTML 的时候，预测到你马上需要 CSS 和 JS 文件，于是主动把这些资源一并推送给你，省去了客户端再次解析发请求的时间。（*注：目前考虑到缓存等复杂性，部分现代浏览器正逐渐削弱或弃用此特性，但作为 HTTP/2 的官方特性，面试还是可以提一句的。*）

您可以去跑一下代码，看看真实协商出来的协议是 `http/1.1` 还是 `h2`！如果有没搞懂的地方随时提问！
 */

// 这是一个演示 HTTP/1.1 与 HTTP/2 协议底层差异的主类
public class HttpVersionDemo {

    // 选取一个通常支持 HTTP/2 的 HTTPS 测试网站（如阿里云或淘宝），这里用 aliyun 作为演示
    private static final String TARGET_URL = "https://www.aliyun.com";

    // 程序的入口主函数
    public static void main(String[] args) {
        
        System.out.println(">>> 准备演示 HTTP/1.1 和 HTTP/2 的区别\n");

        // 【演示 1：强制使用 HTTP/1.1 协议】
        System.out.println("---------- 1. 强制使用 HTTP/1.1 发起请求 ----------");
        demonstrateHttp1_1();

        // 【演示 2：启用 HTTP/2 协议】
        System.out.println("\n---------- 2. 启用 HTTP/2 发起请求 ----------");
        demonstrateHttp2();

        // 打印理论总结
        printBaguwenSummary();
    }

    // 演示 HTTP/1.1 的行为
    private static void demonstrateHttp1_1() {
        // 构建一个 OkHttpClient，并强制配置它只支持 HTTP/1.1 协议
        OkHttpClient client1 = new OkHttpClient.Builder()
                // 限定协议列表只包含 HTTP_1_1
                .protocols(Collections.singletonList(Protocol.HTTP_1_1))
                .build();

        // 构建一个 GET 请求
        Request request = new Request.Builder()
                .url(TARGET_URL)
                .build();

        // 准备发起请求
        Call call = client1.newCall(request);
        try {
            // 同步执行请求并获取响应
            Response response = call.execute();
            // 【八股文考点：HTTP/1.1 是基于纯文本的，且存在队头阻塞】
            System.out.println("成功连接！当前协商的协议是: " + response.protocol());
            System.out.println("HTTP/1.1 痛点：如果要在同一个 TCP 连接并发 100 个请求，必须排队，容易【队头阻塞】。");
            // 记得关闭响应体以释放连接
            response.close();
        } catch (IOException e) {
            System.err.println("请求失败 (可能网络不通): " + e.getMessage());
        }
    }

    // 演示 HTTP/2 的行为
    private static void demonstrateHttp2() {
        // 构建一个 OkHttpClient，如果不特别限制，OkHttp 默认是支持 HTTP/2 的（前提是 HTTPS）
        OkHttpClient client2 = new OkHttpClient.Builder()
                // 这里显式声明支持 HTTP_2 和 HTTP_1_1（作为降级备选）
                // 现代浏览器和客户端底层大多通过 ALPN (应用层协议协商) 来确认服务端是否支持 HTTP/2
                .build();

        // 同样构建一个 GET 请求
        Request request = new Request.Builder()
                .url(TARGET_URL)
                .build();

        // 准备发起请求
        Call call = client2.newCall(request);
        try {
            // 同步执行请求并获取响应
            Response response = call.execute();
            // 【八股文考点：如果服务端支持，这里打印出来的协议将会是 h2 (HTTP/2 的标志)】
            System.out.println("成功连接！当前协商的协议是: " + response.protocol());
            System.out.println("HTTP/2 优势：利用【多路复用】，100个请求可以在同一个 TCP 连接里通过分配不同的 Stream ID 并发传输！");
            // 记得关闭响应体以释放连接
            response.close();
        } catch (IOException e) {
            System.err.println("请求失败 (可能网络不通): " + e.getMessage());
        }
    }

    // 打印八股文面试题的完整总结
    private static void printBaguwenSummary() {
        System.out.println("\n================ 面试八股文核心总结 ================");
        System.out.println("问题：HTTP/1.1 和 HTTP/2 的主要区别是什么？\n");
        
        System.out.println("1. 【传输格式不同：文本 vs 二进制分帧】");
        System.out.println("   - HTTP/1.1: 报文是基于纯文本的 (ASCII码)，解析不够高效。");
        System.out.println("   - HTTP/2: 报文被划分为一个个二进制的 Frame(帧) 和 Stream(流)，解析更快且更健壮。\n");
        
        System.out.println("2. 【并发能力不同：队头阻塞 vs 多路复用】（最核心的区别）");
        System.out.println("   - HTTP/1.1: 支持长连接(Keep-Alive)，但在一个 TCP 连接里，请求必须是一个一个排队处理的，前面卡了后面全卡（队头阻塞）。");
        System.out.println("   - HTTP/2: 引入了【多路复用】(Multiplexing)。所有请求都在一个 TCP 连接上并发完成，通过帧里面的 Stream ID 来区分请求，彻底解决了应用层的队头阻塞。\n");
        
        System.out.println("3. 【Header(头部)开销不同：明文 vs HPACK压缩】");
        System.out.println("   - HTTP/1.1: 每次请求都会携带大量重复的 Header (如 User-Agent, Cookie)，浪费带宽。");
        System.out.println("   - HTTP/2: 使用了 HPACK 算法在客户端和服务端维护了一张“头信息表”，相同的 Header 只需要传一个索引号，大大压缩了数据量。\n");
        
        System.out.println("4. 【服务端推送 (Server Push)】");
        System.out.println("   - HTTP/1.1: 只能客户端请求，服务端响应。");
        System.out.println("   - HTTP/2: 允许服务端在客户端明确请求之前，主动把 JS/CSS 等资源推送给客户端（注：该特性近期在某些浏览器中正逐渐被弃用）。");
        System.out.println("====================================================");
    }
}
