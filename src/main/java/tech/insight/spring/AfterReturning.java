package tech.insight.spring;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 返回通知:目标方法正常返回后调用。
 * 对应 Spring AOP 的 {@code @AfterReturning}。
 *
 * @author mini-spring
 **/
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AfterReturning {

    String value();
}
