package tech.insight.spring.context;

import tech.insight.spring.beans.DefaultListableBeanFactory;

import java.util.Comparator;
import java.util.List;

/**
 * 默认生命周期处理器。对应 Spring 的 {@code DefaultLifecycleProcessor}(此处极简)。
 *
 * <p>从容器里取出所有 {@link Lifecycle} bean:
 * <ul>
 *   <li>{@link #onRefresh()}:挑出 {@link SmartLifecycle#isAutoStartup()} 的,
 *       按 {@code getPhase()} <b>升序</b> 依次 start。</li>
 *   <li>{@link #onClose()}:把正在运行的,按 phase <b>降序</b> 依次 stop。</li>
 * </ul>
 * 普通 {@link Lifecycle}(非 SmartLifecycle)的 phase 视为 0,且不自动启动。
 *
 * @author mini-spring
 **/
public class DefaultLifecycleProcessor implements LifecycleProcessor {

    private final DefaultListableBeanFactory beanFactory;
    private volatile boolean running;

    public DefaultLifecycleProcessor(DefaultListableBeanFactory beanFactory) {
        this.beanFactory = beanFactory;
    }

    @Override
    public void onRefresh() {
        List<Lifecycle> beans = beanFactory.getBeans(Lifecycle.class);
        beans.stream()
            .filter(this::isAutoStartupCandidate)
            .sorted(Comparator.comparingInt(DefaultLifecycleProcessor::phaseOf))
            .forEach(lc -> {
                if (!lc.isRunning()) {
                    lc.start();
                }
            });
        this.running = true;
    }

    @Override
    public void onClose() {
        List<Lifecycle> beans = beanFactory.getBeans(Lifecycle.class);
        beans.stream()
            .sorted(Comparator.comparingInt(DefaultLifecycleProcessor::phaseOf).reversed())
            .forEach(lc -> {
                if (lc.isRunning()) {
                    lc.stop();
                }
            });
        this.running = false;
    }

    private boolean isAutoStartupCandidate(Lifecycle lc) {
        // SmartLifecycle 看 isAutoStartup;普通 Lifecycle 不自动启动(对齐 Spring)
        return lc instanceof SmartLifecycle smart && smart.isAutoStartup();
    }

    private static int phaseOf(Lifecycle lc) {
        return lc instanceof SmartLifecycle smart ? smart.getPhase() : 0;
    }

    // ---- LifecycleProcessor 自身也是 Lifecycle,这里给出最简实现 ----

    @Override
    public void start() {
        onRefresh();
    }

    @Override
    public void stop() {
        onClose();
    }

    @Override
    public boolean isRunning() {
        return this.running;
    }
}
