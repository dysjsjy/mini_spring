package tech.insight.spring.sub;

import tech.insight.spring.Component;
import tech.insight.spring.context.SmartLifecycle;

/**
 * SmartLifecycle 活教材:打印自身的 start/stop 时机,验证它由 LifecycleProcessor
 * 在 refresh 末尾(finishRefresh)启动、在 close 时停止 —— 而非 bean 初始化阶段。
 *
 * <p>phase 设为 0(小于内嵌 Web 容器的 Integer.MAX_VALUE),所以启动时它先于
 * Tomcat、停止时晚于 Tomcat,印证 "phase 小者先启、后停"。
 *
 * @author mini-spring
 **/
@Component
public class DemoLifecycleBean implements SmartLifecycle {

    private volatile boolean running;

    @Override
    public void start() {
        this.running = true;
        System.out.println("[Lifecycle/Smart] DemoLifecycleBean.start (phase=" + getPhase() + ")");
    }

    @Override
    public void stop() {
        this.running = false;
        System.out.println("[Lifecycle/Smart] DemoLifecycleBean.stop");
    }

    @Override
    public boolean isRunning() {
        return this.running;
    }

    @Override
    public int getPhase() {
        return 0;
    }
}
