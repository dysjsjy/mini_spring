package tech.insight.spring;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 演示用业务标记:被标注的 bean 会被 {@code LoggingAspect} 的
 * {@code @within(tech.insight.spring.Log)} 切点命中。
 * 类比 Spring AOP 里"被切点表达式选中的目标类"。
 *
 * @author mini-spring
 **/
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface Log {
}
