package tech.insight.spring;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标注在 {@link Configuration} 配置类的方法上:该方法的返回值被注册为一个 bean。
 * 对应 Spring 的 {@code @Bean}。
 *
 * <p>面试点:{@code @Component} 是"类→容器反射 new";{@code @Bean} 是"容器调用
 * 你写的工厂方法、拿返回值"。后者适合无法加注解的第三方类,以及需要自定义构造逻辑
 * 的场景。方法形参即该 bean 的依赖(容器按类型注入)。
 *
 * @author mini-spring
 **/
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Bean {
    /** bean 名;为空时取方法名。 */
    String name() default "";
}
