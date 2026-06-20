package tech.insight.spring.aop;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * AOP 内部工具。
 *
 * @author mini-spring
 **/
public final class AopUtils {

    private AopUtils() {
    }

    public static Method getMostSpecificMethod(Method method, Class<?> targetClass) {
        if (targetClass == null) {
            return method;
        }
        try {
            return targetClass.getMethod(method.getName(), method.getParameterTypes());
        } catch (NoSuchMethodException ignored) {
            try {
                Method declared = targetClass.getDeclaredMethod(method.getName(), method.getParameterTypes());
                declared.setAccessible(true);
                return declared;
            } catch (NoSuchMethodException ignoredAgain) {
                return method;
            }
        }
    }

    public static Class<?>[] getAllInterfaces(Class<?> targetClass) {
        Set<Class<?>> interfaces = new LinkedHashSet<>();
        Class<?> current = targetClass;
        while (current != null) {
            collectInterfaces(current, interfaces);
            current = current.getSuperclass();
        }
        return interfaces.toArray(new Class<?>[0]);
    }

    public static boolean hasUserInterfaces(Class<?> targetClass) {
        return getAllInterfaces(targetClass).length > 0;
    }

    public static boolean isAopProxy(Object candidate) {
        return candidate != null && Proxy.isProxyClass(candidate.getClass());
    }

    private static void collectInterfaces(Class<?> type, Set<Class<?>> interfaces) {
        for (Class<?> ifc : type.getInterfaces()) {
            if (interfaces.add(ifc)) {
                collectInterfaces(ifc, interfaces);
            }
        }
    }
}
