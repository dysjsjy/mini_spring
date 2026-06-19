# mini_spring 启动流程改造计划

> 目标:把现在"构造器里一把梭"的启动流程,逐步改造成贴近真正 Spring 的
> `refresh()` 十二步模板流程。改造后,你对着这份代码就能完整、有条理地
> 回答面试题:**"Spring 容器的整个启动流程是怎样的?"**
>
> 现状的问题不在于"能不能跑",而在于**它把所有阶段揉成了一团**,导致你
> 看不出"扫描 / 注册 / 实例化 / 初始化 / 事件 / 扩展点"这些 Spring 真正
> 的骨架。本计划的每一个阶段,都对应 Spring 源码里的一个真实概念,做完
> 之后每一步你都能说出"它解决了什么问题、对应源码哪个方法"。

---

## 0. 现状对照(改造前)

当前 `ApplicationContext` 一个类承担了**全部职责**,启动入口是构造器:

```
new ApplicationContext(pkg)
  └─ initContext(pkg)
       ├─ scanPackage(pkg)            // 扫描 .class
       │    .filter(canCreate)        // 带 @Component 的
       │    .forEach(wrapper)         // 包成 BeanDefinition 放 map
       ├─ initBeanPostProcessor()     // 提前把 BPP 创建出来
       └─ beanDefinitionMap.forEach(createBean)  // 创建剩余所有 bean
            └─ doCreateBean
                 ├─ constructor.newInstance()     // 实例化
                 ├─ loadingIoc.put(...)           // 二级缓存(解决循环依赖)
                 ├─ autowiredBean()               // 属性注入
                 └─ initializeBean()
                      ├─ BPP.beforeInitializeBean
                      ├─ @PostConstruct 方法
                      └─ BPP.afterInitializeBean   // DispatcherServlet 在这里收集 handler
```

`TomcatServer` 用 `@PostConstruct` 顺带把 Tomcat 启动了。

### 和真 Spring 的差距清单

| # | 真 Spring 的概念 | mini_spring 现状 | 面试常考点 |
|---|---|---|---|
| 1 | 接口分层:`BeanFactory` / `ApplicationContext` / `BeanDefinitionRegistry` / `SingletonBeanRegistry` | 全塞在一个类里 | "BeanFactory 和 ApplicationContext 区别?" |
| 2 | `refresh()` 模板方法,12 个清晰步骤 | 构造器里一团 | "启动流程是什么?"(核心) |
| 3 | `BeanFactoryPostProcessor`(BFPP) | 完全没有 | "BFPP 和 BPP 区别?ConfigurationClassPostProcessor?" |
| 4 | `BeanPostProcessor` 有独立的**注册阶段** | 混在 init 里手动 new | "BPP 什么时候注册、什么时候执行?" |
| 5 | 三级缓存解决循环依赖(支持 AOP) | 只有两级(无法支持代理对象) | "三级缓存为什么是三级?二级行不行?" |
| 6 | 完整生命周期:`Aware` → BPP before → `@PostConstruct`/`InitializingBean`/init-method → BPP after → `DisposableBean`/destroy-method | 只有 `@PostConstruct` | "Bean 生命周期?Aware 干嘛的?" |
| 7 | 事件机制:`ApplicationEventMulticaster` + `ApplicationListener` + `ContextRefreshedEvent` | 没有 | "Spring 事件机制?" |
| 8 | `Environment` / `PropertySource` | 没有 | "配置是怎么加载的?" |
| 9 | `onRefresh()` 扩展点启动 Web 容器(Tomcat) | 蹭 `@PostConstruct` | "SpringBoot 内嵌 Tomcat 在哪一步启动?" |
| 10 | `finishRefresh()` + 优雅关闭(ShutdownHook) | 没有 | "容器关闭流程?" |
| 11 | `getBean` 支持懒加载 / 作用域(singleton/prototype) | 全是单例 | "@Scope?prototype 的循环依赖?" |

---

## 改造原则

1. **小步快跑**:每个阶段都能独立编译、独立跑通 `Main`,且 `/hello/*` 三个
   接口始终可用(回归基线)。
2. **命名贴源码**:类名、方法名、阶段名尽量和 Spring 一致(如 `refresh`、
   `obtainFreshBeanFactory`、`invokeBeanFactoryPostProcessors`),这样面试
   时你说的术语和源码对得上。
3. **保留注释钩子**:每个 `refresh()` 步骤上方写一行注释,标明"对应 Spring
   源码的哪个方法 / 解决什么问题",让代码本身成为一份可背诵的提纲。
4. **不引入真 Spring 依赖**:全部手写,Tomcat / fastjson2 等现有依赖保留。

---

后续每个阶段的详细设计见同目录下分文件:

- `学习指南.md` —— 怎么读这一部分、先看什么、每阶段要回答哪些问题
- `phase-1-3-skeleton.md` —— 接口分层、`refresh()` 模板、扫描注册
- `phase-4-6-postprocessors-and-lifecycle.md` —— BFPP、BPP 注册、完整生命周期、三级缓存
- `phase-7-9-events-web-close.md` —— 事件机制、Tomcat 接入 onRefresh、优雅关闭

---

## 进度看板

| 阶段 | 内容 | 对应 Spring 概念 | 状态 |
|---|---|---|---|
| 1 | 接口分层(BeanFactory / ApplicationContext / Registry) | 接口体系 | ✅ 完成 |
| 2 | `refresh()` 模板方法骨架 | `AbstractApplicationContext.refresh()` | ✅ 完成 |
| 3 | 扫描注册独立成阶段 | `ClassPathBeanDefinitionScanner` | ✅ 完成 |
| 4 | BeanFactoryPostProcessor | BFPP / ConfigurationClassPostProcessor | ✅ 完成 |
| 5 | BeanPostProcessor 独立注册 | `registerBeanPostProcessors` | ✅ 完成 |
| 6 | 完整生命周期 + 三级缓存 | Aware/InitializingBean/三级缓存 | ✅ 完成 |
| 7 | 事件机制 | ApplicationEventMulticaster | ✅ 完成 |
| 8 | Tomcat 改由 onRefresh 启动 | ServletWebServerApplicationContext | ✅ 完成 |
| 9 | 优雅关闭 + ShutdownHook | `close()` / DisposableBean | ✅ 完成 |
| 10 | (可选)Environment / @Value | Environment / PropertySource | ⬜ 可选(未做) |

> 建议提交粒度:每个阶段一个 commit,subject 形如 `refactor: phase-2 refresh template`。
> 每个阶段完成后回归三个接口 `/hello/a`、`/hello/json`、`/hello/html`。

### 落地后的代码地图(改造结果)

```
tech.insight.spring
├── beans/                                  // 容器核心
│   ├── BeanFactory                         // 顶层取 bean 接口
│   ├── BeanDefinitionRegistry              // 元数据注册中心
│   ├── SingletonBeanRegistry               // 单例池接口
│   ├── ConfigurableListableBeanFactory     // 组合上述能力
│   ├── DefaultSingletonBeanRegistry        // ★三级缓存实现
│   ├── DefaultListableBeanFactory          // ★完整 Bean 生命周期实现
│   ├── ClassPathBeanDefinitionScanner      // 扫描注册
│   ├── BeanPostProcessor / BeanFactoryPostProcessor
│   ├── Aware / BeanNameAware / ApplicationContextAware
│   ├── InitializingBean / DisposableBean / ObjectFactory
│   └── ApplicationContext                  // 上下文门面接口
├── context/
│   ├── AbstractApplicationContext          // ★refresh() 12 步模板方法
│   ├── AnnotationApplicationContext        // 非 Web 上下文
│   └── AnnotationServletWebApplicationContext  // ★onRefresh 建 Tomcat / finishRefresh start
├── event/                                  // 事件机制
│   ├── ApplicationEvent / ApplicationListener / ApplicationEventPublisher
│   ├── ApplicationEventMulticaster / SimpleApplicationEventMulticaster
│   └── ContextRefreshedEvent / ContextClosedEvent
└── sub/                                    // 面试演示用样例 bean
    ├── LifecycleDemoBean                    // 打印完整生命周期顺序
    ├── LogBeanFactoryPostProcessor          // 演示 BFPP
    └── StartupLoggingListener               // 演示事件监听
```

### 验证记录(已实测)
- `mvn compile` 通过。
- 启动日志顺序实测:**BFPP(实例化前)→ 构造器 → BeanNameAware → ApplicationContextAware
  → @PostConstruct → InitializingBean → BPP after → Tomcat start → ContextRefreshedEvent**。
- 三接口回归通过:`/hello/a`、`/hello/json`、`/hello/html`。
- `close()` 实测:发布 ContextClosedEvent → `DisposableBean.destroy()` → 停 Tomcat。

---

## 一页纸面试稿(改造完成后照着这份讲)

**问:Spring 容器的启动流程是怎样的?**

入口是 `AbstractApplicationContext.refresh()`,一个加锁的模板方法,12 步:

1. **prepareRefresh** —— 记录启动时间、初始化并校验 `Environment`。
2. **obtainFreshBeanFactory** —— 创建 `DefaultListableBeanFactory`,**扫描包、把 `@Component` 解析成 `BeanDefinition` 注册**进去。
3. **prepareBeanFactory** —— 给 BeanFactory 设置内建依赖、类加载器、忽略的 Aware 接口。
4. **postProcessBeanFactory** —— 留给子类的扩展钩子。
5. **invokeBeanFactoryPostProcessors** —— 执行所有 **BFPP**,这是**修改 BeanDefinition 元数据的最后机会**(`@Configuration` 解析、占位符替换都在这)。
6. **registerBeanPostProcessors** —— 把所有 **BPP** 找出来、实例化、登记;此时只注册不执行。
7. **initApplicationEventMulticaster** —— 初始化事件广播器。
8. **onRefresh** —— 子类扩展点,**内嵌 Tomcat 在这里创建**。
9. **registerListeners** —— 注册 `ApplicationListener`。
10. **finishBeanFactoryInitialization** —— **实例化所有非懒加载单例**,每个 bean 走完整生命周期(实例化→属性注入→Aware→BPP before→初始化方法→BPP after),循环依赖靠**三级缓存**解决。
11. **finishRefresh** —— 真正 start Tomcat、发布 `ContextRefreshedEvent`。
（关闭时 **close**:发布 `ContextClosedEvent` → 调销毁回调 → 停 Tomcat → 清单例池。）

每一个加粗的词,在改造后的代码里都有一个同名的类或方法对得上。
