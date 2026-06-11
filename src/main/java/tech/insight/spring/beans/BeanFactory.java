package tech.insight.spring.beans;

import java.util.List;

/**
 * 最基础的容器接口:只负责"取 bean"。
 * 对应 Spring 的 {@code org.springframework.beans.factory.BeanFactory}。
 *
 * <p>面试点:BeanFactory 是 Spring 容器的顶层接口,只定义了获取 bean 的能力,
 * 是延迟加载(getBean 时才创建)。ApplicationContext 是它的子接口,额外提供
 * 事件、国际化、资源加载、自动 BPP 注册等企业级能力,并在 refresh 时预实例化单例。
 *
 * @author mini-spring
 **/
public interface BeanFactory {

    Object getBean(String name);

    <T> T getBean(Class<T> type);

    <T> List<T> getBeans(Class<T> type);
}
