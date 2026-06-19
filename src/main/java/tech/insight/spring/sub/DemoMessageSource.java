package tech.insight.spring.sub;

import tech.insight.spring.Component;
import tech.insight.spring.context.ResourceBundleMessageSource;

/**
 * 用户定义的 MessageSource bean。命名为 {@code messageSource} —— 这是
 * {@code initMessageSource()} 约定查找的 bean 名,容器会把它当作上下文的 i18n 源。
 *
 * <p>basename = {@code messages},对应 classpath 下的
 * {@code messages.properties}(默认/英文)与 {@code messages_zh_CN.properties}(中文)。
 *
 * @author mini-spring
 **/
@Component(name = "messageSource")
public class DemoMessageSource extends ResourceBundleMessageSource {

    public DemoMessageSource() {
        super("messages");
    }
}
