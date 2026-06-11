package tech.insight.spring.beans;

import java.util.List;

/**
 * 可配置、可列举的 BeanFactory:组合了"取 bean""管元数据""管单例""注册 BPP"等能力。
 * 对应 Spring 的 {@code ConfigurableListableBeanFactory}(此处做了大幅简化)。
 *
 * <p>这是 refresh() 流程中各步骤拿到的 beanFactory 类型 —— BFPP 通过它改元数据,
 * registerBeanPostProcessors 通过它登记 BPP,finishBeanFactoryInitialization
 * 通过它批量实例化单例。
 *
 * @author mini-spring
 **/
public interface ConfigurableListableBeanFactory
        extends BeanFactory, BeanDefinitionRegistry, SingletonBeanRegistry {

    /** 登记一个 BeanPostProcessor(只登记,执行延迟到每个 bean 初始化时)。 */
    void addBeanPostProcessor(BeanPostProcessor beanPostProcessor);

    /** 实例化所有非懒加载的单例 —— 对应 refresh 第 10 步。 */
    void preInstantiateSingletons();

    /** 按类型取出已注册的 BeanDefinition 名称,供 BFPP / BPP 注册阶段挑选。 */
    List<String> getBeanNamesForType(Class<?> type);
}
