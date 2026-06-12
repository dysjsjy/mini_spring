# 阶段 D:@Scope / @Lazy / @Primary / @Qualifier 与注入候选决议

> 价值 ★★ — "prototype 怎么配?@Lazy?一个类型多个 bean 怎么选?"
> 现状:`BeanDefinition` 有 `scope`/`lazyInit` **字段,但扫描器从不给它们赋值**,
> 永远是默认值;按类型注入遇到多个候选直接 `findFirst()`,无消歧。

---

## 现状的坑(先确认)

- `ClassPathBeanDefinitionScanner#scan` 只 `new BeanDefinition(type)`,
  没读 `@Scope`/`@Lazy` —— 所以 prototype/lazy **目前根本配不出来**。
- `getBean(Class)` / `populateBean` 里按类型找 bean 用的是 `findFirst()`,
  多个候选时**结果不确定**,且没有 `@Primary`/`@Qualifier` 兜底。

---

## 改造步骤

### 1. 新增注解

```java
public @interface Scope { String value() default "singleton"; }
public @interface Lazy  { boolean value() default true; }
public @interface Primary { }
public @interface Qualifier { String value(); }   // 用在注入点
```

### 2. 扫描时把注解读进 BeanDefinition

`BeanDefinition` 构造器里补:

```java
if (type.isAnnotationPresent(Scope.class)) {
    this.scope = type.getAnnotation(Scope.class).value();
}
this.lazyInit = type.isAnnotationPresent(Lazy.class);
this.primary  = type.isAnnotationPresent(Primary.class);   // 新增字段
```

> 现有 `preInstantiateSingletons` 已经判断 `isSingleton() && !isLazyInit()`,
> 一旦赋值就能立刻生效:prototype 不预实例化、lazy 延迟到首次 getBean。

### 3. 按类型注入加入候选决议

把现有 `getBean(Class)` 的 `findFirst()` 换成"多候选决议":

```java
private String determineCandidate(Class<?> type, String qualifier) {
    List<String> names = getBeanNamesForType(type);
    if (names.isEmpty()) return null;
    if (names.size() == 1) return names.get(0);
    // 1. @Qualifier 指定名字优先
    if (qualifier != null && names.contains(qualifier)) return qualifier;
    // 2. @Primary 次之
    List<String> primaries = names.stream()
        .filter(n -> getBeanDefinition(n).isPrimary()).toList();
    if (primaries.size() == 1) return primaries.get(0);
    // 3. 否则报"期望单个却找到多个"
    throw new RuntimeException("有多个候选 bean,需 @Primary 或 @Qualifier 消歧: " + names);
}
```

`populateBean` 注入 `@Autowired` 字段时,读字段上的 `@Qualifier`(若有)
传进 `determineCandidate`。

### 4. 原型作用域的循环依赖检测(现状已部分支持)

`DefaultSingletonBeanRegistry#beforeSingletonCreation` 已经能检测重复创建。
但原型 bean 现在走的是 `createBean` 直接返回、**不经过 `beforeSingletonCreation`**,
所以原型循环依赖目前不会被检测。可选:给原型也包一层 in-creation 检查,
对齐 Spring "原型循环依赖直接抛异常"的行为。

---

## 关键细节 / 易错点

- **lazy 与 Web 的冲突**:`DispatcherServlet` 这类必须在 `finishRefresh`
  前就绪的 bean 不能被标 `@Lazy`,否则 Tomcat 拿不到 handler。验收时注意别误标。
- **prototype 不登记销毁回调**:现有 `createBean` 里 `registerDisposableBean`
  只对 `isSingleton()` 生效,符合 Spring(prototype 不管销毁),保持即可。
- **@Qualifier 的名字**:对齐 Spring,默认按 bean name 匹配。

---

## 对应 Spring 源码

- `AnnotationScopeMetadataResolver`(读 `@Scope`)
- `ScopedProxyMode`(本 MVP 不做作用域代理)
- `DefaultListableBeanFactory#determineAutowireCandidate`(@Primary/@Qualifier 决议)
- `AbstractBeanFactory#getBean` 对 prototype / lazy 的分支

---

## 验收标准

1. 标 `@Scope("prototype")` 的 bean,两次 `getBean` 返回**不同实例**;
   单例仍返回同一实例。
2. 标 `@Lazy` 的单例 bean,启动时**不打印**其构造日志,首次 `getBean` 时才创建。
3. 同一接口两个实现:不加注解时注入报"多候选";加 `@Primary` 或注入点
   `@Qualifier("xxx")` 后能正确选中。
4. 三接口回归正常(确认 DispatcherServlet 等关键 bean 未被误标 lazy)。
