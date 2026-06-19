# bean 启动流程与生命周期 —— 二期对齐计划

> 一期(见 `../spring生命周期/startup-refactor-plan.md`)已经把"构造器一把梭"
> 重构成了 `refresh()` 12 步模板,并补齐了三级缓存、完整生命周期、事件机制、
> 内嵌 Tomcat、优雅关闭。**骨架已经立住了。**
>
> 这一期的目标不是再搭骨架,而是**把每一步里"为了能跑而偷的懒"补成真 Spring
> 的做法**,让你在讲启动流程时,不仅能说出 12 步的名字,还能说清每一步内部
> 真正发生了什么(Aware 怎么注入、BFPP 怎么排序、@Bean 怎么解析、AOP 代理在
> 哪一步织入)。
>
> 原则不变:小步快跑、命名贴源码、不引真 Spring 依赖、每阶段回归三个接口。

---

## 现状诊断:一期做完后,和真 Spring 还差在哪

读现有代码(`AbstractApplicationContext` / `DefaultListableBeanFactory` /
`ClassPathBeanDefinitionScanner` / `BeanDefinition`),逐步对照真 Spring,
发现 7 类差距。下表按"面试杀伤力 × 改造性价比"排序:

| # | 真 Spring 的做法 | mini_spring 现状 | 差在哪(面试会被追问) |
|---|---|---|---|
| A | `prepareBeanFactory` 注册 `ApplicationContextAwareProcessor`,**Aware 回调由 BPP 完成** | `initializeBean` 里硬编码 `if (bean instanceof XxxAware)` | "Aware 是怎么被调用的?"——真 Spring 是用 BPP,不是 if-else |
| B | `Environment` / `PropertySource` / `@Value` / 占位符 `${}` | 完全没有,`prepareRefresh` 只记了启动时间 | "配置怎么加载?`@Value` 原理?占位符谁替换的?" |
| C | `@Configuration` + `@Bean` 方法,由 `ConfigurationClassPostProcessor` 解析 | 只认 `@Component` 扫描 | "@Bean 和 @Component 区别?配置类怎么生效?" |
| D | `@Scope`/`@Lazy`/`@Primary`/`@Qualifier` 注解解析;构造器/setter 注入 | `BeanDefinition` 有 scope/lazy **字段但扫描器从不赋值**;只有字段注入、按类型 | "prototype 怎么配?一个类型多个 bean 怎么选?" |
| E | BFPP / BPP 按 `PriorityOrdered`→`Ordered`→普通 分组排序;`BeanDefinitionRegistryPostProcessor` 先于 BFPP | 一把 `for` 循环,无排序、无 Registry 子接口 | "BFPP 执行顺序?BeanDefinitionRegistryPostProcessor 干嘛的?" |
| F | `InstantiationAwareBeanPostProcessor` + `AbstractAutoProxyCreator` 实现 **AOP 代理**,三级缓存才真正有意义 | 三级缓存框架在,但**没有任何 BPP 产生代理**,`getEarlyBeanReference` 形同空转 | "三级缓存为什么是三级?"——没 AOP 时三级缓存其实是摆设 |
| G | `initMessageSource`(i18n)、`Lifecycle`/`SmartLifecycle`、`finishRefresh` 初始化 LifecycleProcessor | 都没有 | "refresh 第 7、11 步还做了什么?" |

> 结论:**A / C / F 是高价值项**(直击高频面试题且能让现有代码自洽),
> B / D / E 是"让流程更真"的中价值项,G 虽偏冷门,但已补齐到可讲可跑状态。

---

## 阶段规划(建议按此顺序,每阶段一个 commit)

| 阶段 | 内容 | 对应 Spring 概念 | 价值 | 状态 | 详细设计 |
|---|---|---|---|---|---|
| A | Aware 改由 `ApplicationContextAwareProcessor` 注入;补 `BeanFactoryAware` | `prepareBeanFactory` / AwareProcessor | ★★★ | ✅ 完成 | `phase-A-aware-via-bpp.md` |
| B | `Environment` + `PropertySource` + `@Value` + 占位符 | `StandardEnvironment` / 占位符解析 | ★★ | ✅ 完成 | `phase-B-environment-value.md` |
| C | `@Configuration`/`@Bean` + `ConfigurationClassPostProcessor` | `ConfigurationClassPostProcessor` | ★★★ | ✅ 完成 | `phase-C-configuration-bean.md` |
| D | `@Scope`/`@Lazy`/`@Primary`/`@Qualifier` 解析与候选决议 | 注解元数据 / 候选者决议 | ★★ | ✅ 完成 | `phase-D-annotations-injection.md` |
| E | BFPP/BPP 排序 + `BeanDefinitionRegistryPostProcessor` 拆分 | `PostProcessorRegistrationDelegate` | ★★ | ✅ 完成 | `phase-E-ordering.md` |
| F | `LogAutoProxyCreator` 极简 AOP 自动代理 + 三级缓存一致性 | `AbstractAutoProxyCreator` | ★★★ | ✅ 完成 | `phase-F-aop-proxy.md` |
| G | `initMessageSource` / `Lifecycle` / `SmartLifecycle` | i18n / 生命周期处理器 | ★ | ✅ 完成 | `phase-G-message-source-lifecycle.md` |

详细设计见同目录分文件。每个分文件包含:**改什么、新增/修改哪些类、关键代码骨架、
对应 Spring 源码、验收标准**。

学习入口:

- `学习指南.md` —— 按问题顺序学习 A~G,知道每阶段该先看什么、该验证什么

---

## 落地结果与实测记录(A~G 已完成)

`mvn clean compile` 通过;启动 `Main` 后实测输出验证了每个阶段:

- **阶段 A**:Aware 顺序实测 `BeanNameAware(工厂级) → ApplicationContextAware(由 BPP) → @PostConstruct → InitializingBean`,
  上下文级 Aware 已移交 `ApplicationContextAwareProcessor`。
- **阶段 B**:`[@Value] app.name=mini-spring ; server.port=8080` —— properties 读取 + 默认值 + String→int 转换均生效。
- **阶段 C**:`[@Bean] Greeter 初始化, message=hello from @Bean` —— `@Bean` 工厂方法、形参依赖注入、`@PostConstruct` 全部生效。
- **阶段 D**:`@Primary -> tiger ; @Qualifier(lion) -> lion`;`@Lazy` 单例启动不实例化、首次 getBean 才创建;`@Scope("prototype")` 两次 getBean 不同实例(`同一实例: false`)。
- **阶段 E**:BFPP 执行顺序实测 `PriorityOrdered(0) → Ordered(100) → 无序`;`ConfigurationClassPostProcessor` 作为 Registry 子接口先于普通 BFPP,其注册的 `greeter`/`greetingMessage` 被后续 BFPP 看到。
- **阶段 F**:`getBean(A) 是代理: true`、`B 持有的 A == getBean(A): true`、调用走 `[AOP] before/after work`
  —— 循环依赖 + AOP 下,提前曝光的代理与最终入池对象为同一个(三级缓存真正落地)。
- **阶段 G**:`messageSource` 在第 7 步初始化,`getMessage("greeting", ...)` 能按 `Locale` 命中 `messages*.properties`;
  `DemoLifecycleBean.start` 先于 `WebServerStartStopLifecycle.start`,关闭时反向 stop,Tomcat 端口由 `Environment`
  解析 `server.port`(系统属性优先,配置文件次之)。
- **回归**:`/hello/a`、`/hello/json` 带参数访问正常返回。
- **烟测**:`src/test/java/tech/insight/spring/PlanCompletionSmoke.java` 真实启动容器、发 HTTP 请求、校验 i18n/AOP/原型作用域,最后显式 `close()`。

### 新增 / 改动的关键类

```
新增:
  beans/BeanFactoryAware                       (A)
  context/ApplicationContextAwareProcessor     (A,包级内置 BPP)
  env/Environment / PropertySource / StandardEnvironment   (B)
  Value / Configuration / Bean                 (B/C 注解)
  Scope / Lazy / Primary / Qualifier / Log     (D/F 注解)
  beans/ConfigurationClassPostProcessor        (C→E 升级为 Registry 子接口)
  beans/Ordered / PriorityOrdered / BeanDefinitionRegistryPostProcessor / OrderComparatorUtils (E)
  context/MessageSource / DelegatingMessageSource / ResourceBundleMessageSource  (G)
  context/Lifecycle / SmartLifecycle / LifecycleProcessor / DefaultLifecycleProcessor / WebServerStartStopLifecycle (G)
  sub/ 演示 bean:AppConfig/Greeter, Animal/Tiger/Lion/ZooKeeper, PrototypeBean,
       ServerConfig, OrderedBfpp/PriorityOrderedBfpp, ServiceA/AServiceImpl/BService/LogAutoProxyCreator,
       DemoMessageSource, DemoLifecycleBean
改动:
  BeanDefinition          —— 工厂方法构造器、@Scope/@Lazy/@Primary、@Value 字段
  DefaultListableBeanFactory —— 工厂方法实例化、候选决议、@Value 注入+类型转换、瘦身 invokeAwareMethods
  DefaultSingletonBeanRegistry / doGetSingleton —— 提前曝光一致性校验(F 关键修复)
  AbstractApplicationContext —— prepareBeanFactory 注册 AwareProcessor、Environment 下沉、
                                invokeBeanFactoryPostProcessors 两阶段+排序、registerBeanPostProcessors 排序、
                                initMessageSource / initLifecycleProcessor / finishRefresh / close
  ClassPathBeanDefinitionScanner —— 识别 @Configuration
  Annotation*ApplicationContext —— 注册内置 ConfigurationClassPostProcessor;Web 上下文从 Environment 解析 server.port
```

---

## 贯穿全程的回归基线(每阶段做完都要过)

1. `mvn compile` 通过。
2. 启动 `Main`,三接口可用:`/hello/a`、`/hello/json`、`/hello/html`。
3. `LifecycleDemoBean` 打印的生命周期顺序不退化。
4. `close()` 能正常发布 `ContextClosedEvent` → 销毁 → 停 Tomcat。

---

## 阶段 G 收口

- `initMessageSource()` 先尝试取容器里名为 `messageSource` 的 bean,找不到时回退到
  `DelegatingMessageSource`;当前示例使用 `DemoMessageSource -> ResourceBundleMessageSource("messages")`。
- `finishRefresh()` 里初始化 `DefaultLifecycleProcessor`,按 `phase` 升序启动
  `SmartLifecycle`;关闭时按降序停止,所以 `DemoLifecycleBean` 先启后停、Tomcat 最后启最先停。
- `AnnotationServletWebApplicationContext` 在第 9 步创建 Tomcat,第 12 步把它包装成
  `WebServerStartStopLifecycle` 注册为手动单例;真正的 `start()` 由生命周期处理器统一驱动。

---

## 改造完成后,一页纸面试稿(进阶版)

讲完 12 步骨架后,能继续往里钻:

- **第 3 步 prepareBeanFactory**:不是空操作,它注册了 `ApplicationContextAwareProcessor`
  这个 BPP——所以 `ApplicationContextAware` 等回调本质是**在 BPP before 阶段**完成的,
  而不是 if-else。(阶段 A)
- **第 5 步 invokeBeanFactoryPostProcessors**:先执行 `BeanDefinitionRegistryPostProcessor`
  (能注册新 BeanDefinition,`@Bean`/`@Configuration` 就靠 `ConfigurationClassPostProcessor`
  在这一步被解析进来),再执行普通 BFPP;两者都按 PriorityOrdered→Ordered→普通 排序。
  `@Value` 的占位符也由一个 BFPP(`PropertySourcesPlaceholderConfigurer`)在这步替换。(阶段 C/E/B)
- **第 10 步 finishBeanFactoryInitialization**:每个 bean 走完整生命周期;若被 AOP 切中,
  代理在 **BPP after**(或循环依赖时在 `getEarlyBeanReference`)织入——这才是三级缓存
  存 `ObjectFactory` 而非半成品的原因。(阶段 F)
