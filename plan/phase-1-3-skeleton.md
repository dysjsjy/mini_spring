# 阶段 1 ~ 3:搭骨架(接口分层 + refresh 模板 + BeanDefinition 注册)

> 这三步是地基。做完之后,启动入口从"构造器一把梭"变成
> `context.refresh()` 的有序模板方法 —— 这正是面试回答的主干。

---

## 阶段 1:接口分层

**目的**:让"我有哪些角色"在类型系统里显式表达出来。面试问
"BeanFactory 和 ApplicationContext 的区别",你能直接指着接口讲。

### 新增接口(放在 `tech.insight.spring.beans` 包)

```java
// 最基础:只负责"取 bean"
public interface BeanFactory {
    Object getBean(String name);
    <T> T getBean(Class<T> type);
    <T> List<T> getBeans(Class<T> type);
}

// 注册中心:管理 BeanDefinition
public interface BeanDefinitionRegistry {
    void registerBeanDefinition(String name, BeanDefinition bd);
    BeanDefinition getBeanDefinition(String name);
    boolean containsBeanDefinition(String name);
    String[] getBeanDefinitionNames();
}

// 单例池:管理已创建的单例(以后三级缓存放这里)
public interface SingletonBeanRegistry {
    void registerSingleton(String name, Object singleton);
    Object getSingleton(String name);
    boolean containsSingleton(String name);
}

// 最顶层:组合上述能力 + 生命周期(refresh / close)
public interface ApplicationContext extends BeanFactory {
    void refresh() throws Exception;
    void close();
}
```

### 类的演化

- 现在的 `ApplicationContext`(类) → 重命名为
  `AnnotationApplicationContext`,`implements ApplicationContext`(接口)。
- 把"单例池 + BeanDefinition 注册 + getBean"这些下沉到一个
  `DefaultListableBeanFactory`(贴源码命名),`AnnotationApplicationContext`
  内部**持有**一个它(组合,不是继承)。这样就复刻了 Spring 里
  "ApplicationContext 内部包了一个 BeanFactory" 的真实结构。

> **面试点**:ApplicationContext 是 BeanFactory 的子接口,额外提供了
> 事件、国际化、资源加载、自动 BPP 注册等企业级能力;BeanFactory 是延迟
> 加载,ApplicationContext 在 refresh 时就预实例化单例。

### 验收
- 编译通过,`Main` 仍能跑,三个接口可用。

---

## 阶段 2:引入 `refresh()` 模板方法(本计划的灵魂)

**目的**:把 `initContext` 里那坨逻辑,拆成 Spring 同名的若干步骤。
这是整份计划最重要的一步 —— 做完你就能照着方法列表背启动流程。

### `AbstractApplicationContext.refresh()` 骨架

```java
public abstract class AbstractApplicationContext implements ApplicationContext {

    public final void refresh() throws Exception {
        // 1. 准备上下文环境(记录启动时间、初始化 Environment)
        prepareRefresh();

        // 2. 获取 BeanFactory,完成 BeanDefinition 扫描注册
        ConfigurableListableBeanFactory beanFactory = obtainFreshBeanFactory();

        // 3. 准备 BeanFactory(注册内建依赖、忽略的接口等)
        prepareBeanFactory(beanFactory);

        // 4. 留给子类扩展 BeanFactory 的钩子
        postProcessBeanFactory(beanFactory);

        // 5. 执行 BeanFactoryPostProcessor(改 BeanDefinition 的最后机会)
        invokeBeanFactoryPostProcessors(beanFactory);

        // 6. 注册 BeanPostProcessor(只注册,不执行)
        registerBeanPostProcessors(beanFactory);

        // 7. 初始化事件广播器
        initApplicationEventMulticaster();

        // 8. 子类扩展:启动 Web 容器就放这里(onRefresh)
        onRefresh();

        // 9. 注册 ApplicationListener
        registerListeners();

        // 10. 实例化所有剩余的非懒加载单例(核心:createBean 在这里被批量触发)
        finishBeanFactoryInitialization(beanFactory);

        // 11. 完成刷新,发布 ContextRefreshedEvent,启动 Tomcat 等
        finishRefresh();
    }

    // 抽象/钩子方法,子类按需实现
    protected abstract ConfigurableListableBeanFactory obtainFreshBeanFactory() ...;
    protected void onRefresh() throws Exception {}  // 默认空,Web 上下文覆盖
    // ... 其余步骤给默认实现
}
```

> **背诵版(面试一句话流水账)**:
> prepareRefresh → obtainFreshBeanFactory(扫描注册 BeanDefinition)→
> prepareBeanFactory → postProcessBeanFactory → **invokeBeanFactoryPostProcessors**
> → **registerBeanPostProcessors** → initApplicationEventMulticaster →
> onRefresh(启 Tomcat)→ registerListeners → **finishBeanFactoryInitialization**
> (实例化所有单例,走完整 Bean 生命周期)→ finishRefresh(发布事件)。

### 这一步的拆迁方式
- 把原 `initContext` 的三行,对号入座搬进上面对应步骤:
  - `scanPackage + wrapper` → 移入 `obtainFreshBeanFactory`(阶段 3 细化)
  - `initBeanPostProcessor` → 改造为 `registerBeanPostProcessors`(阶段 5)
  - `beanDefinitionMap.forEach(createBean)` → 移入 `finishBeanFactoryInitialization`
- 先让每步"原样搬运、能跑"即可,后面阶段再逐个做厚。

### 验收
- `Main` 改成 `context.refresh()` 触发(构造器不再做事)。
- 三个接口回归通过。

---

## 阶段 3:BeanDefinition 扫描与注册独立成阶段

**目的**:把"扫描"和"注册"从构造器里剥离,对应 Spring 的
`ClassPathBeanDefinitionScanner`。

### 改动
- 新增 `ClassPathBeanDefinitionScanner`,把 `ApplicationContext.scanPackage`
  的逻辑搬过去,产出 `List<BeanDefinition>` 并调
  `registry.registerBeanDefinition(...)`。
- `obtainFreshBeanFactory()` 内部:`new DefaultListableBeanFactory()` →
  用 scanner 扫描 → 注册。
- `BeanDefinition` 增加字段,为后续阶段铺路:`scope`(singleton/prototype,
  默认 singleton)、`lazyInit`(默认 false)、`initMethodName`、
  `destroyMethodName`。先加字段,不实现行为。

### 验收
- 扫描结果与改造前一致(bean 数量、名字不变)。

> 阶段 4~6 见 `phase-4-6-postprocessors-and-lifecycle.md`
> 阶段 7~9 见 `phase-7-9-events-web-close.md`
