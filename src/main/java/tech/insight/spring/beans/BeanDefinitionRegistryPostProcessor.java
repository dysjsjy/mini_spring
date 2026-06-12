package tech.insight.spring.beans;

import tech.insight.spring.BeanDefinition;

/**
 * BFPP 的子接口:除了能改 BeanDefinition 元数据,还能 <b>注册新的</b> BeanDefinition。
 * 对应 Spring 的 {@code BeanDefinitionRegistryPostProcessor}。
 *
 * <p>面试点:它的 {@code postProcessBeanDefinitionRegistry} 跑在所有普通 BFPP 之前,
 * 因此它注册的新定义能被后续 BFPP 看到。{@code ConfigurationClassPostProcessor}
 * (解析 @Configuration/@Bean)正是用它在这个更早的子阶段把 @Bean 定义补进容器。
 *
 * @author mini-spring
 **/
public interface BeanDefinitionRegistryPostProcessor extends BeanFactoryPostProcessor {

    /** 在普通 BFPP 之前执行:可向 registry 注册新的 BeanDefinition。 */
    void postProcessBeanDefinitionRegistry(BeanDefinitionRegistry registry);
}
