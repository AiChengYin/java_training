package com.yinaicheng.network.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URL;
import java.util.Scanner;

/**
 * 演示：全真模拟 HTTP 状态码及其底层含义
 * 
 * 💡 面试八股文核心考点：
 * HTTP 状态码分为 5 大类：
 * - 1xx：信息提示（目前协议升级等使用，业务开发中较少见）。
 * - 2xx：成功（代表客户端请求被服务端成功接收并处理）。
 * - 3xx：重定向（代表需要客户端进一步操作，比如浏览器会自动跳转去另一个网址）。
 * - 4xx：客户端错误（代表是【前端或调用方】的锅，比如参数传错、没带 Token、路径写错）。
 * - 5xx：服务端错误（代表是【后端服务器】的锅，比如代码抛异常了、网关挂了、服务器超载宕机了）。
 */
public class HttpStatusCodesDemo {

    public static void main(String[] args) throws Exception {
        // 1. 借助 JDK 自带的工具，在本地 8081 端口启动一个微型 HTTP 服务器
        HttpServer server = HttpServer.create(new InetSocketAddress(8081), 0);

        // ==========================================================
        // 服务端：注册不同的 API 路由，专门返回特定的 HTTP 状态码
        // ==========================================================

        // 【200 OK】：最常见的成功状态码
        server.createContext("/api/200", exchange -> 
            sendResponse(exchange, 200, "200 OK: 请求完全成功！"));

        // 【301 Moved Permanently / 302 Found】：重定向
        // 面试点：301 是永久重定向（浏览器会缓存），302 是临时重定向。
        server.createContext("/api/301", exchange -> {
            exchange.getResponseHeaders().add("Location", "/api/200"); // 告诉客户端新地址在哪
            sendResponse(exchange, 301, "301 Moved Permanently: 网址已永久搬家，请去 /api/200 找我");
        });

        // 【400 Bad Request】：客户端参数错误
        server.createContext("/api/400", exchange -> 
            sendResponse(exchange, 400, "400 Bad Request: 客户端报错，你传的参数格式不对或缺少必填项！"));

        // 【401 Unauthorized】：未授权（未登录）
        server.createContext("/api/401", exchange -> 
            sendResponse(exchange, 401, "401 Unauthorized: 客户端报错，你没有提供 Token 或未登录！"));

        // 【403 Forbidden】：禁止访问（已登录但没权限）
        server.createContext("/api/403", exchange -> 
            sendResponse(exchange, 403, "403 Forbidden: 客户端报错，虽然你登录了，但你是普通用户，无权访问管理员接口！"));

        // 【404 Not Found】：接口不存在。HttpServer 默认如果没有 Context 匹配就会返回 404。

        // 【405 Method Not Allowed】：方法不允许
        server.createContext("/api/405", exchange -> {
            if ("GET".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "405 Method Not Allowed: 客户端报错，这个接口只支持 POST，你却用了 GET！");
            }
        });

        // 【500 Internal Server Error】：服务器内部错误
        server.createContext("/api/500", exchange -> 
            sendResponse(exchange, 500, "500 Internal Server Error: 服务端报错，我的 Java 代码里抛出了空指针异常！"));

        // 【502 Bad Gateway】：网关错误（常用于 Nginx 等反向代理）
        server.createContext("/api/502", exchange -> 
            sendResponse(exchange, 502, "502 Bad Gateway: 服务端报错，我是网关(Nginx)，我把请求转给下游真实服务器时，发现下游挂了！"));

        // 【503 Service Unavailable】：服务不可用
        server.createContext("/api/503", exchange -> 
            sendResponse(exchange, 503, "503 Service Unavailable: 服务端报错，我太忙了（线程池满了/正在发版重启），现在无法处理你的请求！"));

        server.setExecutor(null);
        server.start();
        System.out.println("=== 迷你 HTTP 服务器已启动 (端口: 8081) ===\n");


        // ==========================================================
        // 客户端：模拟发起 HTTP 请求，观察各种状态码
        // ==========================================================
        
        System.out.println("------ 开始演示 2xx (成功状态码) ------");
        mockClientRequest("http://localhost:8081/api/200", "GET");

        System.out.println("\n------ 开始演示 3xx (重定向状态码) ------");
        mockClientRequest("http://localhost:8081/api/301", "GET");

        System.out.println("\n------ 开始演示 4xx (客户端自己造成的错误) ------");
        mockClientRequest("http://localhost:8081/api/400", "GET");
        mockClientRequest("http://localhost:8081/api/401", "GET");
        mockClientRequest("http://localhost:8081/api/403", "GET");
        mockClientRequest("http://localhost:8081/api/what_is_this", "GET"); // 演示 404
        mockClientRequest("http://localhost:8081/api/405", "GET");

        System.out.println("\n------ 开始演示 5xx (后端服务器自身崩溃的错误) ------");
        mockClientRequest("http://localhost:8081/api/500", "GET");
        mockClientRequest("http://localhost:8081/api/502", "GET");
        mockClientRequest("http://localhost:8081/api/503", "GET");

        // 关闭服务器
        server.stop(0);
        System.out.println("\n=== 演示结束，服务器已关闭 ===");
    }

    /**
     * 服务端工具方法：向客户端发送指定的 HTTP 状态码和响应文本
     */
    private static void sendResponse(HttpExchange exchange, int statusCode, String response) throws IOException {
        byte[] bytes = response.getBytes("UTF-8");
        exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        OutputStream os = exchange.getResponseBody();
        os.write(bytes);
        os.close();
    }

    /**
     * 客户端工具方法：发起 HTTP 请求并打印结果
     */
    private static void mockClientRequest(String urlStr, String method) {
        try {
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            
            // 关键：禁止 Java 自动处理重定向，这样我们才能直观地看到 301 状态码，否则它会自动跳到 200
            conn.setInstanceFollowRedirects(false); 
            
            int responseCode = conn.getResponseCode();
            System.out.printf("👉 发起请求: %s%n", urlStr);
            System.out.printf("   [状态码]: %d%n", responseCode);
            
            // 如果状态码 >= 400，Java 会把响应放到 ErrorStream 里
            InputStream is = (responseCode >= 400) ? conn.getErrorStream() : conn.getInputStream();
            if (is != null) {
                Scanner s = new Scanner(is, "UTF-8").useDelimiter("\\A");
                String responseBody = s.hasNext() ? s.next() : "（无响应体）";
                System.out.printf("   [服务端返回]: %s%n", responseBody);
                is.close();
            }
        } catch (Exception e) {
            System.out.println("请求失败: " + e.getMessage());
        }
    }
}
