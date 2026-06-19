package tech.insight.spring.sub;

import tech.insight.spring.Component;
import tech.insight.spring.PostConstruct;
import tech.insight.spring.Value;

/**
 * 演示 @Value:
 * <ul>
 *   <li>{@code appName} 从 application.properties 读取(app.name=mini-spring)</li>
 *   <li>{@code port} 优先读 {@code server.port},缺失时再回退到 8080</li>
 * </ul>
 *
 * @author mini-spring
 **/
@Component
public class ServerConfig {

    @Value("${app.name}")
    private String appName;

    @Value("${server.port:8080}")
    private int port;

    @PostConstruct
    public void init() {
        System.out.println("[@Value] app.name=" + appName + " ; server.port=" + port);
    }
}
