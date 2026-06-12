package tech.insight.spring.context;

import tech.insight.spring.beans.ApplicationContext;
import tech.insight.spring.beans.ApplicationContextAware;
import tech.insight.spring.beans.BeanPostProcessor;

/**
 * 内置 BeanPostProcessor:在 bean 初始化前,为实现了上下文级 Aware 接口的 bean
 * 回填容器基础设施。对应 Spring 的 {@code ApplicationContextAwareProcessor}。
 *
 * <p>面试点:{@code ApplicationContextAware} 等回调本质上不是 BeanFactory 直接调的,
 * 而是这个 BPP 在 {@code beforeInitializeBean} 阶段统一完成。它在
 * {@code prepareBeanFactory}(refresh 第 3 步)被直接 add 进 BPP 列表,
 * 而非走"扫描成 bean 再注册"的路 —— 因为它是基础设施,不是用户 bean。
 *
 * <p>包级可见:它是容器内部组件,不该被用户代码直接引用。
 *
 * @author mini-spring
 **/
class ApplicationContextAwareProcessor implements BeanPostProcessor {

    private final ApplicationContext applicationContext;

    ApplicationContextAwareProcessor(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    @Override
    public Object beforeInitializeBean(Object bean, String beanName) {
        if (bean instanceof ApplicationContextAware aware) {
            aware.setApplicationContext(applicationContext);
        }
        // 后续可在此扩展 EnvironmentAware / ApplicationEventPublisherAware 等上下文级 Aware
        return bean;
    }
}
