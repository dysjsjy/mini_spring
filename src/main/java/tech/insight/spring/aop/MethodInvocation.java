package tech.insight.spring.aop;

import java.lang.reflect.Method;

/**
 * 一次被代理方法调用的上下文。
 * 对应 Spring 内部的 {@code ReflectiveMethodInvocation} 抽象。
 *
 * @author mini-spring
 **/
public interface MethodInvocation {

    Method getMethod();

    Object[] getArguments();

    Object getThis();

    Class<?> getTargetClass();

    String getBeanName();

    Object proceed() throws Throwable;

    Object proceed(Object[] arguments) throws Throwable;
}
