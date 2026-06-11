package tech.insight.spring.beans;

import tech.insight.spring.BeanDefinition;

/**
 * Bean 后置处理器:在 bean 的初始化前后增强 <b>实例</b>。
 * 对应 Spring 的 {@code BeanPostProcessor}。
 *
 * <p>方法名沿用本项目原有命名;在 Spring 中分别对应
 * {@code postProcessBeforeInitialization} / {@code postProcessAfterInitialization}。
 *
 * <p>面试点:BPP 操作的是"已实例化的 bean 对象",执行在实例化之后;
 * 而 BeanFactoryPostProcessor 操作的是"BeanDefinition 元数据",执行在实例化之前。
 * AOP 代理、{@code @Autowired} 注入(AutowiredAnnotationBeanPostProcessor)都是 BPP。
 *
 * @author mini-spring
 **/
public interface BeanPostProcessor {

    default Object beforeInitializeBean(Object bean, String beanName) {
        return bean;
    }

    default Object afterInitializeBean(Object bean, String beanName) {
        return bean;
    }

    /**
     * 三级缓存的代理插入点:当一个正在创建中的 bean 被循环依赖提前引用时,
     * 由该方法决定"提前曝光的引用"是原始对象还是代理对象。
     * 默认返回原始对象;AOP 实现会在这里返回代理。对应 Spring 的
     * {@code SmartInstantiationAwareBeanPostProcessor#getEarlyBeanReference}。
     */
    default Object getEarlyBeanReference(Object bean, String beanName) {
        return bean;
    }

    /** 是否对该 BeanDefinition 生效(默认全部生效)。预留扩展位。 */
    default boolean supports(BeanDefinition beanDefinition) {
        return true;
    }
}
