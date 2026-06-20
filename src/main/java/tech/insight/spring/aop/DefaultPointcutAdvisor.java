package tech.insight.spring.aop;

/**
 * 最简单的 Advisor 实现。
 * 对应 Spring 的 {@code DefaultPointcutAdvisor}。
 *
 * @author mini-spring
 **/
public class DefaultPointcutAdvisor implements Advisor {

    private final MethodPointcut pointcut;
    private final MethodInterceptor interceptor;
    private final int order;

    public DefaultPointcutAdvisor(MethodPointcut pointcut,
                                  MethodInterceptor interceptor,
                                  int order) {
        this.pointcut = pointcut;
        this.interceptor = interceptor;
        this.order = order;
    }

    @Override
    public MethodPointcut getPointcut() {
        return pointcut;
    }

    @Override
    public MethodInterceptor getInterceptor() {
        return interceptor;
    }

    @Override
    public int getOrder() {
        return order;
    }
}
