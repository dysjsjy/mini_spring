package tech.insight.spring.event;

/**
 * 容器关闭时发布。对应 Spring 的 {@code ContextClosedEvent}。
 *
 * @author mini-spring
 **/
public class ContextClosedEvent extends ApplicationEvent {

    public ContextClosedEvent(Object source) {
        super(source);
    }
}
