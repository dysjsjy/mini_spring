package tech.insight.spring.event;

/**
 * 所有应用事件的基类。对应 Spring 的 {@code ApplicationEvent}。
 *
 * @author mini-spring
 **/
public abstract class ApplicationEvent {

    private final Object source;

    protected ApplicationEvent(Object source) {
        this.source = source;
    }

    /** 事件源:通常是发布事件的 ApplicationContext。 */
    public Object getSource() {
        return source;
    }
}
