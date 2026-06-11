package tech.insight.spring.beans;

/**
 * 让 bean 感知到自己在容器中的名字。
 * 对应 Spring 的 {@code BeanNameAware},在属性注入后、初始化前回调。
 *
 * @author mini-spring
 **/
public interface BeanNameAware extends Aware {

    void setBeanName(String name);
}
