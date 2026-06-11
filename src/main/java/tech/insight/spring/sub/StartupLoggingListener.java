package tech.insight.spring.sub;

import tech.insight.spring.Component;
import tech.insight.spring.event.ApplicationListener;
import tech.insight.spring.event.ContextRefreshedEvent;

/**
 * 示例监听器:容器刷新完成时打印启动耗时 —— 演示事件机制(观察者模式)。
 * 类似 Spring Boot 里挂在 ContextRefreshedEvent 上的"启动后"逻辑。
 *
 * @author mini-spring
 **/
@Component
public class StartupLoggingListener implements ApplicationListener<ContextRefreshedEvent> {

    @Override
    public void onApplicationEvent(ContextRefreshedEvent event) {
        System.out.println("[Event] 容器刷新完成 ContextRefreshedEvent,source="
            + event.getSource().getClass().getSimpleName());
    }
}
