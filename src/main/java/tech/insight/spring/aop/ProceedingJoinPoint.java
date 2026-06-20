package tech.insight.spring.aop;

/**
 * 环绕通知专用连接点,允许切面显式推动调用链继续执行。
 * 对应 AspectJ 的 {@code ProceedingJoinPoint} 常用子集。
 *
 * @author mini-spring
 **/
public interface ProceedingJoinPoint extends JoinPoint {

    Object proceed() throws Throwable;

    Object proceed(Object[] arguments) throws Throwable;
}
