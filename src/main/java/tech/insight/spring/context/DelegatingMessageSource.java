package tech.insight.spring.context;

import java.util.Locale;

/**
 * 兜底 MessageSource:容器里没有用户定义的 {@code messageSource} bean 时使用。
 * 对应 Spring 的 {@code DelegatingMessageSource}(无父级时的退化行为)。
 *
 * <p>行为:有 defaultMessage 就返回 defaultMessage,否则原样返回 code 本身,
 * 从不抛异常 —— 保证 i18n 没配置时调用 {@code getMessage} 也不会让流程崩溃。
 *
 * @author mini-spring
 **/
public class DelegatingMessageSource implements MessageSource {

    @Override
    public String getMessage(String code, Object[] args, String defaultMessage, Locale locale) {
        return defaultMessage != null ? defaultMessage : code;
    }
}
