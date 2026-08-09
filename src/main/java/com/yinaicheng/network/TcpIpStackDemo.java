package com.yinaicheng.network;

/**
 * 演示：纯 Java 模拟 TCP/IP 协议栈的四层结构与数据封装/解封装过程
 * 
 * 💡 面试八股文核心考点：
 * 1. 四层模型分别是哪几层？
 *    答：应用层、传输层、网络层、网络接口层(链路层)。
 * 2. 它们的核心功能分别是什么？
 *    答：
 *    - 应用层：决定“发什么数据”（如 HTTP）。
 *    - 传输层：决定“发给哪个软件”（靠 Port 端口号区分）。
 *    - 网络层：决定“发给哪台电脑”（靠 IP 地址在广域网中路由寻址）。
 *    - 链路层：决定“如何发给下一个邻居”（靠 MAC 地址在局域网内传输）。
 * 3. 数据是怎么在网络中传输的？
 *    答：发送端【自顶向下】层层穿衣服（封装 Header）；接收端【自底向上】层层脱衣服（解封装 Header）。
 */
public class TcpIpStackDemo {

    public static void main(String[] args) {
        System.out.println("=== 深入理解 TCP/IP 协议栈：数据封装与解封装演示 ===\n");

        String originalData = "Hello Server, I want to fetch index.html";
        System.out.println("🧑‍💻 [用户程序] 准备发送原始数据: " + originalData + "\n");

        // ==========================================================
        // ---------- 发送端：自顶向下进行数据封装 (穿衣服) ----------
        // ==========================================================
        System.out.println("--- 📤 [发送端电脑] 开始层层封装数据 (自顶向下) ---");
        
        // 1. 应用层 (Application Layer)
        String appData = ApplicationLayer.encapsulate(originalData);
        
        // 2. 传输层 (Transport Layer)
        String transportData = TransportLayer.encapsulate(appData, 8080, 80);
        
        // 3. 网络层 (Network Layer)
        String networkData = NetworkLayer.encapsulate(transportData, "192.168.1.10", "8.8.8.8");
        
        // 4. 数据链路层 (Link Layer)
        String linkData = LinkLayer.encapsulate(networkData, "AA:BB:CC", "DD:EE:FF");

        System.out.println("\n🌐 [物理网线] 最终变成 0101 电信号在网线上传输的数据包长这样 (极其臃肿): \n" + linkData + "\n");

        // ==========================================================
        // ---------- 接收端：自底向上进行数据解封装 (脱衣服) ----------
        // ==========================================================
        System.out.println("--- 📥 [接收端服务器] 开始层层解封装数据 (自底向上) ---");

        // 1. 数据链路层：网卡收到数据，剥离 MAC 头部
        String decNetworkData = LinkLayer.decapsulate(linkData);

        // 2. 网络层：操作系统内核剥离 IP 头部
        String decTransportData = NetworkLayer.decapsulate(decNetworkData);

        // 3. 传输层：剥离 TCP 头部，找到对应的端口号
        String decAppData = TransportLayer.decapsulate(decTransportData);

        // 4. 应用层：Tomcat 等软件剥离 HTTP 头部，拿到真正的业务数据
        String finalData = ApplicationLayer.decapsulate(decAppData);

        System.out.println("\n💻 [服务器软件] 历经千辛万苦，最终接收到的业务数据: " + finalData);
        System.out.println("\n=== 演示结束 ===");
    }

    /**
     * 1. 应用层 (Application Layer)
     * 功能：为用户的应用程序（如浏览器、QQ）提供网络服务，规定数据格式。常见协议：HTTP, FTP, DNS。
     */
    static class ApplicationLayer {
        public static String encapsulate(String data) {
            String header = "[HTTP Header: GET /index.html] "; // 加上应用层协议头
            String result = header + data;
            System.out.println("  第一层【应用层】 封装完成: " + result);
            return result;
        }

        public static String decapsulate(String data) {
            System.out.println("  第四层【应用层】 剥离 HTTP Header，将纯数据交给具体软件...");
            return data.replace("[HTTP Header: GET /index.html] ", "");
        }
    }

    /**
     * 2. 传输层 (Transport Layer)
     * 功能：提供端到端（进程到进程）的通信。常见协议：TCP（可靠通信）, UDP（不可靠通信）。
     * 核心标识：Port（端口号），决定数据交给电脑上的哪个软件（如 80 端口交给 Web 服务器）。
     */
    static class TransportLayer {
        public static String encapsulate(String data, int srcPort, int dstPort) {
            // 加上传输层协议头（源端口、目的端口）
            String header = String.format("[TCP Header: SrcPort=%d, DstPort=%d] ", srcPort, dstPort);
            String result = header + data;
            System.out.println("  第二层【传输层】 封装完成: " + result);
            return result;
        }

        public static String decapsulate(String data) {
            System.out.println("  第三层【传输层】 剥离 TCP Header，根据 DstPort 寻找对应软件...");
            return data.substring(data.indexOf("] ") + 2); 
        }
    }

    /**
     * 3. 网络层 (Network Layer)
     * 功能：负责在不同网络之间进行路由选择和寻址。常见协议：IP, ICMP。
     * 核心标识：IP 地址，决定数据在广域网（全球）中发送到哪一台具体的电脑上。
     */
    static class NetworkLayer {
        public static String encapsulate(String data, String srcIp, String dstIp) {
            // 加上网络层协议头（源IP、目的IP）
            String header = String.format("[IP Header: SrcIP=%s, DstIP=%s] ", srcIp, dstIp);
            String result = header + data;
            System.out.println("  第三层【网络层】 封装完成: " + result);
            return result;
        }

        public static String decapsulate(String data) {
            System.out.println("  第二层【网络层】 剥离 IP Header，确认 DstIP 是本机...");
            return data.substring(data.indexOf("] ") + 2);
        }
    }

    /**
     * 4. 数据链路层 (Link Layer / Network Interface Layer)
     * 功能：负责在同一个局域网内的相邻节点之间传送数据帧。常见协议：以太网协议、ARP。
     * 核心标识：MAC 地址（网卡出厂自带的物理地址），决定下一个路由节点是谁。
     */
    static class LinkLayer {
        public static String encapsulate(String data, String srcMac, String dstMac) {
            // 加上链路层协议头（源MAC、目的MAC）
            String header = String.format("[MAC Header: SrcMAC=%s, DstMAC=%s] ", srcMac, dstMac);
            String result = header + data;
            System.out.println("  第四层【链路层】 封装完成 (即将转为电信号发送): " + result);
            return result;
        }

        public static String decapsulate(String data) {
            System.out.println("  第一层【链路层】 网卡收到光电信号，剥离 MAC Header...");
            return data.substring(data.indexOf("] ") + 2);
        }
    }
}
