package tech.insight.spring;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 前置通知:在目标方法执行前调用。
 * 对应 Spring AOP 的 {@code @Before}。
 *
 * @author mini-spring
 **/
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Before {

    String value();
}
