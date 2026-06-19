package tech.insight.spring.context;

/**
 * 增强版生命周期:支持自动启动、分阶段(phase)启停。
 * 对应 Spring 的 {@code SmartLifecycle}。
 *
 * <p>相比 {@link Lifecycle},多了三点:
 * <ul>
 *   <li>{@link #isAutoStartup()}:refresh 时是否自动 start(普通 Lifecycle 不会自动启动)。</li>
 *   <li>{@link #getPhase()}:启停顺序。<b>start 时 phase 小的先启;stop 时 phase 大的先停</b>
 *       —— 保证依赖方先于被依赖方启动、后于被依赖方停止。</li>
 *   <li>{@code WebServerStartStopLifecycle} 用很大的 phase,确保 Web 容器最后启动、最先停止。</li>
 * </ul>
 *
 * @author mini-spring
 **/
public interface SmartLifecycle extends Lifecycle {

    /** 默认 phase:最大值,意味着最后启动、最先停止(Web 容器即用此值附近)。 */
    int DEFAULT_PHASE = Integer.MAX_VALUE;

    /** refresh 末尾是否自动启动。默认 true。 */
    default boolean isAutoStartup() {
        return true;
    }

    /** 启停阶段。start 升序、stop 降序。默认最大。 */
    default int getPhase() {
        return DEFAULT_PHASE;
    }
}
