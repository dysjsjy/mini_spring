package tech.insight.spring;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 环绕通知:可以在目标方法前后执行逻辑,也可以决定是否继续调用 {@code proceed()}。
 * 对应 Spring AOP 的 {@code @Around}。
 *
 * @author mini-spring
 **/
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Around {

    String value();
}
