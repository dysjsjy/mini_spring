# 阶段 7 ~ 9:事件机制 + Web 容器接入 onRefresh + 优雅关闭

> 这三步补齐 ApplicationContext 相对 BeanFactory 的"企业级"能力,并把
> Tomcat 的启动从"蹭 @PostConstruct"改成 Spring 的正规扩展点。

---

## 阶段 7:事件机制(ApplicationEvent / Listener / Multicaster)

**目的**:复刻 Spring 的事件发布-订阅模型,让 `refresh()` 第 7、9、11 步
(initApplicationEventMulticaster / registerListeners / finishRefresh)
真正有内容。

### 新增类型
```java
public abstract class ApplicationEvent {              // 事件基类
    private final Object source;
    public ApplicationEvent(Object source) { this.source = source; }
}
public interface ApplicationListener<E extends ApplicationEvent> {
    void onApplicationEvent(E event);
}
public interface ApplicationEventPublisher {
    void publishEvent(ApplicationEvent event);
}
public interface ApplicationEventMulticaster {
    void addApplicationListener(ApplicationListener<?> listener);
    void multicastEvent(ApplicationEvent event);
}
```

### 内建事件
- `ContextRefreshedEvent`:在 `finishRefresh()` 里发布(容器就绪)。
- `ContextClosedEvent`:在 `close()` 里发布(容器关闭)。

### 接入 refresh
- 第 7 步 `initApplicationEventMulticaster`:创建一个
  `SimpleApplicationEventMulticaster` 放进容器。
- 第 9 步 `registerListeners`:扫描所有 `ApplicationListener` 类型的 bean,
  注册到 multicaster。
- `AbstractApplicationContext` 实现 `ApplicationEventPublisher`,
  `publishEvent` 委托给 multicaster。

### 示例 Listener
- `StartupLoggingListener implements ApplicationListener<ContextRefreshedEvent>`:
  收到事件后打印"容器启动完成,共 X 个单例,耗时 Y ms"。

> **面试点**:事件机制是**观察者模式**;`@EventListener` 注解底层由
> `EventListenerMethodProcessor`(一个 BPP)解析;事件默认同步发布,可配
> `taskExecutor` 改异步;`ContextRefreshedEvent` 是 SpringBoot 里很多
> "启动后执行"逻辑的挂载点。

---

## 阶段 8:Tomcat 改由 onRefresh() 启动(对齐 SpringBoot Web 容器)

**目的**:现在 `TomcatServer` 靠 `@PostConstruct` 顺带启动,纯属"搭便车"。
真 Spring 里,内嵌 Web 服务器由 `ServletWebServerApplicationContext.onRefresh()`
创建并启动。我们复刻这个扩展点。

### 改动
- 新增 `AnnotationServletWebApplicationContext extends AbstractApplicationContext`,
  覆盖 `onRefresh()`:在这里创建并启动 Tomcat、注册 `DispatcherServlet`。
- `Main` 改用这个 Web 上下文。
- `TomcatServer` 里 `@PostConstruct start()` 的逻辑迁移到 `onRefresh()`;
  `TomcatServer` 可保留为一个被 onRefresh 调用的辅助 bean,或直接并入。
- `DispatcherServlet` 收集 handler 的逻辑保持(它作为 BPP 的
  `afterInitializeBean` 仍然合理)。

> **面试点**:
> - 为什么是 `onRefresh` 而不是 `finishRefresh`?因为 Web 服务器要在
>   "单例都还没创建完"之前就准备好上下文,但**真正开始接收请求**是在
>   `finishRefresh` 之后(SpringBoot 在 `finishRefresh` 里
>   `startWebServer` 真正 start)。可在计划里二选一:简单做就在 onRefresh
>   里直接 start;讲究做就 onRefresh 里 create、finishRefresh 里 start,
>   更贴源码。**推荐后者**,正好讲清楚这个细节。
> - DispatcherServlet 是整个 MVC 的前端控制器,handlerMapping 的建立发生
>   在容器启动期(我们用 BPP 收集,Spring 用 `initHandlerMappings`)。

---

## 阶段 9:优雅关闭 + 注册 ShutdownHook

**目的**:补上容器生命周期的另一半 —— 关闭。面试问"容器关闭流程"时有料。

### 改动
- `AbstractApplicationContext.close()`:
  1. 发布 `ContextClosedEvent`;
  2. 调用所有单例的销毁回调(`DisposableBean.destroy()` → destroy-method);
  3. 停止 Tomcat(Web 上下文覆盖一个 `onClose()` 钩子);
  4. 清空单例池。
- `registerShutdownHook()`:`Runtime.getRuntime().addShutdownHook(...)`,
  JVM 退出时自动 close。`Main` 里调用一次。

> **面试点**:销毁顺序与创建相反;`@PreDestroy` / `DisposableBean` /
> destroy-method 三种销毁方式;prototype bean 不受容器管理销毁(容器不持有
> 它的引用,所以不会调它的销毁回调)。

---

## 可选阶段 10:Environment / @Value(锦上添花)

若时间充裕,补一个极简 `Environment`:
- 启动时读 `application.properties` 到 `PropertySource`;
- 写一个 `PropertyPlaceholderBeanFactoryPostProcessor`(BFPP!)把
  BeanDefinition 里的 `${...}` 占位符替换掉,或支持 `@Value` 字段注入。

这能让"BFPP 的真实用途"和"配置加载"两个考点都落地。属于加分项,不阻塞主线。
