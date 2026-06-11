package tech.insight.spring.event;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * 简单的同步事件广播器。对应 Spring 的 {@code SimpleApplicationEventMulticaster}。
 *
 * <p>派发时按监听器声明的泛型类型过滤:只把事件投递给能处理它的监听器。
 *
 * @author mini-spring
 **/
public class SimpleApplicationEventMulticaster implements ApplicationEventMulticaster {

    private final List<ApplicationListener<?>> listeners = new ArrayList<>();

    @Override
    public void addApplicationListener(ApplicationListener<?> listener) {
        this.listeners.add(listener);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void multicastEvent(ApplicationEvent event) {
        for (ApplicationListener listener : listeners) {
            if (supportsEvent(listener, event)) {
                listener.onApplicationEvent(event);
            }
        }
    }

    /** 通过解析监听器实现的 ApplicationListener<E> 泛型,判断是否处理该事件。 */
    private boolean supportsEvent(ApplicationListener<?> listener, ApplicationEvent event) {
        for (Type type : listener.getClass().getGenericInterfaces()) {
            if (type instanceof ParameterizedType pt
                    && pt.getRawType() == ApplicationListener.class) {
                Type arg = pt.getActualTypeArguments()[0];
                if (arg instanceof Class<?> eventType) {
                    return eventType.isInstance(event);
                }
            }
        }
        // 未声明具体泛型,默认全部接收
        return true;
    }
}
