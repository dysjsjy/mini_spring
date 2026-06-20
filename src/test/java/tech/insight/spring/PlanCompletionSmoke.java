package tech.insight.spring;

import tech.insight.spring.beans.ApplicationContext;
import tech.insight.spring.aop.AopUtils;
import tech.insight.spring.context.AnnotationServletWebApplicationContext;
import tech.insight.spring.sub.BService;
import tech.insight.spring.sub.LoggingAspect;
import tech.insight.spring.sub.ServiceA;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;

/**
 * 计划收口烟测:真实启动 WebApplicationContext,验证 Bean 生命周期、AOP、i18n
 * 与 MVC 端点都能协同工作,最后显式 close 触发停机链路。
 */
public class PlanCompletionSmoke {

    public static void main(String[] args) throws Exception {
        int port = findFreePort();
        System.setProperty("server.port", String.valueOf(port));

        ApplicationContext context = null;
        try {
            context = new AnnotationServletWebApplicationContext("tech.insight.spring");
            verifyContainerFeatures(context);
            verifyMessages(context);
            verifyWebEndpoints(port);
            System.out.println("[smoke] plan completion smoke passed");
        } finally {
            if (context != null) {
                context.close();
            }
            System.clearProperty("server.port");
        }
    }

    private static void verifyContainerFeatures(ApplicationContext context) {
        Object prototype1 = context.getBean("PrototypeBean");
        Object prototype2 = context.getBean("PrototypeBean");
        assertTrue(prototype1 != prototype2, "prototype bean 应返回不同实例");

        Object serviceA = context.getBean("serviceA");
        BService bService = (BService) context.getBean("bService");
        assertTrue(AopUtils.isAopProxy(serviceA),
            "serviceA 应被 AOP 代理");
        assertTrue(bService.getServiceA() == serviceA,
            "循环依赖里提前曝光的代理应与最终单例同一对象");
        LoggingAspect loggingAspect = context.getBean(LoggingAspect.class);
        int beforeCount = loggingAspect.getInvocationCount();
        String result = ((ServiceA) serviceA).work();
        assertContains(result, "holds B=true", "代理调用后的业务返回值异常");
        assertTrue(loggingAspect.getInvocationCount() == beforeCount + 1,
            "@Around 通知应在 ServiceA.work 调用时执行一次");
    }

    private static void verifyMessages(ApplicationContext context) {
        assertEquals(
            "Hello, Tom! Welcome to mini-spring.",
            context.getMessage("greeting", new Object[]{"Tom"}, null, Locale.ENGLISH),
            "英文消息解析异常");
        assertEquals(
            "你好,小明!欢迎使用 mini-spring。",
            context.getMessage("greeting", new Object[]{"小明"}, null, Locale.SIMPLIFIED_CHINESE),
            "中文消息解析异常");
        assertEquals(
            "fallback-default",
            context.getMessage("not.exist", null, "fallback-default", Locale.ENGLISH),
            "缺失消息应回退到 defaultMessage");
    }

    private static void verifyWebEndpoints(int port) throws Exception {
        HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

        String hello = get(client, port, "/hello/a?name=Tom&age=18");
        assertContains(hello, "hello world", "/hello/a 响应异常");
        assertContains(hello, "Tom", "/hello/a 未带出 name 参数");
        assertContains(hello, "18", "/hello/a 未带出 age 参数");

        String json = get(client, port, "/hello/json?name=Tom&age=18");
        assertContains(json, "\"name\":\"Tom\"", "/hello/json 响应异常");
        assertContains(json, "\"age\":18", "/hello/json 响应异常");

        String html = get(client, port, "/hello/html?name=Tom&age=18");
        assertContains(html, "Tom", "/hello/html 未渲染 name");
    }

    private static String get(HttpClient client, int port, String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("http://127.0.0.1:" + port + path))
            .timeout(Duration.ofSeconds(5))
            .GET()
            .build();

        for (int i = 0; i < 10; i++) {
            try {
                HttpResponse<String> response = client.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                assertTrue(response.statusCode() == 200,
                    path + " 返回非 200: " + response.statusCode());
                return response.body();
            } catch (IOException e) {
                if (i == 9) {
                    throw e;
                }
                Thread.sleep(200);
            }
        }
        throw new IllegalStateException("请求未完成: " + path);
    }

    private static int findFreePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            socket.setReuseAddress(true);
            return socket.getLocalPort();
        }
    }

    private static void assertEquals(String expected, String actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + " expected=" + expected + " actual=" + actual);
        }
    }

    private static void assertContains(String actual, String expectedPart, String message) {
        if (actual == null || !actual.contains(expectedPart)) {
            throw new AssertionError(message + " body=" + actual);
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
