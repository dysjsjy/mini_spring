package tech.insight.spring.env;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 标准环境实现:按顺序聚合多个 {@link PropertySource}(系统属性优先,
 * 再 application.properties),并支持 ${} 占位符解析。
 * 对应 Spring 的 {@code StandardEnvironment} + {@code PropertySourcesPropertyResolver}。
 *
 * @author mini-spring
 **/
public class StandardEnvironment implements Environment {

    /** ${key} 或 ${key:default} */
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([^}]+)}");

    private final List<PropertySource> propertySources = new ArrayList<>();

    public StandardEnvironment() {
        // 系统属性源(优先级高)
        Map<String, String> sysProps = new LinkedHashMap<>();
        System.getProperties().forEach((k, v) -> sysProps.put(String.valueOf(k), String.valueOf(v)));
        propertySources.add(new PropertySource("systemProperties", sysProps));
        // application.properties 源(classpath,可缺失)
        propertySources.add(new PropertySource("application.properties", loadApplicationProperties()));
    }

    private Map<String, String> loadApplicationProperties() {
        Map<String, String> map = new LinkedHashMap<>();
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("application.properties")) {
            if (in != null) {
                Properties props = new Properties();
                props.load(in);
                props.forEach((k, v) -> map.put(String.valueOf(k), String.valueOf(v)));
            }
        } catch (Exception e) {
            System.err.println("加载 application.properties 失败: " + e.getMessage());
        }
        return map;
    }

    @Override
    public String getProperty(String key) {
        for (PropertySource source : propertySources) {
            if (source.containsProperty(key)) {
                return source.getProperty(key);
            }
        }
        return null;
    }

    @Override
    public String resolvePlaceholders(String text) {
        if (text == null || text.indexOf("${") < 0) {
            return text;
        }
        Matcher matcher = PLACEHOLDER.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String token = matcher.group(1);
            int colon = token.indexOf(':');
            String key = colon >= 0 ? token.substring(0, colon) : token;
            String defaultValue = colon >= 0 ? token.substring(colon + 1) : null;
            String value = getProperty(key);
            if (value == null) {
                value = defaultValue;
            }
            if (value == null) {
                throw new RuntimeException("无法解析占位符: ${" + token + "}");
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
}
