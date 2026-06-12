package tech.insight.spring;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 声明 bean 的作用域。对应 Spring 的 {@code @Scope}。
 *
 * @author mini-spring
 **/
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface Scope {
    /** singleton(默认)或 prototype。 */
    String value() default "singleton";
}
