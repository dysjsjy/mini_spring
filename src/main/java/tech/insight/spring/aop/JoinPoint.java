package tech.insight.spring.aop;

import java.lang.reflect.Method;

/**
 * 暴露给切面方法的连接点信息。
 * 对应 AspectJ 的 {@code JoinPoint} 常用子集。
 *
 * @author mini-spring
 **/
public interface JoinPoint {

    Method getMethod();

    Object[] getArgs();

    Object getTarget();

    Class<?> getTargetClass();

    String getBeanName();
}
