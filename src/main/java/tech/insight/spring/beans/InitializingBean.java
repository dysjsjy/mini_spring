package tech.insight.spring.beans;

/**
 * 初始化回调:在属性注入与 Aware 之后、init-method 之前执行。
 * 对应 Spring 的 {@code InitializingBean#afterPropertiesSet}。
 *
 * @author mini-spring
 **/
public interface InitializingBean {

    void afterPropertiesSet() throws Exception;
}
