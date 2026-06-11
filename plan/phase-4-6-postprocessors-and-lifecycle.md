# 阶段 4 ~ 6:两类后置处理器 + 完整 Bean 生命周期 + 三级缓存

> 这三步是面试的"重灾区":BFPP vs BPP、Bean 生命周期、三级缓存解决
> 循环依赖。做完之后,你能把"一个 Bean 从无到有经历了什么"讲到分钟级。

---

## 阶段 4:引入 BeanFactoryPostProcessor(BFPP)

**目的**:补上 Spring 启动流程里"实例化之前,修改 BeanDefinition 的最后
机会"这一环。这是 BFPP 和 BPP 最本质的区别。

### 新增接口

```java
// 在所有 bean 实例化之前调用,可以增删改 BeanDefinition
public interface BeanFactoryPostProcessor {
    void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory);
}
```

### `invokeBeanFactoryPostProcessors(beanFactory)` 实现
- 从 `beanFactory` 里找出所有 `BeanFactoryPostProcessor` 类型的
  BeanDefinition,**先把它们创建出来**,逐个调用 `postProcessBeanFactory`。
- 注意顺序:BFPP 在所有普通 bean 实例化**之前**执行。

### 写一个示例 BFPP(让面试有话可讲)
- `LogBeanFactoryPostProcessor`:打印"共注册了 N 个 BeanDefinition",
  或演示把某个 bean 的 scope 改成 prototype —— 证明"BFPP 能改元数据"。

> **面试点**:
> - BFPP 操作的是 **BeanDefinition(元数据)**,BPP 操作的是 **Bean 实例**。
> - BFPP 执行在前(实例化前),BPP 执行在后(实例化中/后)。
> - Spring 里 `ConfigurationClassPostProcessor`(处理 `@Configuration`/
>   `@Bean`/`@ComponentScan`)、`@Value` 占位符替换,都是 BFPP。

---

## 阶段 5:BeanPostProcessor 独立注册阶段

**目的**:现在 BPP 是在 `initBeanPostProcessor` 里手动 new 的,改成
Spring 的方式 —— 在 `registerBeanPostProcessors` 阶段从容器里取出并登记,
但**不在这里执行** before/after(执行延迟到每个 bean 初始化时)。

### 改动
- `registerBeanPostProcessors(beanFactory)`:扫描所有 BPP 类型的
  BeanDefinition → 创建实例 → `beanFactory.addBeanPostProcessor(bpp)`。
- `DefaultListableBeanFactory` 持有 `List<BeanPostProcessor>`。
- 原来 `DispatcherServlet implements BeanPostProcessor` 用
  `afterInitializeBean` 收集 handler 的写法**保持可用**(它本来就是个
  合法的 BPP 用法,正好演示"BPP 在 bean 初始化后做增强")。

> **面试点**:BPP 自己也是 bean,所以必须**早于普通 bean** 被创建和注册。
> 这就是为什么 `registerBeanPostProcessors`(第 6 步)在
> `finishBeanFactoryInitialization`(第 10 步,创建普通单例)之前。

---

## 阶段 6:完整 Bean 生命周期 + 三级缓存

**目的**:这是最值钱的一步。把 `doCreateBean` 从"实例化→注入→
@PostConstruct"扩成 Spring 的完整生命周期,并把两级缓存升级成三级缓存。

### 6.1 完整生命周期(`doCreateBean` 重写)

执行顺序(严格对齐 Spring):

```
1. 实例化         constructor.newInstance()
2. (提前曝光)     三级缓存 put 一个 ObjectFactory   ← 见 6.2
3. 属性注入        populateBean / autowiredBean
4. Aware 回调      若实现 BeanNameAware/ApplicationContextAware,注入名字/容器
5. BPP before      applyBeanPostProcessorsBeforeInitialization
6. 初始化方法       a) @PostConstruct
                   b) InitializingBean.afterPropertiesSet()
                   c) initMethod(BeanDefinition.initMethodName)
7. BPP after       applyBeanPostProcessorsAfterInitialization
8. 注册销毁回调      若实现 DisposableBean / 配了 destroyMethod,登记到容器
```

### 新增接口/注解
```java
public interface Aware {}                         // 标记接口
public interface BeanNameAware extends Aware { void setBeanName(String name); }
public interface ApplicationContextAware extends Aware {
    void setApplicationContext(ApplicationContext ctx);
}
public interface InitializingBean { void afterPropertiesSet() throws Exception; }
public interface DisposableBean { void destroy() throws Exception; }
```

> **面试点(Bean 生命周期标准答案)**:
> 实例化 → 属性填充 → Aware 注入 → BeanPostProcessor.before →
> 初始化(@PostConstruct → InitializingBean → init-method)→
> BeanPostProcessor.after → 使用 → 销毁(DisposableBean → destroy-method)。

### 6.2 三级缓存(替换现在的两级 `ioc` + `loadingIoc`)

```java
// DefaultSingletonBeanRegistry 里
Map<String,Object>         singletonObjects;        // 一级:成品
Map<String,Object>         earlySingletonObjects;   // 二级:半成品(已实例化未初始化)
Map<String,ObjectFactory>  singletonFactories;      // 三级:对象工厂(可产出代理)
```

获取单例的查找顺序:一级 → 二级 → 三级(命中三级则调用工厂、升级到二级)。

创建流程里:实例化后**立刻**把一个 `ObjectFactory` 放进三级缓存
(`singletonFactories.put(name, () -> getEarlyBeanReference(bean))`),
属性注入时若发生循环依赖,对方就能从三级缓存拿到提前曝光的引用。

> **面试点(必背)**:
> - **为什么要三级而不是两级?** 二级缓存能解决普通对象的循环依赖,但
>   **解决不了"需要 AOP 代理"的循环依赖**。三级缓存放的是
>   `ObjectFactory`,它在被提前引用时通过 `getEarlyBeanReference` 决定
>   "返回原始对象还是代理对象",保证整个容器里拿到的是**同一个**(代理)
>   对象。
> - **为什么 prototype 不能解决循环依赖?** 原型 bean 不进缓存,无法提前
>   曝光,Spring 直接抛 `BeanCurrentlyInCreationException`。
> - mini_spring 当前没有 AOP,可以先让 `getEarlyBeanReference` 直接返回
>   原对象,但**保留三级结构**,并在注释里写明"这里是 AOP 代理的插入点",
>   面试时这就是亮点:你知道三级缓存为 AOP 预留了什么。

### 验收
- 现有循环依赖(若有)仍正常;新增一组 A↔B 互相 `@Autowired` 的示例
  bean 验证三级缓存生效。
- 写一个 demo bean 同时实现 `BeanNameAware` + `InitializingBean`,在日志里
  打印各回调的执行顺序,作为"生命周期"活教材。

> 阶段 7~9 见 `phase-7-9-events-web-close.md`
