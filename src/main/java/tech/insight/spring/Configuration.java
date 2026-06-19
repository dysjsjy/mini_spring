package tech.insight.spring;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标注一个配置类(Java-config)。类内带 {@link Bean} 的方法会被
 * {@code ConfigurationClassPostProcessor} 解析成 BeanDefinition。
 * 对应 Spring 的 {@code @Configuration}。
 *
 * <p>它本身也会被容器当作一个 bean 管理(先实例化配置类,才能调用其 @Bean 方法)。
 *
 * @author mini-spring
 **/
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Component
public @interface Configuration {
    String value() default "";

    String name() default "";
}
