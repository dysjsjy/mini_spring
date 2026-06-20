package tech.insight.spring.sub;

import tech.insight.spring.Around;
import tech.insight.spring.Aspect;
import tech.insight.spring.Pointcut;
import tech.insight.spring.aop.ProceedingJoinPoint;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * AOP 示例切面:对所有带 @Log 的类织入环绕日志。
 *
 * <p>面试点:业务类只声明"我需要被切点命中"的标记,横切逻辑集中在切面里;
 * 容器会把这个方法转换成 Advisor,再由自动代理创建器织入目标 bean。
 *
 * @author mini-spring
 **/
@Aspect
public class LoggingAspect {

    private final AtomicInteger invocationCount = new AtomicInteger();

    @Pointcut("@within(tech.insight.spring.Log)")
    public void logAnnotatedBean() {
    }

    @Around("logAnnotatedBean()")
    public Object aroundLog(ProceedingJoinPoint joinPoint) throws Throwable {
        invocationCount.incrementAndGet();
        System.out.println("[AOP] before " + joinPoint.getTargetClass().getSimpleName()
            + "." + joinPoint.getMethod().getName());
        try {
            Object result = joinPoint.proceed();
            System.out.println("[AOP] after " + joinPoint.getTargetClass().getSimpleName()
                + "." + joinPoint.getMethod().getName());
            return result;
        } catch (Throwable ex) {
            System.out.println("[AOP] throwing " + joinPoint.getTargetClass().getSimpleName()
                + "." + joinPoint.getMethod().getName() + " -> " + ex.getClass().getSimpleName());
            throw ex;
        }
    }

    public int getInvocationCount() {
        return invocationCount.get();
    }
}
