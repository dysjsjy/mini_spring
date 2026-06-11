package tech.insight.spring.context;

import tech.insight.spring.beans.ClassPathBeanDefinitionScanner;
import tech.insight.spring.beans.ConfigurableListableBeanFactory;
import tech.insight.spring.beans.DefaultListableBeanFactory;

/**
 * 基于注解扫描的应用上下文(非 Web)。
 * 对应 Spring 的 {@code AnnotationConfigApplicationContext}。
 *
 * @author mini-spring
 **/
public class AnnotationApplicationContext extends AbstractApplicationContext {

    private final String basePackage;

    public AnnotationApplicationContext(String basePackage) throws Exception {
        this.basePackage = basePackage;
        refresh();
    }

    @Override
    protected ConfigurableListableBeanFactory obtainFreshBeanFactory() throws Exception {
        DefaultListableBeanFactory beanFactory = new DefaultListableBeanFactory();
        new ClassPathBeanDefinitionScanner(beanFactory).scan(basePackage);
        return beanFactory;
    }
}
