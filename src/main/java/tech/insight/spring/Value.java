package tech.insight.spring;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 把配置值/表达式注入字段。对应 Spring 的 {@code @Value}。
 * 形如 {@code @Value("${server.port:8080}")},占位符由 Environment 解析。
 *
 * @author mini-spring
 **/
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Value {
    String value();
}
