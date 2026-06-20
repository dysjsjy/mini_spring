# 01 AOP 概念模型

## 改造步骤

1. 新增 `Advisor`，把“切点”和“通知拦截器”组合成一个可执行规则。
2. 新增 `MethodPointcut` 与 `MethodMatcher`，负责回答“某个方法是否应该被增强”。
3. 新增 `MethodInterceptor`，统一表达所有通知类型，形成拦截器链。
4. 新增 `MethodInvocation` 与 `ReflectiveMethodInvocation`，保存目标对象、方法、参数和当前执行到第几个拦截器。
5. 新增 `ProceedingJoinPoint`，让 `@Around` 方法可以主动调用 `proceed()`。

## 对应 Spring 知识点

- Spring AOP 的运行时核心不是直接反射调用切面方法，而是把切面方法适配成 `Advisor`。
- `Advisor = Pointcut + Advice`，其中 Advice 在运行时通常被适配为 `MethodInterceptor`。
- 多个通知不是散落执行，而是组成责任链；`proceed()` 会推动链条继续执行，最终调用目标方法。
- `@Around` 的能力最大，因为它可以决定是否调用目标方法、调用几次、是否替换返回值。

## 验收标准

1. `Advisor` 能返回切点、拦截器和排序值。
2. `ReflectiveMethodInvocation.proceed()` 能按顺序执行多个 `MethodInterceptor`。
3. 拦截器链全部执行完后，能调用目标对象的最具体方法，而不是只调用接口方法。
4. `ProceedingJoinPoint.proceed()` 能继续执行后续通知和目标方法。
