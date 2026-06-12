# 阶段 C:@Configuration / @Bean 与 ConfigurationClassPostProcessor

> 价值 ★★★ — "@Bean 和 @Component 区别?配置类怎么生效?"高频题。
> 现状只认 `@Component` 扫描,完全没有 Java-config 能力。

---

## 目标

支持两种新写法,并让它们和现有 `@Component` 扫描共存:

```java
@Configuration
public class AppConfig {
    @Bean                       // 方法名即 bean 名
    public Dog dog() { return new Dog(); }

    @Bean
    public Cat cat(Dog dog) {   // 形参 = 按类型注入的依赖
        Cat c = new Cat();
        c.setDog(dog);
        return c;
    }
}
```

核心:**`@Bean` 的 bean 不是 new 出来的,是"调用配置类的方法"产出的**。
所以 `BeanDefinition` 要能描述"工厂方法 + 工厂 bean",创建 bean 时分两条路。

---

## 改造步骤

### 1. 新增注解

```java
// @Configuration —— 本质是带特殊语义的 @Component,会被扫描到
@Component
public @interface Configuration { }

// @Bean
public @interface Bean {
    String name() default "";
}
```

> `@Configuration` 上加 `@Component` 这一招(组合注解)能让现有扫描器顺带
> 发现配置类。但现有扫描器用的是 `isAnnotationPresent(Component.class)`,
> **默认不认元注解**,需配合下面的扫描器改造,或直接判断 `@Configuration`。

### 2. `BeanDefinition` 支持工厂方法

新增字段(都可空,空表示走构造器老路):

```java
private String factoryBeanName;   // 产出该 bean 的配置类 bean 名
private Method factoryMethod;     // @Bean 标注的方法
```

并放开构造:现有 `BeanDefinition(Class)` 在拿不到无参构造器时会抛异常,
工厂方法场景没有无参构造器,需要新增一个构造重载:

```java
// 工厂方法专用:不要求 beanType 有无参构造器
public BeanDefinition(String name, Class<?> beanType,
                      String factoryBeanName, Method factoryMethod) { ... }
```

### 3. 新增 `ConfigurationClassPostProcessor`(一个 BFPP)

它在 refresh 第 5 步 `invokeBeanFactoryPostProcessors` 执行,职责:
**扫出所有 `@Configuration` 的 BeanDefinition,解析其 `@Bean` 方法,注册成新的 BeanDefinition。**

```java
public class ConfigurationClassPostProcessor implements BeanFactoryPostProcessor {
    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory bf) {
        for (String name : bf.getBeanDefinitionNames()) {
            BeanDefinition bd = bf.getBeanDefinition(name);
            if (!bd.getBeanType().isAnnotationPresent(Configuration.class)) continue;
            for (Method m : bd.getBeanType().getDeclaredMethods()) {
                if (!m.isAnnotationPresent(Bean.class)) continue;
                String beanName = resolveBeanName(m);          // 方法名或注解 name
                BeanDefinition beanBd = new BeanDefinition(
                    beanName, m.getReturnType(), name /*配置类bean名*/, m);
                bf.registerBeanDefinition(beanName, beanBd);   // 在第5步注册新定义
            }
        }
    }
}
```

> 注:真 Spring 里它是 `BeanDefinitionRegistryPostProcessor`(BFPP 的子接口),
> 在比普通 BFPP 更早的子阶段执行,以保证新注册的定义能被后续 BFPP 看到。
> 本阶段先用普通 BFPP 跑通;排序与子接口拆分放到**阶段 E**。

### 4. `createBean` 分流:工厂方法 vs 构造器

`DefaultListableBeanFactory#createBean` 第 1 步改成:

```java
Object bean;
if (bd.getFactoryMethod() != null) {
    Object factoryBean = getBean(bd.getFactoryBeanName());   // 先拿配置类实例
    Method fm = bd.getFactoryMethod();
    Object[] args = resolveFactoryArgs(fm);                  // 形参按类型 getBean
    fm.setAccessible(true);
    bean = fm.invoke(factoryBean, args);
} else {
    bean = bd.getConstructor().newInstance();                // 老路
}
```

`@Bean` 方法的形参依赖(如 `cat(Dog dog)`),用 `getBean(paramType)` 逐个解析。

### 5. 注册 `ConfigurationClassPostProcessor`

两种方式任选:
- **A(贴源码)**:在 `obtainFreshBeanFactory` 里像真 Spring 一样把它作为内置
  BeanDefinition 注册进去,让第 5 步自然执行它。
- **B(简单)**:在 `prepareBeanFactory` 直接注册成一个 BeanDefinition,
  名字固定。推荐 A。

---

## 关键细节 / 易错点

- **扫描器认不认元注解**:现有 `scan()` 用 `isAnnotationPresent(Component.class)`。
  Java 的 `isAnnotationPresent` **不会**递归看 `@Configuration` 上的 `@Component`。
  两个选择:(1) 扫描器额外判断 `@Configuration`;(2) 写个工具方法递归找元注解。
  阶段 C 先用 (1) 最省事。
- **@Bean 之间的依赖顺序**:`cat(Dog dog)` 要求先有 `dog`。因为走的是 `getBean`,
  懒触发,顺序无所谓 —— 这正是用 `getBean` 而非提前 new 的好处。
- **配置类自己也是个 bean**:它先被实例化(走构造器老路),`@Bean` 方法才能被调用。

---

## 对应 Spring 源码

- `ConfigurationClassPostProcessor`(实为 `BeanDefinitionRegistryPostProcessor`)
- `ConfigurationClassParser` / `ConfigurationClassBeanDefinitionReader`
- `BeanDefinition#getFactoryMethodName` / `getFactoryBeanName`
- `AbstractAutowireCapableBeanFactory#instantiateUsingFactoryMethod`

---

## 验收标准

1. 新建一个 `AppConfig`,用 `@Bean` 产出一个 bean(如 `DateProvider`),
   注入到某个 `@Component` 里,启动后能正常使用。
2. `@Bean` 方法带参数(依赖另一个 bean)能正确注入。
3. `@Component` 老路完全不受影响,三接口回归正常。
4. 能讲清:`@Component` 是"类→容器 new",`@Bean` 是"容器调你的方法拿返回值",
   后者适合第三方类(没法加注解)和需要自定义构造逻辑的场景。
