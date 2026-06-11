package tech.insight.spring.beans;

/**
 * 单例池:管理已经创建好的单例实例。
 * 对应 Spring 的 {@code SingletonBeanRegistry}。
 *
 * <p>它的实现 {@code DefaultSingletonBeanRegistry} 内部持有"三级缓存",
 * 用来解决循环依赖(见阶段 6)。
 *
 * @author mini-spring
 **/
public interface SingletonBeanRegistry {

    void registerSingleton(String name, Object singletonObject);

    Object getSingleton(String name);

    boolean containsSingleton(String name);
}
