package tech.insight.spring.context;

import org.apache.catalina.startup.Tomcat;

/**
 * 把内嵌 Web 容器(Tomcat)的启停接到 {@link SmartLifecycle} 链上。
 * 对应 Spring Boot 的 {@code WebServerStartStopLifecycle}。
 *
 * <p>面试点:Spring Boot 的内嵌容器 <b>不是</b> 在 finishRefresh 里硬编码
 * {@code tomcat.start()} 启动的,而是作为一个 phase 极大的 SmartLifecycle,
 * 由 {@code LifecycleProcessor.onRefresh()} 在所有单例就绪后统一拉起 —— 保证
 * 容器最后启动(此时 handler 已收集完)、最先停止。这里用 {@link #getPhase()}
 * 返回 {@code Integer.MAX_VALUE} 复刻该语义。
 *
 * @author mini-spring
 **/
public class WebServerStartStopLifecycle implements SmartLifecycle {

    private final Tomcat tomcat;
    private final int port;
    private volatile boolean running;

    public WebServerStartStopLifecycle(Tomcat tomcat, int port) {
        this.tomcat = tomcat;
        this.port = port;
    }

    @Override
    public void start() {
        try {
            this.tomcat.start();
            this.running = true;
            System.out.println("tomcat start...  port :" + port);
        } catch (Exception e) {
            throw new RuntimeException("启动内嵌 Tomcat 失败", e);
        }
    }

    @Override
    public void stop() {
        try {
            this.tomcat.stop();
            this.tomcat.destroy();
            this.running = false;
            System.out.println("tomcat stopped");
        } catch (Exception e) {
            throw new RuntimeException("停止内嵌 Tomcat 失败", e);
        }
    }

    @Override
    public boolean isRunning() {
        return this.running;
    }

    /** Web 容器最后启动、最先停止。 */
    @Override
    public int getPhase() {
        return Integer.MAX_VALUE;
    }
}
