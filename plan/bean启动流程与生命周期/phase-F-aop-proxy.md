# 阶段 F:InstantiationAwareBeanPostProcessor + 极简 AOP 自动代理

> 价值 ★★★ — "三级缓存为什么是三级?二级行不行?"这道题的**前提**就是 AOP。
> 现状三级缓存框架已搭好,但**没有任何 BPP 产生代理**,`getEarlyBeanReference`
> 永远返回原对象 —— 三级缓存目前是个"空转的摆设"。本阶段让它真正有意义。

---

## 为什么这一步是三级缓存的"灵魂"

没有 AOP 时:循环依赖 A↔B 用二级缓存就够了 —— 提前曝光的就是最终对象。
有了 AOP 后:A 最终要被替换成代理 `A$$Proxy`。如果 B 在循环依赖里提前拿到的
是原始 `A`,而容器里最终存的是 `A$$Proxy`,B 引用的就是个"过期对象"。
三级缓存存 `ObjectFactory`,在**被提前引用的那一刻**才通过 `getEarlyBeanReference`
决定要不要提前代理,保证 B 拿到的和容器最终存的是**同一个代理**。

**所以:不实现 AOP,就讲不清三级缓存的必要性。** 这一步补上最小可用的 AOP。

---

## 改造步骤

### 1. 扩展 BPP 接口:加实例化阶段的钩子

`beans/InstantiationAwareBeanPostProcessor.java`(继承现有 `BeanPostProcessor`):

```java
public interface InstantiationAwareBeanPostProcessor extends BeanPostProcessor {
    /** 实例化前:返回非 null 则短路,直接用返回对象(代理的可能入口之一)。 */
    default Object beforeInstantiation(Class<?> beanType, String beanName) { return null; }
    /** 实例化后:返回 false 则跳过属性注入。 */
    default boolean afterInstantiation(Object bean, String beanName) { return true; }
}
```

> 现有 `BeanPostProcessor` 已经有 `getEarlyBeanReference` / `beforeInitializeBean`
> / `afterInitializeBean`,代理主要靠这三个,本接口的两个钩子可按需加(MVP 可只
> 用现有三个方法,不引入本接口也能实现代理 —— 视你想讲多细而定)。

### 2. 写一个极简自动代理 BPP

用 JDK 动态代理(要求 bean 实现接口)做一个"给带 `@Log` 注解的 bean 加环绕日志"
的 demo,演示 AOP 织入点:

```java
@Component
public class LogAutoProxyCreator implements BeanPostProcessor {

    // 记录"已经提前代理过"的,避免 after 阶段重复代理
    private final Set<String> earlyProxied = new HashSet<>();

    @Override
    public Object getEarlyBeanReference(Object bean, String beanName) {
        earlyProxied.add(beanName);
        return wrapIfNeeded(bean);           // 循环依赖时在这里提前代理
    }

    @Override
    public Object afterInitializeBean(Object bean, String beanName) {
        if (earlyProxied.contains(beanName)) return bean;  // 已提前代理则不再包
        return wrapIfNeeded(bean);           // 正常情况在初始化后代理
    }

    private Object wrapIfNeeded(Object bean) {
        if (!bean.getClass().isAnnotationPresent(Log.class)) return bean;
        return Proxy.newProxyInstance(
            bean.getClass().getClassLoader(),
            bean.getClass().getInterfaces(),
            (proxy, method, args) -> {
                System.out.println("[AOP] before " + method.getName());
                Object r = method.invoke(bean, args);
                System.out.println("[AOP] after " + method.getName());
                return r;
            });
    }
}
```

### 3. 验证三级缓存真正生效

`createBean` 里现有逻辑已经支持:
- 实例化后 `addSingletonFactory(name, () -> getEarlyBeanReference(raw, name))`
- 初始化后 `initializeBean` 经过 `afterInitializeBean`

需要确认一个**一致性问题**:正常(无循环依赖)路径下,`createBean` 返回的是
`initializeBean` 的结果(after 阶段产生的代理);但循环依赖路径下,别人拿到的是
`getEarlyBeanReference` 产生的代理。两者必须是**同一个对象**。Spring 的做法:
`doGetSingleton` 在 `registerSingleton` 之前,要用 `getSingleton(name,false)`
检查二级缓存里是否已有提前曝光的引用,若有则用那个,而不是用 `initializeBean`
的返回值。

> **这是本阶段最容易踩的坑**:现有 `doGetSingleton` 直接 `registerSingleton(name, bean)`,
> 没做这个"提前曝光过就以提前曝光的为准"的校验。需要补上(对应 Spring
> `doCreateBean` 末尾 `earlySingletonExposure` 那段)。

补丁示意:

```java
private Object doGetSingleton(BeanDefinition bd) {
    String name = bd.getName();
    beforeSingletonCreation(name);
    try {
        Object bean = createBean(bd);
        // 若循环依赖中已提前曝光(二级缓存有),以提前曝光的为准,保证全局唯一
        Object early = getSingleton(name, false);
        if (early != null) bean = early;
        registerSingleton(name, bean);
        return bean;
    } finally {
        afterSingletonCreation(name);
    }
}
```

---

## 关键细节 / 易错点

- **JDK 代理要求接口**:demo 用的 bean 要实现接口,否则 `getInterfaces()` 为空,
  代理不出来。想代理无接口类需 CGLIB,本 MVP 不引入。
- **重复代理**:`getEarlyBeanReference` 和 `afterInitializeBean` 二选一执行,
  靠 `earlyProxied` 集合去重(如上)。
- **代理一致性校验**(上面第 3 步的补丁)是关键,否则"循环依赖 + AOP"会出现
  两个不同的对象,这正是面试想考的点。

---

## 对应 Spring 源码

- `InstantiationAwareBeanPostProcessor` / `SmartInstantiationAwareBeanPostProcessor`
- `AbstractAutoProxyCreator#getEarlyBeanReference` / `postProcessAfterInitialization`
- `AbstractAutowireCapableBeanFactory#doCreateBean` 末尾的 `earlySingletonExposure` 段

---

## 验收标准

1. 给一个实现接口的 `@Component` 加 `@Log`,调用其方法时打印 `[AOP] before/after`。
2. 构造一对循环依赖 A↔B(字段注入),其中 A 带 `@Log`。验证:
   - 容器启动不报错;
   - **B 里注入的 A 是代理对象**(调 B→A 的方法也走 `[AOP]` 日志),
     且与 `getBean("A")` 返回的是同一个对象。
3. 能完整复述:"二级缓存能解决无代理的循环依赖;一旦引入 AOP,提前曝光必须
   能产出代理,所以存 `ObjectFactory`(三级),在被引用瞬间决定是否提前代理,
   保证全局唯一。这就是为什么是三级。"
