package tech.insight.spring.event;

/**
 * 容器刷新完成后发布(对应 refresh 的 finishRefresh)。
 * 对应 Spring 的 {@code ContextRefreshedEvent}。
 *
 * @author mini-spring
 **/
public class ContextRefreshedEvent extends ApplicationEvent {

    public ContextRefreshedEvent(Object source) {
        super(source);
    }
}
