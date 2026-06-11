package tech.insight.spring.beans;

/**
 * 让 bean 拿到所属的 ApplicationContext。
 * 对应 Spring 的 {@code ApplicationContextAware}。
 *
 * @author mini-spring
 **/
public interface ApplicationContextAware extends Aware {

    void setApplicationContext(ApplicationContext applicationContext);
}
