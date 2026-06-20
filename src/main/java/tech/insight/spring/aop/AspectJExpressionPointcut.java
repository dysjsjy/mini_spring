package tech.insight.spring.aop;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 学习型 AspectJ 表达式切点。
 *
 * <p>支持的表达式子集:
 * <ul>
 *   <li>{@code execution(* tech.insight.spring.sub.ServiceA.*(..))}</li>
 *   <li>{@code @within(tech.insight.spring.Log)}</li>
 *   <li>{@code @annotation(fully.qualified.AnnotationName)}</li>
 * </ul>
 *
 * @author mini-spring
 **/
public class AspectJExpressionPointcut implements MethodPointcut, MethodMatcher {

    private enum Kind {
        EXECUTION,
        ANNOTATION,
        WITHIN
    }

    private final String expression;
    private final Kind kind;
    private String classPattern;
    private String methodPattern;
    private String paramsPattern;
    private Class<? extends Annotation> annotationType;

    public AspectJExpressionPointcut(String expression) {
        this.expression = expression.trim();
        if (this.expression.startsWith("execution(")) {
            this.kind = Kind.EXECUTION;
            parseExecution(extractBody(this.expression, "execution("));
        } else if (this.expression.startsWith("@annotation(")) {
            this.kind = Kind.ANNOTATION;
            this.annotationType = resolveAnnotation(extractBody(this.expression, "@annotation("));
        } else if (this.expression.startsWith("@within(")) {
            this.kind = Kind.WITHIN;
            this.annotationType = resolveAnnotation(extractBody(this.expression, "@within("));
        } else {
            throw new IllegalArgumentException("不支持的 AOP 切点表达式: " + expression);
        }
    }

    @Override
    public MethodMatcher getMethodMatcher() {
        return this;
    }

    @Override
    public boolean matches(Method method, Class<?> targetClass) {
        return switch (kind) {
            case EXECUTION -> matchesExecution(method, targetClass);
            case ANNOTATION -> matchesMethodAnnotation(method, targetClass);
            case WITHIN -> matchesWithinAnnotation(method, targetClass);
        };
    }

    private void parseExecution(String body) {
        String[] tokens = body.trim().split("\\s+");
        if (tokens.length == 0) {
            throw new IllegalArgumentException("execution 表达式为空: " + expression);
        }
        String signaturePattern = tokens[tokens.length - 1];
        int paramsStart = signaturePattern.indexOf('(');
        int paramsEnd = signaturePattern.lastIndexOf(')');
        if (paramsStart < 0 || paramsEnd < paramsStart) {
            throw new IllegalArgumentException("execution 表达式缺少参数列表: " + expression);
        }
        this.paramsPattern = signaturePattern.substring(paramsStart + 1, paramsEnd).trim();
        String qualifiedMethodPattern = signaturePattern.substring(0, paramsStart);
        int lastDot = qualifiedMethodPattern.lastIndexOf('.');
        if (lastDot < 0) {
            this.classPattern = "*";
            this.methodPattern = qualifiedMethodPattern;
        } else {
            this.classPattern = qualifiedMethodPattern.substring(0, lastDot);
            this.methodPattern = qualifiedMethodPattern.substring(lastDot + 1);
        }
        if (this.methodPattern.isEmpty()) {
            throw new IllegalArgumentException("execution 表达式缺少方法名: " + expression);
        }
    }

    private boolean matchesExecution(Method method, Class<?> targetClass) {
        Method specificMethod = AopUtils.getMostSpecificMethod(method, targetClass);
        return matchesClass(method, specificMethod, targetClass)
            && simpleMatch(methodPattern, method.getName())
            && matchesParams(specificMethod);
    }

    private boolean matchesClass(Method method, Method specificMethod, Class<?> targetClass) {
        for (String candidate : classCandidates(method, specificMethod, targetClass)) {
            if (simpleMatch(classPattern, candidate)) {
                return true;
            }
        }
        return false;
    }

    private List<String> classCandidates(Method method, Method specificMethod, Class<?> targetClass) {
        List<String> candidates = new ArrayList<>();
        if (targetClass != null) {
            candidates.add(targetClass.getName());
            for (Class<?> ifc : AopUtils.getAllInterfaces(targetClass)) {
                candidates.add(ifc.getName());
            }
        }
        candidates.add(method.getDeclaringClass().getName());
        candidates.add(specificMethod.getDeclaringClass().getName());
        return candidates;
    }

    private boolean matchesParams(Method method) {
        if ("..".equals(paramsPattern)) {
            return true;
        }
        Class<?>[] parameterTypes = method.getParameterTypes();
        if (paramsPattern.isEmpty()) {
            return parameterTypes.length == 0;
        }
        String[] parts = paramsPattern.split(",");
        if (parts.length != parameterTypes.length) {
            return false;
        }
        for (int i = 0; i < parts.length; i++) {
            String pattern = parts[i].trim();
            if (!simpleMatch(pattern, parameterTypes[i].getName())
                    && !simpleMatch(pattern, parameterTypes[i].getSimpleName())) {
                return false;
            }
        }
        return true;
    }

    private boolean matchesMethodAnnotation(Method method, Class<?> targetClass) {
        Method specificMethod = AopUtils.getMostSpecificMethod(method, targetClass);
        return method.isAnnotationPresent(annotationType)
            || specificMethod.isAnnotationPresent(annotationType);
    }

    private boolean matchesWithinAnnotation(Method method, Class<?> targetClass) {
        if (targetClass != null && targetClass.isAnnotationPresent(annotationType)) {
            return true;
        }
        if (method.getDeclaringClass().isAnnotationPresent(annotationType)) {
            return true;
        }
        if (targetClass != null) {
            for (Class<?> ifc : AopUtils.getAllInterfaces(targetClass)) {
                if (ifc.isAnnotationPresent(annotationType)) {
                    return true;
                }
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private Class<? extends Annotation> resolveAnnotation(String className) {
        try {
            Class<?> type = Class.forName(className.trim());
            if (!Annotation.class.isAssignableFrom(type)) {
                throw new IllegalArgumentException(className + " 不是注解类型");
            }
            return (Class<? extends Annotation>) type;
        } catch (ClassNotFoundException e) {
            throw new IllegalArgumentException("找不到注解类型: " + className, e);
        }
    }

    private String extractBody(String expression, String prefix) {
        if (!expression.endsWith(")")) {
            throw new IllegalArgumentException("切点表达式缺少右括号: " + expression);
        }
        return expression.substring(prefix.length(), expression.length() - 1).trim();
    }

    private boolean simpleMatch(String pattern, String value) {
        if ("*".equals(pattern)) {
            return true;
        }
        StringBuilder regex = new StringBuilder();
        for (int i = 0; i < pattern.length(); i++) {
            char ch = pattern.charAt(i);
            if (ch == '*') {
                regex.append(".*");
            } else {
                regex.append(Pattern.quote(String.valueOf(ch)));
            }
        }
        return Pattern.matches(regex.toString(), value);
    }
}
