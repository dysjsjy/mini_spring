package tech.insight.spring.event;

/**
 * 事件发布能力。ApplicationContext 继承它。
 * 对应 Spring 的 {@code ApplicationEventPublisher}。
 *
 * @author mini-spring
 **/
public interface ApplicationEventPublisher {

    void publishEvent(ApplicationEvent event);
}
