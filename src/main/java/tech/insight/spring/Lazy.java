package tech.insight.spring;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标注 bean 为懒加载:不在 refresh 阶段预实例化,延迟到首次 getBean 时创建。
 * 对应 Spring 的 {@code @Lazy}。
 *
 * @author mini-spring
 **/
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface Lazy {
    boolean value() default true;
}
