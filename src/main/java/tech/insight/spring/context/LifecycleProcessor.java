package tech.insight.spring.context;

/**
 * 生命周期处理器:负责在 refresh 末尾启动、在 close 时停止所有 {@link Lifecycle}。
 * 对应 Spring 的 {@code LifecycleProcessor}。
 *
 * <p>refresh 的 {@code finishRefresh} 调 {@link #onRefresh()},
 * {@code close} 调 {@link #onClose()}。
 *
 * @author mini-spring
 **/
public interface LifecycleProcessor extends Lifecycle {

    /** refresh 末尾:启动所有 isAutoStartup 的 SmartLifecycle(按 phase 升序)。 */
    void onRefresh();

    /** close 时:停止所有正在运行的 Lifecycle(按 phase 降序)。 */
    void onClose();
}
