package tech.insight.spring.beans;

import tech.insight.spring.BeanDefinition;

/**
 * BeanDefinition 注册中心:管理 bean 的"元数据"。
 * 对应 Spring 的 {@code BeanDefinitionRegistry}。
 *
 * <p>扫描阶段({@code ClassPathBeanDefinitionScanner})产出 BeanDefinition,
 * 通过本接口注册进容器;BeanFactoryPostProcessor 也通过它增删改元数据。
 *
 * @author mini-spring
 **/
public interface BeanDefinitionRegistry {

    void registerBeanDefinition(String name, BeanDefinition beanDefinition);

    BeanDefinition getBeanDefinition(String name);

    boolean containsBeanDefinition(String name);

    String[] getBeanDefinitionNames();
}
