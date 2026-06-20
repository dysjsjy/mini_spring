package tech.insight.spring.aop;

/**
 * 方法级切点。mini-spring 只做方法拦截,不实现字段、构造器和引介增强。
 *
 * @author mini-spring
 **/
public interface MethodPointcut {

    MethodMatcher getMethodMatcher();
}
