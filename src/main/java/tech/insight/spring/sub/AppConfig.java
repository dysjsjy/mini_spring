package tech.insight.spring.sub;

import tech.insight.spring.Bean;
import tech.insight.spring.Configuration;

/**
 * 演示 Java-config:@Configuration + @Bean。
 *
 * <p>对照 @Component:这里的 {@link Greeter} 是"容器调用 greeter() 方法拿返回值"
 * 注册成 bean 的,且 {@link #greetingMessage()} 作为依赖被按类型注入到 greeter()。
 *
 * @author mini-spring
 **/
@Configuration
public class AppConfig {

    @Bean
    public String greetingMessage() {
        return "hello from @Bean";
    }

    @Bean
    public Greeter greeter(String greetingMessage) {
        return new Greeter(greetingMessage);
    }
}
