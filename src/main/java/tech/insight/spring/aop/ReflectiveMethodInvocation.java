package tech.insight.spring.aop;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

/**
 * 负责按顺序执行拦截器链,最后反射调用目标方法。
 * 对应 Spring 的 {@code ReflectiveMethodInvocation}。
 *
 * @author mini-spring
 **/
public class ReflectiveMethodInvocation implements MethodInvocation {

    private final Object target;
    private final Class<?> targetClass;
    private final Method method;
    private Object[] arguments;
    private final List<MethodInterceptor> interceptors;
    private final String beanName;
    private int currentInterceptorIndex = -1;

    public ReflectiveMethodInvocation(Object target,
                                      Class<?> targetClass,
                                      Method method,
                                      Object[] arguments,
                                      List<MethodInterceptor> interceptors,
                                      String beanName) {
        this.target = target;
        this.targetClass = targetClass;
        this.method = method;
        this.arguments = arguments != null ? arguments : new Object[0];
        this.interceptors = interceptors;
        this.beanName = beanName;
    }

    @Override
    public Method getMethod() {
        return method;
    }

    @Override
    public Object[] getArguments() {
        return arguments;
    }

    @Override
    public Object getThis() {
        return target;
    }

    @Override
    public Class<?> getTargetClass() {
        return targetClass;
    }

    @Override
    public String getBeanName() {
        return beanName;
    }

    @Override
    public Object proceed(Object[] arguments) throws Throwable {
        this.arguments = arguments != null ? arguments : new Object[0];
        return proceed();
    }

    @Override
    public Object proceed() throws Throwable {
        if (this.currentInterceptorIndex == this.interceptors.size() - 1) {
            return invokeJoinpoint();
        }
        MethodInterceptor interceptor = this.interceptors.get(++this.currentInterceptorIndex);
        return interceptor.invoke(this);
    }

    private Object invokeJoinpoint() throws Throwable {
        Method specificMethod = AopUtils.getMostSpecificMethod(method, targetClass);
        specificMethod.setAccessible(true);
        try {
            return specificMethod.invoke(target, arguments);
        } catch (InvocationTargetException e) {
            throw e.getTargetException();
        }
    }
}
