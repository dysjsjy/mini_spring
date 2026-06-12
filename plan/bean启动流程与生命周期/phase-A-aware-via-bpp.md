# 阶段 A:Aware 回调改由 BeanPostProcessor 完成

> 价值 ★★★ — 直击"Aware 是怎么被调用的"这道高频题。
> 现状 `initializeBean` 里硬编码 `if (bean instanceof XxxAware)`,是"能跑但不真"。

---

## 现状(要改掉的)

`DefaultListableBeanFactory#invokeAwareMethods`:

```java
private void invokeAwareMethods(Object bean, String beanName) {
    if (bean instanceof BeanNameAware aware) {
        aware.setBeanName(beanName);
    }
    if (bean instanceof ApplicationContextAware aware && applicationContext != null) {
        aware.setApplicationContext(applicationContext);
    }
}
```

问题:`ApplicationContextAware` 在真 Spring 里**不是** BeanFactory 直接调的,
而是由 `prepareBeanFactory` 阶段注册进去的一个内置 BPP —— `ApplicationContextAwareProcessor`
在它的 `before` 阶段统一回调。`BeanNameAware`/`BeanFactoryAware` 这类"工厂级"
的才由 BeanFactory 在 `invokeAwareMethods` 里直接调。

---

## 真 Spring 的分工(要对齐的目标)

| Aware 接口 | 谁来调 | 调用时机 |
|---|---|---|
| `BeanNameAware` / `BeanClassLoaderAware` / `BeanFactoryAware` | BeanFactory 自己(`invokeAwareMethods`) | BPP before **之前** |
| `EnvironmentAware` / `ApplicationContextAware` / `ApplicationEventPublisherAware` 等 | `ApplicationContextAwareProcessor`(一个 BPP) | BPP before 阶段 |

记忆点:**"工厂级 Aware 工厂调,上下文级 Aware 靠 BPP"**。

---

## 改造步骤

### 1. 新增 `BeanFactoryAware` 接口

`beans/BeanFactoryAware.java`:

```java
public interface BeanFactoryAware extends Aware {
    void setBeanFactory(BeanFactory beanFactory);
}
```

### 2. 新增内置 BPP:`ApplicationContextAwareProcessor`

放在 `context/` 包(它需要持有 ApplicationContext):

```java
class ApplicationContextAwareProcessor implements BeanPostProcessor {
    private final ApplicationContext applicationContext;

    ApplicationContextAwareProcessor(ApplicationContext ctx) {
        this.applicationContext = ctx;
    }

    @Override
    public Object beforeInitializeBean(Object bean, String beanName) {
        if (bean instanceof ApplicationContextAware aware) {
            aware.setApplicationContext(applicationContext);
        }
        // 后续可在此扩展 EnvironmentAware / ApplicationEventPublisherAware
        return bean;
    }
}
```

### 3. 在 `prepareBeanFactory` 注册它

`AbstractApplicationContext#prepareBeanFactory`:

```java
protected void prepareBeanFactory(ConfigurableListableBeanFactory beanFactory) {
    this.beanFactory = (DefaultListableBeanFactory) beanFactory;
    this.beanFactory.setApplicationContext(this);
    // 对齐 Spring:上下文级 Aware 由内置 BPP 完成
    beanFactory.addBeanPostProcessor(new ApplicationContextAwareProcessor(this));
}
```

> 注意:这是**直接 add**,不走 `getBeanNamesForType` 那条"扫描出来再注册"的路,
> 因为内置 BPP 不是用户 bean。真 Spring 也是在 prepareBeanFactory 里 add 的。

### 4. 瘦身 `invokeAwareMethods`,只留工厂级

```java
private void invokeAwareMethods(Object bean, String beanName) {
    if (bean instanceof BeanNameAware aware) {
        aware.setBeanName(beanName);
    }
    if (bean instanceof BeanFactoryAware aware) {
        aware.setBeanFactory(this);
    }
    // ApplicationContextAware 已移交 ApplicationContextAwareProcessor
}
```

---

## 关键细节 / 易错点

- **顺序**:`invokeAwareMethods`(工厂级)必须在 BPP before 循环**之前**调,
  否则 `ApplicationContextAwareProcessor`(BPP)就跑到工厂级 Aware 前面了,与
  真 Spring 相反。现有 `initializeBean` 已经是这个顺序,保持即可。
- **避免重复**:瘦身后务必从 `invokeAwareMethods` 删掉 `ApplicationContextAware`
  分支,否则会被回调两次。
- `ApplicationContextAwareProcessor` 用包级可见(非 public),它是基础设施,
  不该被用户直接引用 —— 对齐 Spring 的可见性设计。

---

## 对应 Spring 源码

- `AbstractApplicationContext#prepareBeanFactory` → `beanFactory.addBeanPostProcessor(new ApplicationContextAwareProcessor(this))`
- `ApplicationContextAwareProcessor#postProcessBeforeInitialization`
- `AbstractAutowireCapableBeanFactory#invokeAwareMethods`(只处理 BeanName/BeanClassLoader/BeanFactory)

---

## 验收标准

1. `mvn compile` 通过,三接口回归正常。
2. 让 `LifecycleDemoBean` 同时实现 `BeanNameAware` 和 `ApplicationContextAware`,
   打印日志验证顺序:**BeanNameAware(工厂级)→ ApplicationContextAware(BPP)→ @PostConstruct**。
3. 在 `MyBeanPostProcessor` 里打印,确认 `ApplicationContextAwareProcessor` 确实
   作为一个 BPP 出现在链路里(可临时打印 `getBeanPostProcessors().size()`)。
