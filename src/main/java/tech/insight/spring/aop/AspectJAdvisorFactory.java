package tech.insight.spring.aop;

import tech.insight.spring.AfterReturning;
import tech.insight.spring.AfterThrowing;
import tech.insight.spring.Around;
import tech.insight.spring.Before;
import tech.insight.spring.Pointcut;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 把 @Aspect 类里的通知方法转换成 Advisor。
 * 对应 Spring 的 {@code ReflectiveAspectJAdvisorFactory} 常用子集。
 *
 * @author mini-spring
 **/
public class AspectJAdvisorFactory {

    public List<Advisor> getAdvisors(Object aspectBean) {
        Class<?> aspectClass = aspectBean.getClass();
        Map<String, String> namedPointcuts = collectNamedPointcuts(aspectClass);
        List<Advisor> advisors = new ArrayList<>();
        int order = 0;
        for (Method method : aspectClass.getDeclaredMethods()) {
            AdviceDescriptor descriptor = findAdviceDescriptor(method);
            if (descriptor == null) {
                continue;
            }
            String expression = resolveExpression(descriptor.expression(), namedPointcuts);
            MethodPointcut pointcut = new AspectJExpressionPointcut(expression);
            MethodInterceptor interceptor = new AspectJAdviceMethodInterceptor(
                aspectBean, method, descriptor.kind());
            advisors.add(new DefaultPointcutAdvisor(pointcut, interceptor, order++));
        }
        return advisors;
    }

    private Map<String, String> collectNamedPointcuts(Class<?> aspectClass) {
        Map<String, String> result = new HashMap<>();
        for (Method method : aspectClass.getDeclaredMethods()) {
            Pointcut pointcut = method.getAnnotation(Pointcut.class);
            if (pointcut != null) {
                result.put(method.getName() + "()", pointcut.value());
            }
        }
        return result;
    }

    private AdviceDescriptor findAdviceDescriptor(Method method) {
        AdviceDescriptor descriptor = null;
        Around around = method.getAnnotation(Around.class);
        if (around != null) {
            descriptor = singleAdvice(method, descriptor, AdviceKind.AROUND, around.value());
        }
        Before before = method.getAnnotation(Before.class);
        if (before != null) {
            descriptor = singleAdvice(method, descriptor, AdviceKind.BEFORE, before.value());
        }
        AfterReturning afterReturning = method.getAnnotation(AfterReturning.class);
        if (afterReturning != null) {
            descriptor = singleAdvice(method, descriptor,
                AdviceKind.AFTER_RETURNING, afterReturning.value());
        }
        AfterThrowing afterThrowing = method.getAnnotation(AfterThrowing.class);
        if (afterThrowing != null) {
            descriptor = singleAdvice(method, descriptor,
                AdviceKind.AFTER_THROWING, afterThrowing.value());
        }
        return descriptor;
    }

    private AdviceDescriptor singleAdvice(Method method,
                                          AdviceDescriptor current,
                                          AdviceKind kind,
                                          String expression) {
        if (current != null) {
            throw new IllegalArgumentException("一个切面方法只能声明一种通知: "
                + method.getDeclaringClass().getName() + "#" + method.getName());
        }
        return new AdviceDescriptor(kind, expression);
    }

    private String resolveExpression(String expression, Map<String, String> namedPointcuts) {
        String trimmed = expression.trim();
        return namedPointcuts.getOrDefault(trimmed, trimmed);
    }

    private record AdviceDescriptor(AdviceKind kind, String expression) {
    }
}
