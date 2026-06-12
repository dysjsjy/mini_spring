package tech.insight.spring.env;

import java.util.Map;

/**
 * 一个命名的属性来源(一组 key-value)。对应 Spring 的 {@code PropertySource}。
 *
 * @author mini-spring
 **/
public class PropertySource {

    private final String name;
    private final Map<String, String> source;

    public PropertySource(String name, Map<String, String> source) {
        this.name = name;
        this.source = source;
    }

    public String getName() {
        return name;
    }

    public String getProperty(String key) {
        return source.get(key);
    }

    public boolean containsProperty(String key) {
        return source.containsKey(key);
    }
}
