package tech.insight.spring.aop;

/**
 * AOP 的一条增强规则:切点负责匹配方法,拦截器负责执行增强逻辑。
 * 对应 Spring 的 {@code Advisor}。
 *
 * @author mini-spring
 **/
public interface Advisor {

    MethodPointcut getPointcut();

    MethodInterceptor getInterceptor();

    int getOrder();
}
