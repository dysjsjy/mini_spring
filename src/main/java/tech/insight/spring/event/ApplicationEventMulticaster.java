package tech.insight.spring.event;

/**
 * 事件广播器:持有监听器列表,负责把事件派发给匹配的监听器。
 * 对应 Spring 的 {@code ApplicationEventMulticaster}。
 *
 * @author mini-spring
 **/
public interface ApplicationEventMulticaster {

    void addApplicationListener(ApplicationListener<?> listener);

    void multicastEvent(ApplicationEvent event);
}
