# AOP 改造计划总览

## 目标

把当前只能按 `@Log` 做固定日志代理的演示代码，升级为接近 Spring AOP 的学习型实现。学习者读完代码后，应能说明 Spring AOP 的核心链路：

1. `@Aspect` 声明切面。
2. `@Pointcut` 声明切点表达式。
3. `@Around`、`@Before`、`@AfterReturning`、`@AfterThrowing` 声明通知。
4. 容器在 Bean 生命周期后期通过 `BeanPostProcessor` 生成代理。
5. 循环依赖场景下通过三级缓存的 `getEarlyBeanReference` 提前暴露同一个代理。
6. JDK 动态代理基于接口，类代理需要 CGLIB/ByteBuddy，本项目暂不引入。

## 文件拆分

- `01-aop概念模型.md`: 解释 Advisor、Pointcut、MethodInterceptor、MethodInvocation 的职责。
- `02-生命周期接入.md`: 解释自动代理创建器如何接入 Bean 生命周期和三级缓存。
- `03-注解与切点表达式.md`: 解释本项目支持的注解和表达式子集。
- `04-示例与验收.md`: 给出示例、手工/自动验收步骤和具体通过标准。

## 总体验收标准

1. 项目存在 `tech.insight.spring.aop` 包，包含代理工厂、切点匹配、通知链和自动代理创建器。
2. 根包存在 `@Aspect`、`@Pointcut`、`@Around`、`@Before`、`@AfterReturning`、`@AfterThrowing` 注解。
3. `AnnotationApplicationContext` 与 `AnnotationServletWebApplicationContext` 会注册内置 AOP 自动代理创建器。
4. `AServiceImpl` 上的 `@Log` 不再由固定的 `LogAutoProxyCreator` 处理，而是由一个真实切面方法处理。
5. 循环依赖中，`BService` 注入的 `ServiceA` 与 `context.getBean("serviceA")` 得到的是同一个 JDK 代理。
6. `mvn test` 编译通过；运行 `PlanCompletionSmoke` 时，AOP、生命周期、i18n、MVC 端点均通过。
