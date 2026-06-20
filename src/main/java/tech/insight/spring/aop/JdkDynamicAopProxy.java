package tech.insight.spring.aop;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

/**
 * 基于 JDK 动态代理的 AOP 代理。
 * 对应 Spring 的 {@code JdkDynamicAopProxy}。
 *
 * @author mini-spring
 **/
public class JdkDynamicAopProxy implements InvocationHandler {

    private final Object target;
    private final Class<?> targetClass;
    private final String beanName;
    private final List<Advisor> advisors;

    public JdkDynamicAopProxy(Object target, String beanName, List<Advisor> advisors) {
        this.target = target;
        this.targetClass = target.getClass();
        this.beanName = beanName;
        this.advisors = advisors;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        if (method.getDeclaringClass() == Object.class) {
            return invokeTargetMethod(method, args);
        }
        List<MethodInterceptor> interceptors = advisors.stream()
            .filter(advisor -> advisor.getPointcut().getMethodMatcher().matches(method, targetClass))
            .map(Advisor::getInterceptor)
            .toList();
        if (interceptors.isEmpty()) {
            return invokeTargetMethod(method, args);
        }
        return new ReflectiveMethodInvocation(
            target, targetClass, method, args, interceptors, beanName).proceed();
    }

    private Object invokeTargetMethod(Method method, Object[] args) throws Throwable {
        Method specificMethod = AopUtils.getMostSpecificMethod(method, targetClass);
        specificMethod.setAccessible(true);
        try {
            return specificMethod.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw e.getTargetException();
        }
    }
}
