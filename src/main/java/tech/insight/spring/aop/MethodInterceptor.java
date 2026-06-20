package tech.insight.spring.aop;

/**
 * AOP 通知的统一运行时形态。
 * 对应 AOP Alliance 的 {@code MethodInterceptor}。
 *
 * @author mini-spring
 **/
public interface MethodInterceptor {

    Object invoke(MethodInvocation invocation) throws Throwable;
}
