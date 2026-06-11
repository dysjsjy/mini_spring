package tech.insight.spring.beans;

/**
 * BeanFactory 后置处理器:在所有 bean 实例化 <b>之前</b> 调用,
 * 是修改 BeanDefinition(元数据)的最后机会。
 * 对应 Spring 的 {@code BeanFactoryPostProcessor}。
 *
 * <p>面试点:BFPP 操作元数据、执行在前;BPP 操作实例、执行在后。
 * Spring 里 {@code ConfigurationClassPostProcessor}(解析 @Configuration/@Bean/
 * @ComponentScan)、{@code PropertySourcesPlaceholderConfigurer}(替换 ${} 占位符)
 * 都是 BFPP。
 *
 * @author mini-spring
 **/
public interface BeanFactoryPostProcessor {

    void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory);
}
