# Spring 高级 Java 开发必须掌握的常见类与接口

> 这里把接口、抽象类、实现类统一称为“类”。目标不是背 API，而是能在考核中把 Spring 的启动、IoC、生命周期、AOP、事务、MVC、Boot 自动配置讲成一条完整链路。

## 文档结构

| 文件 | 内容 |
| --- | --- |
| [学习指南.md](./学习指南.md) | 核心问题、阅读顺序、学习方法和自测方式 |
| [01-IoC容器核心类.md](./01-IoC容器核心类.md) | `BeanDefinition`、`BeanFactory`、`DefaultListableBeanFactory`、三级缓存、依赖解析 |
| [02-启动流程与后置处理器.md](./02-启动流程与后置处理器.md) | `ApplicationContext`、`refresh()`、扫描器、配置类解析、BFPP、BPP |
| [03-环境生命周期与事件.md](./03-环境生命周期与事件.md) | `Environment`、`PropertySource`、`Aware`、生命周期、事件、国际化 |
| [04-AOP与事务核心类.md](./04-AOP与事务核心类.md) | 自动代理、AOP 模型、事务拦截器、事务上下文 |
| [05-SpringMVC核心类.md](./05-SpringMVC核心类.md) | `DispatcherServlet`、HandlerMapping、HandlerAdapter、参数解析、返回值处理 |
| [06-SpringBoot与测试核心类.md](./06-SpringBoot与测试核心类.md) | `SpringApplication`、自动配置、条件装配、配置绑定、测试工具 |
| [07-完整链路与自测.md](./07-完整链路与自测.md) | 启动链路、bean 创建链路、MVC 链路、事务链路、自测题 |

## 0. 先给结论

如果按高级 Java 后端面试或大厂内部考核的标准看，Spring 类可以分三档。

| 档位 | 要求 | 代表类 |
| --- | --- | --- |
| S 级 | 必须能源码级讲清职责、调用时机、扩展点、常见坑 | `BeanDefinition`、`BeanFactory`、`DefaultListableBeanFactory`、`DefaultSingletonBeanRegistry`、`ApplicationContext`、`AbstractApplicationContext`、`BeanFactoryPostProcessor`、`BeanPostProcessor`、`ConfigurationClassPostProcessor`、`DispatcherServlet`、`AnnotationAwareAspectJAutoProxyCreator`、`TransactionInterceptor` |
| A 级 | 必须能结合业务和生产问题讲清作用 | `FactoryBean`、`ObjectFactory`、`ObjectProvider`、`Environment`、`PropertySource`、`ApplicationEventMulticaster`、`HandlerMapping`、`HandlerAdapter`、`HandlerExceptionResolver`、`PlatformTransactionManager`、`TransactionSynchronizationManager`、`SpringApplication`、`AutoConfigurationImportSelector` |
| B 级 | 方向相关时必须掌握，平时至少知道边界 | `ResourceLoader`、`MessageSource`、`Lifecycle`、`SmartLifecycle`、`DataBinder`、`ConversionService`、`HttpMessageConverter`、`MockMvc`、`ApplicationContextRunner` |

真正优秀的回答不应该停在“这个类是干什么的”，而要能回答 4 个问题：

1. 它在 Spring 哪个阶段出现。
2. 它解决了什么架构问题。
3. 它和前后相邻类怎么协作。
4. 出问题时应该从哪个类切入排查。

## 推荐阅读顺序

1. 先读 [01-IoC容器核心类.md](./01-IoC容器核心类.md)，建立 bean 元数据、容器、单例池和依赖解析的基础。
2. 再读 [02-启动流程与后置处理器.md](./02-启动流程与后置处理器.md)，把这些基础放回 `refresh()` 时间线。
3. 接着读 [03-环境生命周期与事件.md](./03-环境生命周期与事件.md)，理解 `ApplicationContext` 相比 `BeanFactory` 多出来的应用级能力。
4. 然后按方向读 [04-AOP与事务核心类.md](./04-AOP与事务核心类.md)、[05-SpringMVC核心类.md](./05-SpringMVC核心类.md)、[06-SpringBoot与测试核心类.md](./06-SpringBoot与测试核心类.md)。
5. 最后用 [07-完整链路与自测.md](./07-完整链路与自测.md) 检查是否能把类串成完整流程。

## Google 级高级 Java 回答标准

这里的“Google 级”不要理解为 Google 面试一定会逐个问这些 Spring 类。更准确地说，高级 Java 工程师应该能用这些类证明自己理解框架设计，而不是只会用注解。

合格回答：

- 能说出类的基本作用。
- 能说出它在哪个阶段被调用。
- 能说出它解决了什么问题。

高级回答：

- 能把它和上下游类串起来。
- 能说出设计权衡，例如模板方法、策略、责任链、代理、观察者。
- 能解释常见生产问题从哪个类排查。

优秀回答：

- 能用简化代码或本项目 `mini_spring` 复现核心机制。
- 能比较真实 Spring 和简化实现的差异。
- 能指出哪些功能应该做成扩展点，哪些不应该暴露给业务。

## 本项目优先阅读清单

| 顺序 | 本项目类 | 对应真实 Spring 概念 |
| --- | --- | --- |
| 1 | `Main` | 应用启动入口 |
| 2 | `AbstractApplicationContext` | `refresh()` 启动模板 |
| 3 | `AnnotationApplicationContext` / `AnnotationServletWebApplicationContext` | 注解上下文 / Web 上下文 |
| 4 | `BeanDefinition` | bean 元数据 |
| 5 | `ClassPathBeanDefinitionScanner` | classpath 扫描 |
| 6 | `ConfigurationClassPostProcessor` | 配置类和 `@Bean` 解析 |
| 7 | `DefaultListableBeanFactory` | bean 创建、依赖解析、单例预实例化 |
| 8 | `DefaultSingletonBeanRegistry` | 单例池、三级缓存 |
| 9 | `BeanFactoryPostProcessor` / `BeanPostProcessor` | 容器扩展点 |
| 10 | `ApplicationContextAwareProcessor` | Aware 回调 |
| 11 | `LogAutoProxyCreator` | AOP 自动代理 |
| 12 | `ApplicationEventMulticaster` / `SimpleApplicationEventMulticaster` | 事件广播 |
| 13 | `DefaultLifecycleProcessor` / `SmartLifecycle` | 生命周期启动停止 |
| 14 | `DispatcherServlet` / `WebHandler` | MVC 请求分发 |

## 官方资料入口

截至 2026-06-20，官方当前文档显示 Spring Framework 当前稳定线包含 7.0.x 和 6.2.x，Spring Boot 当前稳定线包含 4.1.x、4.0.x、3.5.x、3.4.x。工作中如果使用 Spring 6 / Boot 3，这些核心类和设计主线仍然一致。

- Spring Framework Reference: https://docs.spring.io/spring-framework/reference/index.html
- Spring IoC Container: https://docs.spring.io/spring-framework/reference/core/beans.html
- `ApplicationContext` Javadoc: https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/context/ApplicationContext.html
- Spring MVC Servlet Stack: https://docs.spring.io/spring-framework/reference/web/webmvc.html
- Spring Transaction Reference: https://docs.spring.io/spring-framework/reference/data-access/transaction.html
- Spring Boot Reference: https://docs.spring.io/spring-boot/reference/index.html
- Spring Boot Auto-configuration: https://docs.spring.io/spring-boot/reference/using/auto-configuration.html
- Creating Auto-configuration: https://docs.spring.io/spring-boot/reference/features/developing-auto-configuration.html
