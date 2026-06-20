package tech.insight.spring;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 给切点表达式起名,供多个通知复用。
 * 对应 Spring AOP / AspectJ 注解风格里的 {@code @Pointcut}。
 *
 * @author mini-spring
 **/
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Pointcut {

    String value();
}
