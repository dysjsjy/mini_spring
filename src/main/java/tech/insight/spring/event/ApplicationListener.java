package tech.insight.spring.event;

/**
 * 事件监听器(观察者)。对应 Spring 的 {@code ApplicationListener}。
 *
 * @author mini-spring
 **/
public interface ApplicationListener<E extends ApplicationEvent> {

    void onApplicationEvent(E event);
}
