package tech.insight.spring;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 声明一个切面类。对齐 Spring AOP 的 {@code @Aspect} 使用方式。
 *
 * <p>这里把 {@code @Aspect} 元标注为 {@link Component},让现有扫描器能直接发现切面。
 * Spring 中 {@code @Aspect} 本身不一定等于组件,通常还要配合 {@code @Component};
 * mini-spring 为了降低学习成本做了合并。
 *
 * @author mini-spring
 **/
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Component
public @interface Aspect {

    String value() default "";

    String name() default "";
}
