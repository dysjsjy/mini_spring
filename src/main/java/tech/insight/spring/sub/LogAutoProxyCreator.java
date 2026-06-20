package tech.insight.spring.sub;

import tech.insight.spring.Log;
import tech.insight.spring.beans.BeanPostProcessor;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;

/**
 * 极简 AOP 自动代理:为带 {@link Log} 注解、且实现了接口的 bean 生成 JDK 动态代理,
 * 在方法前后打印环绕日志。对应 Spring 的 {@code AbstractAutoProxyCreator}。
 *
 * <p>面试点(三级缓存为什么是三级):
 * <ul>
 *   <li>正常情况在 {@link #afterInitializeBean} 织入代理;</li>
 *   <li>循环依赖时,目标 bean 会被别人<b>提前引用</b>,此时在 {@link #getEarlyBeanReference}
 *       提前织入代理,并记下已代理,避免 after 阶段重复包装;</li>
 *   <li>因为代理要在"被引用的那一刻"才决定产出,三级缓存存的是 ObjectFactory
 *       而非半成品对象,从而保证循环引用各方拿到的是<b>同一个代理</b>。</li>
 * </ul>
 *
 * <p>已被通用的 {@code AnnotationAwareAspectJAutoProxyCreator + @Aspect} 替代。
 * 本类保留给学习者对比"固定规则代理"和"Advisor 通知链代理"的差异,不再标注
 * {@code @Component},因此不会被自动注册。
 *
 * @author mini-spring
 **/
@Deprecated
public class LogAutoProxyCreator implements BeanPostProcessor {

    /** 已在 getEarlyBeanReference 阶段提前代理过的 bean 名,after 阶段不再重复包装。 */
    private final Set<String> earlyProxied = new HashSet<>();

    @Override
    public Object getEarlyBeanReference(Object bean, String beanName) {
        earlyProxied.add(beanName);
        return wrapIfNeeded(bean);
    }

    @Override
    public Object afterInitializeBean(Object bean, String beanName) {
        if (earlyProxied.contains(beanName)) {
            return bean;   // 已提前代理,保持同一对象
        }
        return wrapIfNeeded(bean);
    }

    private Object wrapIfNeeded(Object bean) {
        Class<?> clazz = bean.getClass();
        if (!clazz.isAnnotationPresent(Log.class) || clazz.getInterfaces().length == 0) {
            return bean;
        }
        return Proxy.newProxyInstance(
            clazz.getClassLoader(),
            clazz.getInterfaces(),
            (proxy, method, args) -> {
                System.out.println("[AOP] before " + method.getName());
                Object result = method.invoke(bean, args);
                System.out.println("[AOP] after " + method.getName());
                return result;
            });
    }
}
