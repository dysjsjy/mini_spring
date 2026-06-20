package tech.insight.spring.aop;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * 把一个切面方法适配为 MethodInterceptor。
 *
 * @author mini-spring
 **/
public class AspectJAdviceMethodInterceptor implements MethodInterceptor {

    private static final Object NO_RETURNING = new Object();

    private final Object aspectBean;
    private final Method adviceMethod;
    private final AdviceKind adviceKind;

    public AspectJAdviceMethodInterceptor(Object aspectBean,
                                          Method adviceMethod,
                                          AdviceKind adviceKind) {
        this.aspectBean = aspectBean;
        this.adviceMethod = adviceMethod;
        this.adviceMethod.setAccessible(true);
        this.adviceKind = adviceKind;
    }

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        return switch (adviceKind) {
            case AROUND -> invokeAdviceMethod(invocation, NO_RETURNING, null);
            case BEFORE -> {
                invokeAdviceMethod(invocation, NO_RETURNING, null);
                yield invocation.proceed();
            }
            case AFTER_RETURNING -> {
                Object result = invocation.proceed();
                invokeAdviceMethod(invocation, result, null);
                yield result;
            }
            case AFTER_THROWING -> {
                try {
                    yield invocation.proceed();
                } catch (Throwable ex) {
                    invokeAdviceMethod(invocation, NO_RETURNING, ex);
                    throw ex;
                }
            }
        };
    }

    private Object invokeAdviceMethod(MethodInvocation invocation,
                                      Object returning,
                                      Throwable throwable) throws Throwable {
        Object[] args = resolveAdviceArguments(invocation, returning, throwable);
        try {
            return adviceMethod.invoke(aspectBean, args);
        } catch (InvocationTargetException e) {
            throw e.getTargetException();
        }
    }

    private Object[] resolveAdviceArguments(MethodInvocation invocation,
                                            Object returning,
                                            Throwable throwable) {
        Class<?>[] parameterTypes = adviceMethod.getParameterTypes();
        Object[] args = new Object[parameterTypes.length];
        for (int i = 0; i < parameterTypes.length; i++) {
            args[i] = resolveAdviceArgument(parameterTypes[i], invocation, returning, throwable);
        }
        return args;
    }

    private Object resolveAdviceArgument(Class<?> parameterType,
                                         MethodInvocation invocation,
                                         Object returning,
                                         Throwable throwable) {
        if (ProceedingJoinPoint.class.isAssignableFrom(parameterType)) {
            return new MethodProceedingJoinPoint(invocation);
        }
        if (JoinPoint.class.isAssignableFrom(parameterType)) {
            return new MethodProceedingJoinPoint(invocation);
        }
        if (Method.class.isAssignableFrom(parameterType)) {
            return invocation.getMethod();
        }
        if (Object[].class.isAssignableFrom(parameterType)) {
            return invocation.getArguments();
        }
        if (throwable != null && parameterType.isAssignableFrom(throwable.getClass())) {
            return throwable;
        }
        if (returning != NO_RETURNING && isAssignableValue(parameterType, returning)) {
            return returning;
        }
        if (parameterType.isInstance(invocation.getThis())) {
            return invocation.getThis();
        }
        throw new IllegalArgumentException("无法绑定切面方法参数: "
            + adviceMethod.getDeclaringClass().getName() + "#" + adviceMethod.getName()
            + " 参数类型 " + parameterType.getName());
    }

    private boolean isAssignableValue(Class<?> parameterType, Object value) {
        if (value == null) {
            return !parameterType.isPrimitive();
        }
        if (parameterType.isPrimitive()) {
            return primitiveWrapper(parameterType).isInstance(value);
        }
        return parameterType.isInstance(value);
    }

    private Class<?> primitiveWrapper(Class<?> primitiveType) {
        if (primitiveType == int.class) {
            return Integer.class;
        }
        if (primitiveType == long.class) {
            return Long.class;
        }
        if (primitiveType == boolean.class) {
            return Boolean.class;
        }
        if (primitiveType == double.class) {
            return Double.class;
        }
        if (primitiveType == float.class) {
            return Float.class;
        }
        if (primitiveType == short.class) {
            return Short.class;
        }
        if (primitiveType == byte.class) {
            return Byte.class;
        }
        if (primitiveType == char.class) {
            return Character.class;
        }
        return Void.class;
    }
}
