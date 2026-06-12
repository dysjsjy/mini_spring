package tech.insight.spring.env;

/**
 * 容器的配置环境抽象:取属性 + 解析占位符。对应 Spring 的 {@code Environment}。
 *
 * <p>面试点:@Value 的 ${} 占位符就是由 Environment 解析的;Environment 内部
 * 持有一组有序的 PropertySource(系统属性、application.properties 等),
 * 按顺序查找 key。
 *
 * @author mini-spring
 **/
public interface Environment {

    /** 取属性值,找不到返回 null。 */
    String getProperty(String key);

    /** 把文本里的 ${key} / ${key:default} 占位符替换成实际值。 */
    String resolvePlaceholders(String text);
}
