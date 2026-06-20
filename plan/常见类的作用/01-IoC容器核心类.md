# 01. IoC 容器核心类

这一组类回答的是：Spring 怎么描述 bean、保存 bean、创建 bean、解决依赖、处理单例和循环依赖。

## `BeanDefinition`

`BeanDefinition` 是 bean 的元数据，不是 bean 实例。它描述一个 bean 应该怎么创建、作用域是什么、是否懒加载、构造参数和属性依赖是什么、是否由工厂方法创建。

考核重点：

- Spring 为什么先注册 `BeanDefinition`，后创建 bean。
- `@Component` 和 `@Bean` 最终都要落到 `BeanDefinition`，但来源不同。
- `scope`、`lazyInit`、`primary`、`factoryBeanName`、`factoryMethodName` 这类信息为什么属于元数据。
- `BeanFactoryPostProcessor` 为什么只能改 `BeanDefinition`，不能处理 bean 实例。

本项目对应：

- `src/main/java/tech/insight/spring/BeanDefinition.java`
- `src/main/java/tech/insight/spring/beans/ClassPathBeanDefinitionScanner.java`
- `src/main/java/tech/insight/spring/beans/ConfigurationClassPostProcessor.java`

一句话表达：

> `BeanDefinition` 是 Spring 创建 bean 前的施工图，容器先收集施工图，再按施工图批量创建对象。

## `BeanFactory`

`BeanFactory` 是 Spring 最底层的 IoC 容器接口，核心能力是按名称或类型获取 bean，并管理 bean 之间的依赖。

考核重点：

- `BeanFactory` 和 `ApplicationContext` 的边界。
- 为什么业务代码通常用 `ApplicationContext`，框架内部大量依赖 `BeanFactory`。
- `getBean()` 触发创建还是只从缓存读取，取决于 bean 当前状态和作用域。

本项目对应：

- `src/main/java/tech/insight/spring/beans/BeanFactory.java`
- `src/main/java/tech/insight/spring/beans/ConfigurableListableBeanFactory.java`

一句话表达：

> `BeanFactory` 是 bean 的工厂和依赖解析中心，`ApplicationContext` 是在它之上加企业级能力的上下文。

## `ConfigurableListableBeanFactory`

`ConfigurableListableBeanFactory` 是真实 Spring 中非常关键的内部接口，组合了可配置、可枚举、可自动装配的 BeanFactory 能力。

考核重点：

- 它不是给普通业务代码直接使用的接口。
- 启动阶段很多扩展点拿到的是这个级别的工厂能力。
- BFPP 通常通过它读取和修改 bean 定义。

本项目对应：

- `src/main/java/tech/insight/spring/beans/ConfigurableListableBeanFactory.java`

一句话表达：

> `ConfigurableListableBeanFactory` 是 Spring 启动内部使用的增强版 BeanFactory 视图。

## `DefaultListableBeanFactory`

`DefaultListableBeanFactory` 是 Spring 默认的核心 BeanFactory 实现。它通常同时承担 BeanDefinition 注册、按类型查找、依赖解析、单例预实例化等职责。

考核重点：

- `registerBeanDefinition()`：元数据进入容器。
- `getBean()` / `doGetBean()`：获取或创建 bean。
- `preInstantiateSingletons()`：启动阶段批量创建非懒加载单例。
- `resolveDependency()`：处理 `@Autowired`、多候选 bean、`@Primary`、`@Qualifier`。
- 它为什么是理解 IoC 源码的主战场。

本项目对应：

- `src/main/java/tech/insight/spring/beans/DefaultListableBeanFactory.java`

一句话表达：

> `DefaultListableBeanFactory` 是 Spring IoC 的执行引擎，绝大部分 bean 注册、查找、创建、注入都能追到这里。

## `DefaultSingletonBeanRegistry`

`DefaultSingletonBeanRegistry` 管理单例缓存，也是循环依赖和三级缓存的核心。

考核重点：

- 一级缓存：完整单例对象。
- 二级缓存：提前暴露的早期对象。
- 三级缓存：`ObjectFactory`，用于延迟生成早期引用。
- 为什么三级缓存和 AOP 代理必须一起讲。
- 为什么提前暴露的对象必须和最终放入单例池的对象一致。

本项目对应：

- `src/main/java/tech/insight/spring/beans/DefaultSingletonBeanRegistry.java`
- `src/main/java/tech/insight/spring/beans/ObjectFactory.java`
- `src/main/java/tech/insight/spring/sub/LogAutoProxyCreator.java`

一句话表达：

> 三级缓存的关键不是缓存数量，而是给循环依赖场景下的 AOP 代理提前暴露留一个可控插入点。

## `SingletonBeanRegistry`

`SingletonBeanRegistry` 抽象的是单例对象注册和查询能力。

考核重点：

- BeanDefinition 注册和 singleton 对象注册不是一回事。
- 单例池中保存的是已经创建好的对象。
- 手动注册 singleton 时要考虑生命周期回调是否完整。

本项目对应：

- `src/main/java/tech/insight/spring/beans/SingletonBeanRegistry.java`
- `src/main/java/tech/insight/spring/beans/DefaultSingletonBeanRegistry.java`

一句话表达：

> `SingletonBeanRegistry` 管的是已经创建好的单例对象，不是 bean 创建图纸。

## `FactoryBean`

`FactoryBean` 是“生产对象的 bean”。普通 bean 暴露自己，`FactoryBean` 暴露 `getObject()` 返回的对象。

考核重点：

- `BeanFactory` 是容器，`FactoryBean` 是容器里的一个特殊 bean，二者不是一类东西。
- `&beanName` 获取工厂本身，`beanName` 获取工厂生产的对象。
- MyBatis 的 `SqlSessionFactoryBean`、AOP 的 `ProxyFactoryBean` 都体现了这种间接创建思想。

本项目当前没有完整实现，可作为后续扩展点。

一句话表达：

> `FactoryBean` 用于把复杂对象创建逻辑封装成一个 bean，让容器管理工厂，但对外暴露工厂生产物。

## `ObjectFactory` / `ObjectProvider`

`ObjectFactory` 是延迟获取对象的函数式入口，`ObjectProvider` 是 Spring 对延迟查找、可选依赖、多候选处理的增强。

考核重点：

- 为什么三级缓存里放 `ObjectFactory`，不是直接放对象。
- 如何用 `ObjectProvider` 解决可选依赖、懒加载依赖、避免过早初始化。
- `ObjectProvider<T>` 和直接注入 `T` 的生命周期差异。

本项目对应：

- `src/main/java/tech/insight/spring/beans/ObjectFactory.java`

一句话表达：

> `ObjectFactory` / `ObjectProvider` 把“现在就拿对象”变成“需要时再解析对象”。

## `DependencyDescriptor`

`DependencyDescriptor` 描述一个依赖注入点，例如字段、方法参数、构造器参数。

考核重点：

- 为什么依赖解析不能只看类型。
- 注入点还包含是否必需、注解、泛型、字段名、参数名等信息。
- 多候选 bean 决议需要依赖这些上下文信息。

本项目未单独抽象该类，相关逻辑集中在 `DefaultListableBeanFactory`。

一句话表达：

> `DependencyDescriptor` 是依赖注入点的上下文快照，BeanFactory 根据它决定注入谁。

## 本节高频问题

1. `BeanDefinition` 在什么时候生成？什么时候被消费？
2. `BeanFactory` 和 `ApplicationContext` 的区别是什么？
3. `DefaultListableBeanFactory` 在 IoC 中承担了哪些核心职责？
4. Spring 三级缓存为什么要放 `ObjectFactory`？
5. `@Autowired` 多候选时，Spring 如何决议注入哪个 bean？
