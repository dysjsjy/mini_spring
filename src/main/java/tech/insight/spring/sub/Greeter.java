package tech.insight.spring.sub;

import tech.insight.spring.PostConstruct;

/**
 * 由 {@link AppConfig} 的 @Bean 方法产出的 bean(本身不带任何容器注解)。
 * 演示"第三方类也能纳入容器管理"。
 *
 * @author mini-spring
 **/
public class Greeter {

    private final String message;

    public Greeter(String message) {
        this.message = message;
    }

    @PostConstruct
    public void init() {
        System.out.println("[@Bean] Greeter 初始化, message=" + message);
    }

    public String greet() {
        return message;
    }
}
