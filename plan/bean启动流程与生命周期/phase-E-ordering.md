# 阶段 E:BFPP/BPP 排序 + BeanDefinitionRegistryPostProcessor 拆分

> 价值 ★★ — "BFPP 执行顺序?`BeanDefinitionRegistryPostProcessor` 干嘛的?"
> 现状:`invokeBeanFactoryPostProcessors` / `registerBeanPostProcessors`
> 都是一把 `for` 循环,无排序,也没有 Registry 子接口。

---

## 现状(要改的)

`AbstractApplicationContext`:

```java
protected void invokeBeanFactoryPostProcessors(...) {
    for (String name : beanFactory.getBeanNamesForType(BeanFactoryPostProcessor.class)) {
        ((BeanFactoryPostProcessor) beanFactory.getBean(name)).postProcessBeanFactory(beanFactory);
    }
}
```

问题:执行顺序 = 扫描顺序(不确定);且阶段 C 的 `ConfigurationClassPostProcessor`
需要"先于普通 BFPP 执行并能注册新定义",现状无法表达这种优先级。

---

## 真 Spring 的执行顺序(要对齐的目标)

`invokeBeanFactoryPostProcessors` 内部分两大类、各三档:

1. **BeanDefinitionRegistryPostProcessor**(BFPP 子接口,能注册新 BeanDefinition):
   - 先 `PriorityOrdered` 的 → 再 `Ordered` 的 → 再普通的
   - `ConfigurationClassPostProcessor` 就在第一档
2. **普通 BeanFactoryPostProcessor**:同样 PriorityOrdered → Ordered → 普通

`registerBeanPostProcessors` 注册 BPP 时也按这三档排序(只注册不执行)。

---

## 改造步骤

### 1. 排序接口

```java
public interface Ordered { int getOrder(); }          // 小值优先
public interface PriorityOrdered extends Ordered { }   // 比 Ordered 整体更靠前
```

一个工具方法:

```java
static <T> List<T> sortByOrder(List<T> list) {
    // PriorityOrdered 组(按 getOrder 升序)在前,
    // Ordered 组次之,无序的最后(保持原始顺序)
}
```

### 2. `BeanDefinitionRegistryPostProcessor` 子接口

```java
public interface BeanDefinitionRegistryPostProcessor extends BeanFactoryPostProcessor {
    void postProcessBeanDefinitionRegistry(BeanDefinitionRegistry registry);
}
```

把阶段 C 的 `ConfigurationClassPostProcessor` 改成实现它,在
`postProcessBeanDefinitionRegistry` 里注册 `@Bean` 定义(让它跑在普通 BFPP 之前)。

### 3. 重写 `invokeBeanFactoryPostProcessors`

```java
protected void invokeBeanFactoryPostProcessors(ConfigurableListableBeanFactory bf) {
    // 阶段 1:先跑所有 BeanDefinitionRegistryPostProcessor 的 registry 方法
    List<BeanDefinitionRegistryPostProcessor> registryPPs =
        getBeansOfType(bf, BeanDefinitionRegistryPostProcessor.class);
    for (var pp : sortByOrder(registryPPs)) {
        pp.postProcessBeanDefinitionRegistry((BeanDefinitionRegistry) bf);
    }
    // 阶段 2:再跑所有 BFPP 的 postProcessBeanFactory(含上面那批)
    List<BeanFactoryPostProcessor> bfpps =
        getBeansOfType(bf, BeanFactoryPostProcessor.class);
    for (var pp : sortByOrder(bfpps)) {
        pp.postProcessBeanFactory(bf);
    }
}
```

> 注意去重:`BeanDefinitionRegistryPostProcessor` 同时也是 BFPP,
> 它的 `postProcessBeanFactory` 在阶段 2 也会被调一次(符合 Spring)。

### 4. `registerBeanPostProcessors` 也排序

```java
List<BeanPostProcessor> bpps =
    getBeansOfType(bf, BeanPostProcessor.class);
for (BeanPostProcessor bpp : sortByOrder(bpps)) {
    bf.addBeanPostProcessor(bpp);
}
```

---

## 关键细节 / 易错点

- **执行 vs 注册**:阶段 5 BFPP 是**执行**(立即调方法);阶段 6 BPP 是**注册**
  (只 add 进列表,等到第 10 步创建 bean 时才回调)。排序别搞混对象。
- **去重**:Registry 子接口的实例在两个阶段都会出现,用 `IdentityHashMap`/
  `Set` 记录"已执行过 postProcessBeanFactory 的实例",避免重复执行。真 Spring
  也专门处理了这个去重。
- **稳定性**:无 `Ordered` 的保持原始(扫描)顺序,别用会打乱的排序。

---

## 对应 Spring 源码

- `PostProcessorRegistrationDelegate#invokeBeanFactoryPostProcessors`(整段排序逻辑的出处)
- `PostProcessorRegistrationDelegate#registerBeanPostProcessors`
- `PriorityOrdered` / `Ordered` / `OrderComparator`
- `BeanDefinitionRegistryPostProcessor`

---

## 验收标准

1. 写两个 BFPP,一个实现 `PriorityOrdered` 返回 0、一个实现 `Ordered` 返回 100,
   外加一个普通 BFPP,打印执行顺序验证:**PriorityOrdered → Ordered → 普通**。
2. 阶段 C 的 `ConfigurationClassPostProcessor` 改成 Registry 子接口后,
   `@Bean` 定义仍能被后续普通 BFPP(如占位符 BFPP)看到并处理。
3. 三接口回归正常。
