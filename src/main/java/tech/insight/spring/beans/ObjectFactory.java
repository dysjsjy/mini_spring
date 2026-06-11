package tech.insight.spring.beans;

/**
 * 一个延迟产出对象的工厂。三级缓存里存放的就是它。
 * 对应 Spring 的 {@code ObjectFactory}。
 *
 * @author mini-spring
 **/
@FunctionalInterface
public interface ObjectFactory<T> {

    T getObject();
}
