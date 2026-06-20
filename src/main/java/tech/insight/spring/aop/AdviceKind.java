package tech.insight.spring.aop;

/**
 * mini-spring 支持的通知类型。
 *
 * @author mini-spring
 **/
enum AdviceKind {
    AROUND,
    BEFORE,
    AFTER_RETURNING,
    AFTER_THROWING
}
