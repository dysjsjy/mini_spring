package tech.insight.spring.context;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * 基于 JDK {@link ResourceBundle} 的 MessageSource 实现。
 * 对应 Spring 的 {@code ResourceBundleMessageSource}(此处极简)。
 *
 * <p>给定一个 basename(如 {@code messages}),会去 classpath 找
 * {@code messages.properties}(默认)、{@code messages_zh_CN.properties}(中文)等,
 * 由 {@link ResourceBundle} 按 locale 自动选择,再用 {@link MessageFormat} 填充
 * {0}/{1} 占位符。
 *
 * @author mini-spring
 **/
public class ResourceBundleMessageSource implements MessageSource {

    private String basename = "messages";

    public ResourceBundleMessageSource() {
    }

    public ResourceBundleMessageSource(String basename) {
        this.basename = basename;
    }

    public void setBasename(String basename) {
        this.basename = basename;
    }

    @Override
    public String getMessage(String code, Object[] args, String defaultMessage, Locale locale) {
        Locale target = locale != null ? locale : Locale.getDefault();
        String pattern = resolveCode(code, target);
        if (pattern == null) {
            pattern = defaultMessage;
        }
        if (pattern == null) {
            return null;
        }
        if (args == null || args.length == 0) {
            return pattern;
        }
        // 注意:MessageFormat 与 locale 绑定,影响数字/日期格式化
        return new MessageFormat(pattern, target).format(args);
    }

    private String resolveCode(String code, Locale locale) {
        try {
            ResourceBundle bundle = ResourceBundle.getBundle(basename, locale,
                getClass().getClassLoader(),
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_DEFAULT));
            return bundle.getString(code);
        } catch (MissingResourceException e) {
            return null;
        }
    }
}
