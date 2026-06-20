# 06. Spring Boot 与测试核心类

这一组类回答的是：Boot 如何编排 Spring 启动、自动配置如何导入，测试如何控制上下文范围。

## `SpringApplication`

`SpringApplication` 是 Spring Boot 应用启动入口，组织环境准备、上下文创建、刷新、runner 执行等流程。

考核重点：

- `SpringApplication.run()` 和 `ApplicationContext.refresh()` 的关系。
- Boot 不是替代 Spring，而是先准备环境和自动配置，再启动 Spring 容器。
- Banner、监听器、初始化器、失败分析、runner 都在启动链路里。

一句话表达：

> `SpringApplication` 是 Boot 启动编排器，真正创建 bean 仍然要落到 Spring 容器。

## `ApplicationContextInitializer`

它在上下文刷新前回调，可以修改上下文配置。

考核重点：

- 发生在 `refresh()` 之前。
- 适合注册额外属性源、修改环境、添加初始化配置。
- 和 `BeanFactoryPostProcessor` 的阶段不同。

一句话表达：

> `ApplicationContextInitializer` 是 refresh 前的上下文初始化钩子。

## `EnvironmentPostProcessor`

它在 Boot 环境准备阶段处理 Environment。

考核重点：

- 发生得比大部分 bean 创建更早。
- 常用于自定义配置源、解密配置、远程配置接入。
- 不能依赖普通业务 bean。

一句话表达：

> `EnvironmentPostProcessor` 是 Boot 外部化配置进入 Environment 的早期扩展点。

## `AutoConfigurationImportSelector`

它负责导入自动配置候选类，是 Boot 自动配置的关键入口之一。

考核重点：

- 自动配置不是扫描出来的普通组件。
- Boot 通过约定文件加载候选自动配置类，再结合条件注解决定是否生效。
- 自动配置类最终仍然是配置类，最终仍然注册 BeanDefinition。

一句话表达：

> `AutoConfigurationImportSelector` 把 classpath 上的自动配置候选导入 Spring 配置体系。

## `Condition` / `ConditionEvaluator`

条件体系决定某个配置类或 bean 方法是否生效。

考核重点：

- `@ConditionalOnClass`：类路径存在才生效。
- `@ConditionalOnMissingBean`：容器没有用户自定义 bean 才生效。
- 条件判断依赖 Environment、BeanFactory、ClassLoader 等上下文。
- 自动配置“非侵入”的关键是条件装配。

一句话表达：

> 条件体系让 Boot 能根据依赖、配置、已有 bean 自动决定装配什么。

## `Binder` / `ConfigurationProperties`

`Binder` 负责把外部配置批量绑定到 Java 对象，`@ConfigurationProperties` 声明配置对象。

考核重点：

- 批量配置绑定比零散 `@Value` 更适合复杂配置。
- 需要类型转换、松散绑定、校验。
- 生产项目里配置类通常应可测试、可校验、可文档化。

一句话表达：

> `Binder` 把 Environment 中的配置树绑定成类型安全的 Java 配置对象。

## `ApplicationRunner` / `CommandLineRunner`

这两个接口在容器启动完成后执行。

考核重点：

- 它们发生在 ApplicationContext refresh 之后。
- 适合启动后校验、预热、一次性任务。
- 不适合放长时间阻塞逻辑，否则会拖慢启动完成。

一句话表达：

> Runner 是 Boot 应用启动完成后的业务级回调。

## `JdbcTemplate`

`JdbcTemplate` 封装 JDBC 样板代码。

考核重点：

- 它管理连接获取、Statement 创建、结果映射、异常转换、资源关闭。
- 它不替你设计 SQL，也不替你管理复杂领域模型。
- 和事务管理器协作时，连接通常绑定到当前线程事务上下文。

一句话表达：

> `JdbcTemplate` 把重复 JDBC 基础设施代码收掉，让业务只关注 SQL 和映射。

## `DataSource`

`DataSource` 是数据库连接来源。

考核重点：

- 连接池本质上也是 DataSource 实现。
- 事务管理器、JdbcTemplate、ORM 都依赖 DataSource。
- 多数据源问题首先要看 DataSource、事务管理器、路由策略是否匹配。

一句话表达：

> `DataSource` 是数据库连接入口，事务和数据访问都围绕它展开。

## `PersistenceExceptionTranslator`

它把底层持久化异常转换成 Spring 统一的数据访问异常。

考核重点：

- Spring 为什么有 `DataAccessException` 体系。
- DAO 层不应该到处依赖不同厂商的异常类型。
- `@Repository` 在真实 Spring 中也和异常转换有关。

一句话表达：

> 异常翻译器把不同数据访问技术的异常统一成 Spring 的异常抽象。

## `SpringExtension`

`SpringExtension` 是 JUnit 5 和 Spring TestContext 的集成入口。

考核重点：

- 测试上下文如何创建和缓存。
- 为什么 `@SpringBootTest` 慢。
- 什么时候用切片测试而不是完整上下文。

一句话表达：

> `SpringExtension` 把 JUnit 测试生命周期接入 Spring 测试上下文。

## `MockMvc`

`MockMvc` 用于不启动真实 Servlet 容器测试 Spring MVC。

考核重点：

- 适合 controller 层测试。
- 能验证路由、参数绑定、状态码、响应体、异常处理。
- 与真实端到端 HTTP 测试边界不同。

一句话表达：

> `MockMvc` 是 MVC 层的轻量请求模拟器。

## `ApplicationContextRunner`

`ApplicationContextRunner` 常用于测试 Boot 自动配置。

考核重点：

- 可以构造极小上下文验证某个自动配置是否生效。
- 适合 starter 和 auto-configuration 测试。
- 比完整 `@SpringBootTest` 更聚焦。

一句话表达：

> `ApplicationContextRunner` 是测试自动配置条件和 bean 装配结果的利器。

## 本节高频问题

1. `SpringApplication.run()` 和 `ApplicationContext.refresh()` 的关系是什么？
2. Boot 自动配置为什么说是非侵入式的？
3. `EnvironmentPostProcessor` 和 `ApplicationContextInitializer` 阶段有什么不同？
4. `@ConfigurationProperties` 为什么比大量 `@Value` 更适合复杂配置？
5. 为什么测试自动配置更适合用 `ApplicationContextRunner`？
