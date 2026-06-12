# 阶段 B:Environment / PropertySource / @Value 占位符

> 价值 ★★ — "配置怎么加载?`@Value` 原理?`${}` 谁替换的?"
> 现状 `prepareRefresh` 只记了启动时间,完全没有配置体系。

---

## 目标

支持从 `application.properties` 读配置,并用 `@Value("${server.port:8080}")`
注入字段:

```java
@Component
public class ServerConfig {
    @Value("${server.port:8080}")
    private int port;

    @Value("${app.name}")
    private String name;
}
```

---

## 改造步骤

### 1. `Environment` + `PropertySource`

```java
public interface Environment {
    String getProperty(String key);
    String resolvePlaceholders(String text);   // 替换 ${...}
}
```

`StandardEnvironment` 实现:内部持有一组 `PropertySource`(每个就是一个
`Map<String,String>`)。MVP 至少两个源:
- `SystemPropertySource`(包 `System.getProperties()`)
- `PropertiesPropertySource`(读 classpath 下 `application.properties`)

查找顺序:先 system 后 properties(或反之,固定即可)。

### 2. `prepareRefresh` 初始化 Environment

```java
protected void prepareRefresh() {
    this.startupTime = System.currentTimeMillis();
    this.environment = new StandardEnvironment();   // 加载 application.properties
}
```

把 `environment` 通过 `setApplicationContext` 一并下沉给 BeanFactory,
供 `@Value` 解析使用。

### 3. 新增 `@Value` 注解 + 解析

```java
public @interface Value {
    String value();   // 形如 ${key} 或 ${key:default} 或纯字面量
}
```

`BeanDefinition` 收集带 `@Value` 的字段(和现有 `autowiredFields` 并列):

```java
private final List<Field> valueFields;   // 构造时 filter @Value
```

`DefaultListableBeanFactory#populateBean` 里,在注入 `@Autowired` 字段后,
再处理 `@Value` 字段:

```java
for (Field f : bd.getValueFields()) {
    String expr = f.getAnnotation(Value.class).value();
    String resolved = environment.resolvePlaceholders(expr);
    Object typed = convert(resolved, f.getType());   // String → int/long/boolean...
    injectField(bean, f, typed);
}
```

### 4. 占位符替换 `resolvePlaceholders`

最小实现:正则 `\$\{([^}]+)\}`,捕获 `key` 或 `key:default`,
查 Environment,查不到用 default,再查不到抛异常。

### 5. (可选,贴源码)用 BFPP 做占位符

真 Spring 的 `@Value` 字面量替换由 `PropertySourcesPlaceholderConfigurer`
(一个 BFPP)在第 5 步处理 BeanDefinition 里的占位符。MVP 直接在 `populateBean`
解析更简单;若想贴源码,可把"占位符替换"逻辑包成一个 BFPP。建议 MVP 走简单路线。

---

## 关键细节 / 易错点

- **类型转换**:`@Value` 注的是字段,字段可能是 `int`/`boolean`,从配置读到的
  是 `String`,需要一个最小 `convert(String, Class)`。先支持 String/int/long/boolean/double。
- **默认值语法** `${key:default}`:冒号后是默认值,注意 value 里本身含冒号
  (如 URL)的情况,MVP 可只按第一个冒号分割。
- **找不到 properties 文件**:classpath 没有 `application.properties` 时不应崩,
  当作空源处理。

---

## 对应 Spring 源码

- `ConfigurableEnvironment` / `StandardEnvironment` / `MutablePropertySources`
- `PropertySourcesPlaceholderConfigurer`(BFPP)
- `PropertyPlaceholderHelper#replacePlaceholders`
- `QualifierAnnotationAutowireCandidateResolver` 处理 `@Value`

---

## 验收标准

1. `application.properties` 写 `app.name=mini-spring`,`@Value("${app.name}")`
   能注入到字段。
2. `@Value("${server.port:8080}")` 在配置缺失时取默认 8080,存在时取配置值。
3. 把 Tomcat 端口改成从 `@Value`/Environment 读,启动日志端口随配置变化。
