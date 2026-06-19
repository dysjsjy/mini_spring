# Spring 常用注解说明

本文整理 Spring 开发中最常见的注解，并结合本仓库的 mini spring 实现说明它们的核心语义。真实 Spring Framework / Spring Boot 提供的注解更多，本项目只实现了其中一部分，用于帮助理解 IoC、依赖注入、生命周期和简化版 MVC。

## 1. 注解之间有没有父子关系

先给结论：Spring 常用注解之间通常没有 Java 类继承意义上的父子类关系。它们更常见的是“元注解”和“组合注解”关系。

Java 注解本身不能像普通类那样 `extends` 另一个注解。例如不能写：

```java
public @interface Controller extends Component {
}
```

真实 Spring 中的关系通常是这样表达的：

```java
@Component
public @interface Controller {
}
```

这表示 `@Controller` 被 `@Component` 标注了，也就是 `@Component` 是 `@Controller` 的元注解。Spring 扫描时会识别这种元注解关系，所以被 `@Controller` 标注的类也会被当成组件注册到容器中。

常见关系可以这样理解：

| 注解 | 关系 | 含义 |
| --- | --- | --- |
| `@Controller` | 元标注了 `@Component` | Web 控制器也是一个 Spring 组件。 |
| `@Service` | 元标注了 `@Component` | Service 层类也是一个 Spring 组件。 |
| `@Repository` | 元标注了 `@Component` | Repository 层类也是一个 Spring 组件。 |
| `@Configuration` | 元标注了 `@Component` | 配置类本身也会成为容器中的 bean。 |
| `@RestController` | 组合了 `@Controller` 和 `@ResponseBody` | 控制器方法默认直接返回响应体。 |
| `@GetMapping` | 组合了 `@RequestMapping(method = GET)` | 更具体的请求映射快捷注解。 |
| `@SpringBootApplication` | 组合了多个启动注解 | Boot 应用入口的聚合注解。 |

所以不要把它们理解成“父类/子类”，更准确的说法是：

- `@Controller` 不是 `@Component` 的子类。
- `@Controller` 是一个被 `@Component` 标注的注解。
- Spring 的扫描器会递归识别这些元注解。
- 组合注解本质上是为了把多个常用注解打包成一个更语义化的注解。

还要注意 Java 自带的 `@Inherited`。它名字里有“继承”，但含义不是“注解继承注解”，而是“某个类上的注解是否能被子类继承”。例如父类标了某个带 `@Inherited` 的注解，子类在特定反射查询场景下也能看到它。它和 `@Controller`、`@Service` 这类 Spring 组合注解不是一回事。

本仓库当前实现更简单：`@Controller`、`@Component`、`@Configuration` 是独立注解，没有做 Spring 那种元注解递归识别。因此 `HelloController` 同时标了：

```java
@Controller
@Component
@RequestMapping("/hello")
public class HelloController {
}
```

这里的含义是：

- `@Component`：让类被 IoC 容器扫描并注册成 bean。
- `@Controller`：让 `DispatcherServlet` 把这个 bean 当成 MVC 控制器解析。
- 真实 Spring 中通常只写 `@Controller` 就够了，因为它本身已经带有 `@Component` 语义。

## 2. 组件声明与扫描

| 注解 | 常见位置 | 作用 |
| --- | --- | --- |
| `@Component` | 类 | 标记普通组件，让容器扫描并注册为 bean。 |
| `@Controller` | 类 | 标记 Web 控制器，本质上也是一种组件。 |
| `@Service` | 类 | 标记业务服务类，语义上属于 service 层组件。 |
| `@Repository` | 类 | 标记数据访问组件，语义上属于 DAO / Repository 层。 |
| `@Configuration` | 类 | 标记配置类，通常用于声明 `@Bean` 方法。 |
| `@ComponentScan` | 配置类 | 指定组件扫描范围，真实 Spring 常用；本项目主要通过启动上下文指定扫描包。 |

示例：

```java
@Component(name = "userService")
public class UserService {
}
```

说明：

- `@Component` 解决“哪些类交给容器管理”的问题。
- `@Controller`、`@Service`、`@Repository` 是更有业务含义的组件注解，便于表达分层职责；在真实 Spring 中它们通常通过元注解获得 `@Component` 语义。
- 本仓库当前实现了 `@Component`、`@Controller` 和 `@Configuration`。

## 3. Bean 声明与配置

| 注解 | 常见位置 | 作用 |
| --- | --- | --- |
| `@Bean` | 方法 | 把方法返回值注册为容器中的 bean。 |
| `@Scope` | 类或方法 | 指定 bean 作用域，如 `singleton`、`prototype`。 |
| `@Lazy` | 类或方法 | 延迟创建 bean，首次使用时再实例化。 |
| `@Primary` | 类或方法 | 同类型存在多个候选 bean 时，优先选择当前 bean。 |

示例：

```java
@Configuration
public class AppConfig {

    @Bean
    public Greeter greeter() {
        return new Greeter("hello");
    }
}
```

说明：

- `@Component` 是“类本身被扫描后由容器反射创建”。
- `@Bean` 是“容器调用配置类方法，把返回值作为 bean”。
- 当第三方类无法直接加 `@Component` 时，常用 `@Bean` 注册。

## 4. 依赖注入

| 注解 | 常见位置 | 作用 |
| --- | --- | --- |
| `@Autowired` | 构造器、字段、方法、参数 | 按类型自动注入依赖。 |
| `@Qualifier` | 字段、参数、方法 | 与 `@Autowired` 配合，按名称指定候选 bean。 |
| `@Value` | 字段、参数 | 注入配置值或占位符解析结果。 |

示例：

```java
@Component
public class ZooKeeper {

    @Autowired
    @Qualifier("lion")
    private Animal animal;

    @Value("${server.port:8080}")
    private int port;
}
```

说明：

- `@Autowired` 通常先按类型找 bean。
- 如果同类型存在多个候选，可以用 `@Qualifier` 指定名称，或用 `@Primary` 标记默认候选。
- `@Value("${key:default}")` 常用于读取配置项，冒号后是默认值。

## 5. 生命周期

| 注解 | 常见位置 | 作用 |
| --- | --- | --- |
| `@PostConstruct` | 方法 | bean 创建并完成依赖注入后执行初始化逻辑。 |
| `@PreDestroy` | 方法 | bean 销毁前执行清理逻辑，真实 Spring 常用。 |

示例：

```java
@Component
public class DemoLifecycleBean {

    @PostConstruct
    public void init() {
        System.out.println("bean initialized");
    }
}
```

说明：

- `@PostConstruct` 适合做轻量初始化，例如校验配置、预热缓存、注册监听器。
- 销毁阶段在真实 Spring 中还可以通过 `DisposableBean`、`destroyMethod`、`@PreDestroy` 等方式扩展。

## 6. Web MVC

| 注解 | 常见位置 | 作用 |
| --- | --- | --- |
| `@Controller` | 类 | 声明 MVC 控制器。 |
| `@RequestMapping` | 类或方法 | 声明请求路径映射。 |
| `@GetMapping` | 方法 | `GET` 请求映射，等价于特定方法的 `@RequestMapping`。 |
| `@PostMapping` | 方法 | `POST` 请求映射。 |
| `@RequestParam` | 参数 | 绑定 query string 或表单参数。 |
| `@PathVariable` | 参数 | 绑定路径变量。 |
| `@RequestBody` | 参数 | 将请求体反序列化为对象。 |
| `@ResponseBody` | 方法或类 | 方法返回值直接写入 HTTP 响应体。 |
| `@RestController` | 类 | `@Controller` + `@ResponseBody` 的组合注解。 |

本仓库的 MVC 实现更精简，主要包含：

| 本项目注解 | 对应 Spring 常见概念 |
| --- | --- |
| `@Controller` | 控制器组件 |
| `@RequestMapping` | 请求路径映射 |
| `@ResponseBody` | 返回 JSON / 文本响应体 |
| `@Param` | 类似 `@RequestParam` 的参数绑定 |

示例：

```java
@Controller
@RequestMapping("/hello")
public class HelloController {

    @RequestMapping("/json")
    @ResponseBody
    public User helloJson(@Param("name") String name) {
        return new User(name);
    }
}
```

说明：

- 返回视图名时，DispatcherServlet 通常会解析模板并渲染 HTML。
- 标记 `@ResponseBody` 时，返回值会直接写入响应体，不再走视图解析。

## 7. Spring Boot 常见注解

| 注解 | 常见位置 | 作用 |
| --- | --- | --- |
| `@SpringBootApplication` | 启动类 | Spring Boot 应用入口组合注解。 |
| `@EnableAutoConfiguration` | 配置类 | 开启自动配置。 |
| `@ConfigurationProperties` | 配置类 | 将配置项批量绑定到对象。 |
| `@ConditionalOnClass` | 配置类或方法 | 类路径存在指定类时才生效。 |
| `@ConditionalOnMissingBean` | 配置类或方法 | 容器中缺少指定 bean 时才生效。 |

说明：

- `@SpringBootApplication` 通常等价于 `@SpringBootConfiguration`、`@EnableAutoConfiguration`、`@ComponentScan` 的组合。
- 自动配置的核心思想是“根据 classpath、配置项和容器中已有 bean 决定是否注册新的 bean”。
- 本仓库不是 Spring Boot 项目，因此这些注解主要用于对照学习。

## 8. AOP 与事务

| 注解 | 常见位置 | 作用 |
| --- | --- | --- |
| `@Aspect` | 类 | 声明切面类。 |
| `@Before` | 方法 | 目标方法执行前增强。 |
| `@After` | 方法 | 目标方法执行后增强。 |
| `@Around` | 方法 | 包裹目标方法执行，可控制是否继续调用。 |
| `@Transactional` | 类或方法 | 声明事务边界。 |

说明：

- AOP 常用于日志、监控、权限校验、事务等横切逻辑。
- `@Transactional` 通常基于 AOP 代理实现，方法调用进入代理后开启、提交或回滚事务。
- 本仓库中有 `@Log` 这类示例注解，可用于理解“标记方法并由后置处理器创建代理”的思路。

## 9. 测试常见注解

| 注解 | 常见位置 | 作用 |
| --- | --- | --- |
| `@SpringBootTest` | 测试类 | 启动完整 Spring Boot 测试上下文。 |
| `@WebMvcTest` | 测试类 | 只加载 MVC 相关组件，适合测试 controller。 |
| `@MockBean` | 字段 | 用 mock 对象替换容器中的 bean。 |
| `@TestConfiguration` | 测试配置类 | 为测试提供额外 bean 配置。 |

说明：

- 测试时不要一律使用完整上下文，能用切片测试时优先缩小加载范围。
- 本仓库尚未配置测试框架，新增自动化测试时可放在 `src/test/java`。

## 10. 常见组合关系

| 组合 | 含义 |
| --- | --- |
| `@Controller` + `@ResponseBody` | 控制器方法返回值直接作为响应体。 |
| `@RestController` | 等价于类级别的 `@Controller` + `@ResponseBody`。 |
| `@Autowired` + `@Qualifier` | 按类型注入时再用名称精确消歧。 |
| `@Configuration` + `@Bean` | 使用 Java 配置方式注册 bean。 |
| `@SpringBootApplication` | Spring Boot 启动类的组合注解。 |

## 11. 学习建议

理解 Spring 注解时，可以按下面的顺序拆解：

1. 这个注解标记在哪里：类、方法、字段还是参数。
2. 它在容器生命周期的哪个阶段被解析：扫描、注册 BeanDefinition、实例化、依赖注入、初始化、代理创建还是请求分发。
3. 它改变了什么行为：是否注册 bean、如何选择 bean、何时创建、如何映射请求、是否生成代理。
4. 它是否只是语义标记，还是会被某个后置处理器、DispatcherServlet、AOP 代理等基础设施真正消费。

在本仓库中，可以重点阅读这些类来对应注解行为：

- `ClassPathBeanDefinitionScanner`：扫描 `@Component` / `@Configuration`。
- `ConfigurationClassPostProcessor`：解析 `@Configuration` / `@Bean`。
- `DefaultListableBeanFactory`：处理 `@Autowired`、`@Qualifier`、`@Primary`、`@Value`、`@PostConstruct` 等核心逻辑。
- `DispatcherServlet`：处理 `@Controller`、`@RequestMapping`、`@ResponseBody`、`@Param`。
