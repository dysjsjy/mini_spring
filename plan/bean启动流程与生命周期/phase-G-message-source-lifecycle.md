# 阶段 G:MessageSource / Lifecycle / SmartLifecycle

> 价值 ★ - 这部分不是最高频八股,但能把 `refresh()` 第 7、12 步讲完整,也能让
> 内嵌 Tomcat 的启停更贴近真 Spring Boot。

---

## 目标

补齐两条在二期前半段仍然缺席的基础设施链路:

1. `initMessageSource()`
   让 `ApplicationContext` 自身具备 i18n 能力,支持按 `Locale` 读取
   `messages.properties` / `messages_zh_CN.properties`。
2. `LifecycleProcessor`
   让 `finishRefresh()` 不再直接硬编码启动 Tomcat,而是统一驱动所有
   `SmartLifecycle`;关闭时按相反顺序 stop。

---

## 当前实现

### 1. MessageSource 接到 refresh 第 7 步

- 新增 `context/MessageSource` 接口,对齐 Spring 的 `getMessage(...)` 门面。
- `AbstractApplicationContext#initMessageSource()`:
  - 若容器里存在名为 `messageSource` 的 bean,且实现了 `MessageSource`,就直接采用。
  - 否则回退到 `DelegatingMessageSource`,行为是 `defaultMessage != null ? defaultMessage : code`。
- 示例 bean `sub/DemoMessageSource` 继承 `ResourceBundleMessageSource("messages")`,
  真实读取 `src/main/resources/messages.properties` 与 `messages_zh_CN.properties`。

### 2. LifecycleProcessor 接到 finishRefresh / close

- 新增 `Lifecycle`、`SmartLifecycle`、`LifecycleProcessor` 与 `DefaultLifecycleProcessor`。
- `AbstractApplicationContext#finishRefresh()` 现在执行:
  1. `initLifecycleProcessor()`
  2. `lifecycleProcessor.onRefresh()`
  3. `publishEvent(new ContextRefreshedEvent(this))`
- `AbstractApplicationContext#close()` 现在执行:
  1. `publishEvent(new ContextClosedEvent(this))`
  2. `lifecycleProcessor.onClose()`
  3. `destroyBeans()`

### 3. Web 容器改成 SmartLifecycle 驱动

- `AnnotationServletWebApplicationContext#onRefresh()` 只创建并配置 Tomcat,不调用 `start()`。
- `finishRefresh()` 里完成 `DispatcherServlet` 映射后,把 Tomcat 包装成
  `WebServerStartStopLifecycle`,注册为手动单例。
- `WebServerStartStopLifecycle#getPhase()` 返回 `Integer.MAX_VALUE`,因此:
  - 启动时它最后一个 start
  - 关闭时它第一个 stop

### 4. `server.port` 从 Environment 解析

- Web 上下文默认构造不再把端口写死在代码里。
- `AnnotationServletWebApplicationContext#resolveServerPort()` 通过
  `Environment.resolvePlaceholders("${server.port:8080}")` 取端口。
- 优先级与 `StandardEnvironment` 一致:系统属性优先,`application.properties` 次之。

---

## 验收标准

1. `context.getMessage("greeting", new Object[]{"Tom"}, null, Locale.ENGLISH)`
   返回 `Hello, Tom! Welcome to mini-spring.`。
2. `context.getMessage("greeting", new Object[]{"小明"}, null, Locale.SIMPLIFIED_CHINESE)`
   返回中文消息。
3. `DemoLifecycleBean.start()` 在 `finishRefresh()` 末尾被调用,关闭时执行 `stop()`。
4. Tomcat 通过 `WebServerStartStopLifecycle` 启停,而不是 `finishRefresh()` 直接 `tomcat.start()`。
5. 设置系统属性 `server.port` 后,Web 上下文按该端口启动。

---

## 对应 Spring 源码

- `AbstractApplicationContext#initMessageSource`
- `DelegatingMessageSource`
- `AbstractApplicationContext#initLifecycleProcessor`
- `DefaultLifecycleProcessor`
- `ServletWebServerApplicationContext#createWebServer`
- `WebServerStartStopLifecycle`
