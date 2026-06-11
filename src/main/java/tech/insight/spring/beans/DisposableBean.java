package tech.insight.spring.beans;

/**
 * 销毁回调:容器关闭时执行。对应 Spring 的 {@code DisposableBean#destroy}。
 *
 * @author mini-spring
 **/
public interface DisposableBean {

    void destroy() throws Exception;
}
