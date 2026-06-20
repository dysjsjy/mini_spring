package tech.insight.spring.myTest;

import tech.insight.spring.AfterReturning;
import tech.insight.spring.AfterThrowing;
import tech.insight.spring.Before;
import tech.insight.spring.Component;
import tech.insight.spring.Log;
import tech.insight.spring.Pointcut;
import tech.insight.spring.Aspect;
import tech.insight.spring.aop.AopUtils;
import tech.insight.spring.aop.AspectJExpressionPointcut;
import tech.insight.spring.aop.JoinPoint;
import tech.insight.spring.beans.ApplicationContext;
import tech.insight.spring.context.AnnotationApplicationContext;
import tech.insight.spring.sub.AServiceImpl;
import tech.insight.spring.sub.BService;
import tech.insight.spring.sub.LoggingAspect;
import tech.insight.spring.sub.ServiceA;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * 单独测试 mini-spring AOP 相关功能。
 *
 * <p>直接运行本类 main 方法即可。它不启动 Tomcat,只启动普通 ApplicationContext,
 * 用断言验证:
 * <ul>
 *   <li>@Aspect 被扫描并转换成 Advisor</li>
 *   <li>@Log 标记的 serviceA 被 JDK 动态代理</li>
 *   <li>循环依赖提前曝光时拿到的是同一个代理对象</li>
 *   <li>@Around 通知真正执行,且不破坏业务返回值</li>
 *   <li>@Before / @AfterReturning / @AfterThrowing 通知能被真实触发</li>
 *   <li>execution / @within / @annotation 三类切点表达式能匹配</li>
 * </ul>
 */
public class AopFeatureTest {

    public static void main(String[] args) throws Exception {
        ApplicationContext context = null;
        try {
            context = new AnnotationApplicationContext("tech.insight.spring");
            verifyProxyAndAroundAdvice(context);
            verifyBeforeAfterReturningAfterThrowing(context);
            verifyPointcutExpressions();
            System.out.println("[aop-test] all AOP checks passed");
        } finally {
            if (context != null) {
                context.close();
            }
        }
    }

    private static void verifyProxyAndAroundAdvice(ApplicationContext context) {
        Object serviceA = context.getBean("serviceA");
        BService bService = context.getBean(BService.class);
        LoggingAspect loggingAspect = context.getBean(LoggingAspect.class);

        assertTrue(AopUtils.isAopProxy(serviceA), "serviceA 应该是 JDK 动态代理");
        assertTrue(serviceA instanceof ServiceA, "代理对象应该仍然能按 ServiceA 使用");
        assertTrue(bService.getServiceA() == serviceA,
            "循环依赖中 BService 注入的 serviceA 应与最终 getBean 得到的是同一个代理");

        int beforeCount = loggingAspect.getInvocationCount();
        String result = ((ServiceA) serviceA).work();

        assertContains(result, "A.work", "代理调用应保留原业务返回值");
        assertContains(result, "holds B=true", "代理调用后目标对象依赖应已注入");
        assertTrue(loggingAspect.getInvocationCount() == beforeCount + 1,
            "@Around 通知应该在 ServiceA.work 调用时执行一次");
    }

    private static void verifyBeforeAfterReturningAfterThrowing(ApplicationContext context) {
        AdviceTarget adviceTarget = context.getBean(AdviceTarget.class);
        AllAdviceAspect allAdviceAspect = context.getBean(AllAdviceAspect.class);

        assertTrue(AopUtils.isAopProxy(adviceTarget), "AdviceTarget 应该被 @annotation 切点代理");

        int beforeCount = allAdviceAspect.beforeCount;
        int afterReturningCount = allAdviceAspect.afterReturningCount;
        int afterThrowingCount = allAdviceAspect.afterThrowingCount;

        String result = adviceTarget.success("Tom");
        assertTrue("ok-Tom".equals(result), "@AfterReturning 不应改变目标方法返回值");
        assertTrue(allAdviceAspect.beforeCount == beforeCount + 1,
            "@Before 应在正常返回方法执行前触发一次");
        assertTrue(allAdviceAspect.afterReturningCount == afterReturningCount + 1,
            "@AfterReturning 应在正常返回后触发一次");
        assertTrue("ok-Tom".equals(allAdviceAspect.lastReturnValue),
            "@AfterReturning 应能绑定目标方法返回值");
        assertTrue(allAdviceAspect.afterThrowingCount == afterThrowingCount,
            "正常返回不应触发 @AfterThrowing");

        try {
            adviceTarget.fail();
            throw new AssertionError("fail 方法应抛出异常");
        } catch (IllegalStateException expected) {
            assertTrue("boom".equals(expected.getMessage()), "异常消息应保持业务原值");
        }
        assertTrue(allAdviceAspect.beforeCount == beforeCount + 2,
            "@Before 应在异常方法执行前也触发一次");
        assertTrue(allAdviceAspect.afterReturningCount == afterReturningCount + 1,
            "异常返回不应触发 @AfterReturning");
        assertTrue(allAdviceAspect.afterThrowingCount == afterThrowingCount + 1,
            "@AfterThrowing 应在目标方法抛异常后触发一次");
        assertTrue("IllegalStateException".equals(allAdviceAspect.lastExceptionName),
            "@AfterThrowing 应能绑定抛出的异常对象");

        assertTrue(allAdviceAspect.events.contains("before:success"),
            "@Before 应能拿到 JoinPoint 方法名");
        assertTrue(allAdviceAspect.events.contains("afterReturning:ok-Tom"),
            "@AfterReturning 应记录返回值");
        assertTrue(allAdviceAspect.events.contains("afterThrowing:IllegalStateException"),
            "@AfterThrowing 应记录异常类型");
    }

    private static void verifyPointcutExpressions() throws Exception {
        Method interfaceMethod = ServiceA.class.getMethod("work");
        Method targetMethod = AServiceImpl.class.getMethod("work");
        Method measuredMethod = AdviceTargetImpl.class.getMethod("success", String.class);

        AspectJExpressionPointcut executionPointcut =
            new AspectJExpressionPointcut("execution(* tech.insight.spring.sub.ServiceA.*(..))");
        assertTrue(executionPointcut.getMethodMatcher().matches(interfaceMethod, AServiceImpl.class),
            "execution 应能通过接口方法匹配 AServiceImpl.work");

        AspectJExpressionPointcut withinPointcut =
            new AspectJExpressionPointcut("@within(tech.insight.spring.Log)");
        assertTrue(withinPointcut.getMethodMatcher().matches(interfaceMethod, AServiceImpl.class),
            "@within 应能匹配带 @Log 的 AServiceImpl");

        AspectJExpressionPointcut annotationPointcut =
            new AspectJExpressionPointcut("@annotation(tech.insight.spring.Log)");
        assertTrue(!annotationPointcut.getMethodMatcher().matches(targetMethod, AServiceImpl.class),
            "@annotation 只匹配方法注解,不应匹配类上的 @Log");

        AspectJExpressionPointcut measuredAnnotationPointcut =
            new AspectJExpressionPointcut(
                "@annotation(tech.insight.spring.myTest.AopFeatureTest$Measured)");
        assertTrue(measuredAnnotationPointcut.getMethodMatcher().matches(
                measuredMethod, AdviceTargetImpl.class),
            "@annotation 应能匹配方法上的 @Measured");

        assertTrue(AServiceImpl.class.isAnnotationPresent(Log.class),
            "AServiceImpl 应保留 @Log 标记,供 @within 切点匹配");
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    public @interface Measured {
    }

    public interface AdviceTarget {

        String success(String name);

        void fail();
    }

    @Component(name = "aopAdviceTarget")
    public static class AdviceTargetImpl implements AdviceTarget {

        @Override
        @Measured
        public String success(String name) {
            return "ok-" + name;
        }

        @Override
        @Measured
        public void fail() {
            throw new IllegalStateException("boom");
        }
    }

    @Aspect
    public static class AllAdviceAspect {

        private int beforeCount;
        private int afterReturningCount;
        private int afterThrowingCount;
        private String lastReturnValue;
        private String lastExceptionName;
        private final List<String> events = new ArrayList<>();

        @Pointcut("@annotation(tech.insight.spring.myTest.AopFeatureTest$Measured)")
        public void measuredOperation() {
        }

        @Before("measuredOperation()")
        public void before(JoinPoint joinPoint) {
            beforeCount++;
            events.add("before:" + joinPoint.getMethod().getName());
        }

        @AfterReturning("measuredOperation()")
        public void afterReturning(JoinPoint joinPoint, Object returnValue) {
            afterReturningCount++;
            lastReturnValue = String.valueOf(returnValue);
            events.add("afterReturning:" + returnValue);
        }

        @AfterThrowing("measuredOperation()")
        public void afterThrowing(JoinPoint joinPoint, Throwable throwable) {
            afterThrowingCount++;
            lastExceptionName = throwable.getClass().getSimpleName();
            events.add("afterThrowing:" + lastExceptionName);
        }
    }

    private static void assertContains(String actual, String expectedPart, String message) {
        if (actual == null || !actual.contains(expectedPart)) {
            throw new AssertionError(message + " actual=" + actual);
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
