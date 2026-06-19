package tech.insight.spring.context;

/**
 * 生命周期接口:容器启动/停止时被回调的组件。
 * 对应 Spring 的 {@code org.springframework.context.Lifecycle}。
 *
 * <p>面试点:Lifecycle 的 start/stop 由 {@code LifecycleProcessor} 在 refresh
 * 末尾(finishRefresh)和 close 时统一驱动,不是 bean 初始化的一部分。内嵌
 * Web 容器(Tomcat)的启停在 Spring Boot 里就是通过一个 Lifecycle 组件
 * ({@code WebServerStartStopLifecycle})接到这条链上的。
 *
 * @author mini-spring
 **/
public interface Lifecycle {

    /** 启动组件。 */
    void start();

    /** 停止组件。 */
    void stop();

    /** 是否正在运行。 */
    boolean isRunning();
}
