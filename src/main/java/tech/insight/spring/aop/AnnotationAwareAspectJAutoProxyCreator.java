package tech.insight.spring.aop;

import tech.insight.spring.Aspect;
import tech.insight.spring.BeanDefinition;
import tech.insight.spring.beans.BeanFactory;
import tech.insight.spring.beans.BeanFactoryAware;
import tech.insight.spring.beans.BeanFactoryPostProcessor;
import tech.insight.spring.beans.BeanPostProcessor;
import tech.insight.spring.beans.ConfigurableListableBeanFactory;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 基于 @Aspect 注解的自动代理创建器。
 * 对应 Spring 的 {@code AnnotationAwareAspectJAutoProxyCreator} 学习型子集。
 *
 * @author mini-spring
 **/
public class AnnotationAwareAspectJAutoProxyCreator
        implements BeanPostProcessor, BeanFactoryAware {

    private final AspectJAdvisorFactory advisorFactory = new AspectJAdvisorFactory();
    private final Set<String> earlyProxyReferences =
        Collections.newSetFromMap(new ConcurrentHashMap<>());
    private ConfigurableListableBeanFactory beanFactory;
    private volatile List<Advisor> cachedAdvisors;

    @Override
    public void setBeanFactory(BeanFactory beanFactory) {
        if (!(beanFactory instanceof ConfigurableListableBeanFactory configurable)) {
            throw new IllegalArgumentException("AOP 需要 ConfigurableListableBeanFactory");
        }
        this.beanFactory = configurable;
    }

    @Override
    public Object getEarlyBeanReference(Object bean, String beanName) {
        Object proxy = wrapIfNecessary(bean, beanName);
        if (proxy != bean) {
            earlyProxyReferences.add(beanName);
        }
        return proxy;
    }

    @Override
    public Object afterInitializeBean(Object bean, String beanName) {
        if (earlyProxyReferences.remove(beanName)) {
            return bean;
        }
        return wrapIfNecessary(bean, beanName);
    }

    private Object wrapIfNecessary(Object bean, String beanName) {
        Class<?> targetClass = bean.getClass();
        if (AopUtils.isAopProxy(bean) || isInfrastructureClass(targetClass)) {
            return bean;
        }
        List<Advisor> eligibleAdvisors = findEligibleAdvisors(targetClass);
        if (eligibleAdvisors.isEmpty()) {
            return bean;
        }
        if (!AopUtils.hasUserInterfaces(targetClass)) {
            System.out.println("[AOP] " + beanName + " 命中切点但没有接口,mini-spring 暂不生成类代理");
            return bean;
        }
        return new ProxyFactory(bean, beanName, eligibleAdvisors).getProxy();
    }

    private List<Advisor> findEligibleAdvisors(Class<?> targetClass) {
        List<Advisor> result = new ArrayList<>();
        for (Advisor advisor : getAdvisors()) {
            if (canApply(advisor, targetClass)) {
                result.add(advisor);
            }
        }
        result.sort(Comparator.comparingInt(Advisor::getOrder));
        return result;
    }

    private boolean canApply(Advisor advisor, Class<?> targetClass) {
        for (Method method : targetClass.getMethods()) {
            if (advisor.getPointcut().getMethodMatcher().matches(method, targetClass)) {
                return true;
            }
        }
        for (Class<?> ifc : AopUtils.getAllInterfaces(targetClass)) {
            for (Method method : ifc.getMethods()) {
                if (advisor.getPointcut().getMethodMatcher().matches(method, targetClass)) {
                    return true;
                }
            }
        }
        return false;
    }

    private List<Advisor> getAdvisors() {
        List<Advisor> advisors = cachedAdvisors;
        if (advisors != null) {
            return advisors;
        }
        synchronized (this) {
            if (cachedAdvisors != null) {
                return cachedAdvisors;
            }
            List<Advisor> found = new ArrayList<>();
            for (String name : beanFactory.getBeanDefinitionNames()) {
                BeanDefinition bd = beanFactory.getBeanDefinition(name);
                if (bd != null && bd.getBeanType().isAnnotationPresent(Aspect.class)) {
                    Object aspectBean = beanFactory.getBean(name);
                    found.addAll(advisorFactory.getAdvisors(aspectBean));
                }
            }
            found.sort(Comparator.comparingInt(Advisor::getOrder));
            cachedAdvisors = List.copyOf(found);
            return cachedAdvisors;
        }
    }

    private boolean isInfrastructureClass(Class<?> type) {
        return type.isAnnotationPresent(Aspect.class)
            || BeanPostProcessor.class.isAssignableFrom(type)
            || BeanFactoryPostProcessor.class.isAssignableFrom(type)
            || Advisor.class.isAssignableFrom(type)
            || MethodInterceptor.class.isAssignableFrom(type)
            || MethodPointcut.class.isAssignableFrom(type);
    }
}
