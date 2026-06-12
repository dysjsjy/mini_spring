package tech.insight.spring;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 演示用切面标记:被标注的 bean 会被 {@code LogAutoProxyCreator} 织入环绕日志代理。
 * 类比 Spring AOP 里"被切点命中的目标类"。
 *
 * @author mini-spring
 **/
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface Log {
}
