# 04. AOP 与事务核心类

这一组类回答的是：Spring 如何通过代理实现横切逻辑，声明式事务为什么依赖 AOP。

## `AnnotationAwareAspectJAutoProxyCreator`

这是注解 AOP 最核心的自动代理创建器之一，负责识别切面和 advisor，并在 bean 初始化后创建代理。

考核重点：

- 它本质上是一个 BeanPostProcessor。
- 为什么 AOP 代理通常在初始化后生成。
- 循环依赖场景下为什么还需要提前暴露代理引用。
- 为什么自调用不会触发代理。

本项目对应：

- `src/main/java/tech/insight/spring/sub/LogAutoProxyCreator.java`
- `src/main/java/tech/insight/spring/Log.java`

一句话表达：

> AOP 自动代理创建器通过 BPP 机制把符合条件的 bean 替换成代理对象。

## `AbstractAutoProxyCreator`

`AbstractAutoProxyCreator` 是自动代理创建器的基础类，统一处理是否需要代理、创建代理、提前暴露代理等逻辑。

考核重点：

- 如何判断一个 bean 是否需要代理。
- advisor 如何匹配目标类和方法。
- 代理对象如何保持和单例缓存一致。

本项目对应：

- `src/main/java/tech/insight/spring/sub/LogAutoProxyCreator.java`

一句话表达：

> `AbstractAutoProxyCreator` 把“是否代理”和“如何创建代理”封装成容器级后置处理逻辑。

## `Advisor` / `Pointcut` / `Advice`

这三个类是 AOP 的核心模型。

| 类 | 作用 |
| --- | --- |
| `Pointcut` | 判断哪些类、哪些方法需要增强 |
| `Advice` | 真正执行的增强逻辑 |
| `Advisor` | 把 Pointcut 和 Advice 组合起来 |

考核重点：

- 切点负责匹配，通知负责执行。
- 一个代理对象可以挂多个 advisor。
- advisor 顺序会影响执行链顺序。

本项目通过 `@Log` 和动态代理做了简化演示。

一句话表达：

> AOP 不是直接“拦截所有方法”，而是先用 pointcut 匹配，再把 advice 织入调用链。

## `MethodInterceptor` / `ReflectiveMethodInvocation`

`MethodInterceptor` 是方法拦截器，`ReflectiveMethodInvocation` 负责维护拦截器调用链。

考核重点：

- 多个 advice 为什么能组成责任链。
- `proceed()` 为什么代表调用链继续，而不只是调用目标方法。
- 环绕通知为什么能力最强。

一句话表达：

> AOP 方法调用本质上是一个拦截器链，`proceed()` 推动链条向后执行。

## `JdkDynamicAopProxy` / `CglibAopProxy`

这两个类分别代表 JDK 动态代理和 CGLIB 代理路径。

考核重点：

- 有接口时通常可以使用 JDK 动态代理。
- 没有接口或强制 class proxy 时使用 CGLIB。
- final 类、final 方法、private 方法不适合被 CGLIB 正常增强。
- 代理对象类型会影响注入、强转、自调用等行为。

一句话表达：

> Spring AOP 的底层不是魔法，而是在 JDK 代理和 CGLIB 代理之间选择一种运行时代理机制。

## `PlatformTransactionManager`

`PlatformTransactionManager` 是命令式事务管理策略接口，定义获取事务、提交、回滚。

考核重点：

- Spring 事务抽象为什么能屏蔽 JDBC、JPA、JTA 等差异。
- `getTransaction()`、`commit()`、`rollback()` 的主流程。
- `ReactiveTransactionManager` 是响应式事务路径，不要混为一谈。

一句话表达：

> `PlatformTransactionManager` 是事务策略接口，具体实现负责对接底层资源。

## `DataSourceTransactionManager` / `JpaTransactionManager`

这两个是常见事务管理器实现。

考核重点：

- JDBC 场景常用 `DataSourceTransactionManager`。
- JPA 场景常用 `JpaTransactionManager`。
- 事务管理器必须和数据访问技术匹配。

一句话表达：

> 事务抽象统一接口，具体事务管理器绑定具体资源技术。

## `TransactionInterceptor`

`TransactionInterceptor` 是声明式事务的核心拦截器，通常通过 AOP 代理包裹目标方法。

考核重点：

- `@Transactional` 为什么依赖 AOP。
- 事务在方法调用前开启，正常返回后提交，异常时按规则回滚。
- 自调用为什么可能导致事务不生效。
- 非 public 方法、final 方法、代理类型都会影响事务增强。

一句话表达：

> `@Transactional` 的执行核心不是注解本身，而是代理链里的 `TransactionInterceptor`。

## `TransactionAttributeSource`

`TransactionAttributeSource` 负责读取事务元数据，例如传播行为、隔离级别、超时时间、只读标记、回滚规则。

考核重点：

- 事务拦截器如何知道某个方法是否需要事务。
- 方法级注解通常优先于类级注解。
- 回滚规则不是简单的“所有异常都回滚”。

一句话表达：

> `TransactionAttributeSource` 把 `@Transactional` 解析成事务执行规则。

## `TransactionSynchronizationManager`

`TransactionSynchronizationManager` 使用线程上下文绑定事务资源和同步回调。

考核重点：

- 为什么 Spring 事务通常和当前线程绑定。
- 数据库连接如何在同一个事务内复用。
- 异步线程、线程池、跨线程调用为什么容易丢事务上下文。

一句话表达：

> `TransactionSynchronizationManager` 是 Spring 命令式事务的线程上下文核心。

## `TransactionTemplate`

`TransactionTemplate` 是编程式事务工具。

考核重点：

- 适合需要精确控制事务边界的场景。
- 可以避免声明式事务自调用问题。
- 业务代码会显式依赖事务模板，侵入性比声明式事务强。

一句话表达：

> `TransactionTemplate` 用模板回调方式显式包住一段事务逻辑。

## 本节高频问题

1. AOP 自动代理创建器为什么本质上是 BPP？
2. AOP 和循环依赖同时出现时，为什么必须考虑 early proxy？
3. JDK 动态代理和 CGLIB 代理的边界是什么？
4. `@Transactional` 为什么会出现自调用失效？
5. `TransactionSynchronizationManager` 为什么依赖线程上下文？
