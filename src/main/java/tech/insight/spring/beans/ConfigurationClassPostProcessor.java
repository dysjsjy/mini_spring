package tech.insight.spring.beans;

import tech.insight.spring.Bean;
import tech.insight.spring.BeanDefinition;
import tech.insight.spring.Configuration;

import java.lang.reflect.Method;

/**
 * 解析 {@link Configuration} 配置类:把类内每个 {@link Bean} 方法注册成 BeanDefinition。
 * 对应 Spring 的 {@code ConfigurationClassPostProcessor}。
 *
 * <p>它是一个 {@link BeanDefinitionRegistryPostProcessor},在 refresh 第 5 步的
 * <b>第一子阶段</b>执行(早于普通 BFPP),把 @Bean 的元数据补进容器。被它注册的
 * BeanDefinition 带有 factoryBeanName + factoryMethod,创建时走"调用配置类方法"
 * 而非反射构造。
 *
 * @author mini-spring
 **/
public class ConfigurationClassPostProcessor implements BeanDefinitionRegistryPostProcessor {

    @Override
    public void postProcessBeanDefinitionRegistry(BeanDefinitionRegistry registry) {
        // 复制一份名字,避免边遍历边注册导致并发修改
        for (String name : registry.getBeanDefinitionNames().clone()) {
            BeanDefinition bd = registry.getBeanDefinition(name);
            Class<?> type = bd.getBeanType();
            if (!type.isAnnotationPresent(Configuration.class)) {
                continue;
            }
            for (Method method : type.getDeclaredMethods()) {
                Bean beanAnno = method.getAnnotation(Bean.class);
                if (beanAnno == null) {
                    continue;
                }
                String beanName = beanAnno.name().isEmpty() ? method.getName() : beanAnno.name();
                BeanDefinition beanBd = new BeanDefinition(
                    beanName, method.getReturnType(), name, method);
                registry.registerBeanDefinition(beanName, beanBd);
            }
        }
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        // @Bean 的解析已在 postProcessBeanDefinitionRegistry 完成,这里无需再做
    }
}
