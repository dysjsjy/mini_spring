package tech.insight.spring.aop;

import java.lang.reflect.Proxy;
import java.util.List;

/**
 * 创建 AOP 代理的工厂。mini-spring 当前只实现 JDK 动态代理。
 * 对应 Spring 的 {@code ProxyFactory} 常用子集。
 *
 * @author mini-spring
 **/
public class ProxyFactory {

    private final Object target;
    private final String beanName;
    private final List<Advisor> advisors;

    public ProxyFactory(Object target, String beanName, List<Advisor> advisors) {
        this.target = target;
        this.beanName = beanName;
        this.advisors = advisors;
    }

    public Object getProxy() {
        Class<?> targetClass = target.getClass();
        return Proxy.newProxyInstance(
            targetClass.getClassLoader(),
            AopUtils.getAllInterfaces(targetClass),
            new JdkDynamicAopProxy(target, beanName, advisors));
    }
}
