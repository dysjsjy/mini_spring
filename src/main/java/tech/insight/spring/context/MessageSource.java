package tech.insight.spring.context;

import java.util.Locale;

/**
 * 国际化(i18n)消息解析能力。对应 Spring 的 {@code MessageSource}。
 *
 * <p>面试点:refresh 的第 7 步附近会调用 {@code initMessageSource()} 把容器里名为
 * {@code messageSource} 的 bean 取出来当作上下文的 MessageSource;若没有,则用一个
 * 兜底实现(返回 code 本身)。所以 {@code ApplicationContext} 本身就是一个
 * MessageSource —— 调 {@code getMessage} 实际委托给内部持有的这个 bean。
 *
 * @author mini-spring
 **/
public interface MessageSource {

    /**
     * 按 code 解析消息。
     *
     * @param code           消息键(对应 properties 里的 key)
     * @param args           占位符 {0}/{1} 的填充参数,可为 null
     * @param defaultMessage 找不到时的兜底文案,可为 null
     * @param locale         目标语言
     * @return 解析后的消息;找不到且无 defaultMessage 时返回 null
     */
    String getMessage(String code, Object[] args, String defaultMessage, Locale locale);
}
