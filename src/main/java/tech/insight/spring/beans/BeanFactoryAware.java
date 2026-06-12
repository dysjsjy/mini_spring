package tech.insight.spring.beans;

/**
 * 让 bean 拿到所属的 BeanFactory(工厂级 Aware)。
 * 对应 Spring 的 {@code BeanFactoryAware}。
 *
 * <p>面试点:工厂级 Aware(BeanNameAware / BeanClassLoaderAware / BeanFactoryAware)
 * 由 BeanFactory 在 {@code invokeAwareMethods} 里直接回调,时机在 BPP before 之前;
 * 而上下文级 Aware(ApplicationContextAware 等)由内置的
 * {@code ApplicationContextAwareProcessor}(一个 BPP)在 before 阶段回调。
 *
 * @author mini-spring
 **/
public interface BeanFactoryAware extends Aware {

    void setBeanFactory(BeanFactory beanFactory);
}
