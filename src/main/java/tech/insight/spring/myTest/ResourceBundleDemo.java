package tech.insight.spring.myTest;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * 单独演示 JDK ResourceBundle 的用法。
 *
 * <p>basename = {@code messages} 时,ResourceBundle 会按 Locale 在 classpath 下寻找:
 * <ul>
 *   <li>{@code messages.properties}:基础资源</li>
 *   <li>{@code messages_zh_CN.properties}:简体中文资源</li>
 * </ul>
 *
 * <p>mini-spring 的 {@code ResourceBundleMessageSource} 只是把这套查找逻辑包装成
 * Spring 风格的 {@code MessageSource} 接口,再由 refresh 阶段的
 * {@code initMessageSource()} 挂到 ApplicationContext 上。
 */
public class ResourceBundleDemo {

    private static final String BASENAME = "messages";

    public static void main(String[] args) {
        printGreeting(Locale.ENGLISH, "Tom");
        printGreeting(Locale.SIMPLIFIED_CHINESE, "小明");
        printMissingCode(Locale.ENGLISH);
    }

    private static void printGreeting(Locale locale, String name) {
        ResourceBundle bundle = loadBundle(locale);
        String pattern = bundle.getString("greeting");
        String message = new MessageFormat(pattern, locale).format(new Object[]{name});
        System.out.println(locale + " -> " + message);
    }

    private static void printMissingCode(Locale locale) {
        try {
            loadBundle(locale).getString("not.exist");
        } catch (MissingResourceException e) {
            System.out.println("missing code -> " + e.getKey());
        }
    }

    private static ResourceBundle loadBundle(Locale locale) {
        return ResourceBundle.getBundle(BASENAME, locale,
            ResourceBundleDemo.class.getClassLoader(),
            ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_DEFAULT));
    }
}
