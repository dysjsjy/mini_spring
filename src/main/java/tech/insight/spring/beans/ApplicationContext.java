package tech.insight.spring.beans;

import tech.insight.spring.event.ApplicationEventPublisher;

/**
 * 应用上下文:容器的顶层门面。继承 {@link BeanFactory} 的取 bean 能力,
 * 额外提供生命周期({@link #refresh()} / {@link #close()})与事件发布能力。
 * 对应 Spring 的 {@code ApplicationContext}。
 *
 * @author mini-spring
 **/
public interface ApplicationContext extends BeanFactory, ApplicationEventPublisher {

    /** 启动/刷新容器,执行完整的启动流程模板方法。 */
    void refresh() throws Exception;

    /** 关闭容器:发布关闭事件、销毁单例、释放资源。 */
    void close();

    /** 注册 JVM 关闭钩子,进程退出时自动 close。 */
    void registerShutdownHook();
}
