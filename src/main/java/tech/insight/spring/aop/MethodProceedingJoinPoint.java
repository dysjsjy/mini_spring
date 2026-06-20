package tech.insight.spring.aop;

import java.lang.reflect.Method;

/**
 * 把 mini-spring 的 MethodInvocation 适配成切面方法可见的 ProceedingJoinPoint。
 *
 * @author mini-spring
 **/
class MethodProceedingJoinPoint implements ProceedingJoinPoint {

    private final MethodInvocation invocation;

    MethodProceedingJoinPoint(MethodInvocation invocation) {
        this.invocation = invocation;
    }

    @Override
    public Method getMethod() {
        return invocation.getMethod();
    }

    @Override
    public Object[] getArgs() {
        return invocation.getArguments();
    }

    @Override
    public Object getTarget() {
        return invocation.getThis();
    }

    @Override
    public Class<?> getTargetClass() {
        return invocation.getTargetClass();
    }

    @Override
    public String getBeanName() {
        return invocation.getBeanName();
    }

    @Override
    public Object proceed() throws Throwable {
        return invocation.proceed();
    }

    @Override
    public Object proceed(Object[] arguments) throws Throwable {
        return invocation.proceed(arguments);
    }
}
