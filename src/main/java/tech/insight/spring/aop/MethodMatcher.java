package tech.insight.spring.aop;

import java.lang.reflect.Method;

/**
 * 判断某个目标方法是否命中切点。
 * 对应 Spring 的 {@code MethodMatcher}。
 *
 * @author mini-spring
 **/
public interface MethodMatcher {

    boolean matches(Method method, Class<?> targetClass);
}
