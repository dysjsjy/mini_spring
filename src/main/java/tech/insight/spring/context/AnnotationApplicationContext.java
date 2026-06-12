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
        // 注册内置 BFPP:解析 @Configuration / @Bean(对齐 Spring 的内置后置处理器)
        tech.insight.spring.BeanDefinition configPP = new tech.insight.spring.BeanDefinition(
            tech.insight.spring.beans.ConfigurationClassPostProcessor.class);
        beanFactory.registerBeanDefinition(configPP.getName(), configPP);
        return beanFactory;
    }
}
