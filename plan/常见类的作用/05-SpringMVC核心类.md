# 05. Spring MVC 核心类

这一组类回答的是：一个 HTTP 请求进入 Spring MVC 后，如何找到处理方法、解析参数、处理返回值、渲染视图或写 JSON。

## `DispatcherServlet`

`DispatcherServlet` 是 Spring MVC 前端控制器，所有请求先进入它，再分发给具体处理器。

考核重点：

- 前端控制器模式。
- 请求如何经过 HandlerMapping、HandlerAdapter、Controller、ViewResolver。
- 异常解析、拦截器、消息转换器都接在这条链路上。

本项目对应：

- `src/main/java/tech/insight/spring/web/DispatcherServlet.java`

一句话表达：

> `DispatcherServlet` 是 MVC 请求分发总入口，自己不处理业务，只组织整条请求处理流水线。

## `HandlerMapping`

`HandlerMapping` 负责根据请求找到 handler 和拦截器链。

考核重点：

- URL 到 controller 方法的映射不是 DispatcherServlet 自己硬编码的。
- `RequestMappingHandlerMapping` 负责处理 `@RequestMapping` 风格的方法。
- 返回的通常是 handler execution chain，不只是一个方法。

本项目对应：

- `src/main/java/tech/insight/spring/web/WebHandler.java`
- `src/main/java/tech/insight/spring/web/RequestMapping.java`

一句话表达：

> `HandlerMapping` 解决“这个请求该交给谁处理”的问题。

## `HandlerAdapter`

`HandlerAdapter` 负责以统一方式调用不同类型的 handler。

考核重点：

- 为什么找到 handler 后还需要 adapter。
- 注解 controller 方法需要参数解析、返回值处理，所以不能直接反射一把梭。
- `RequestMappingHandlerAdapter` 是注解 MVC 的关键适配器。

本项目对应：

- `src/main/java/tech/insight/spring/web/DispatcherServlet.java`
- `src/main/java/tech/insight/spring/web/WebHandler.java`

一句话表达：

> `HandlerAdapter` 解决“找到 handler 后怎么调用它”的问题。

## `HandlerMethod`

`HandlerMethod` 封装 controller bean、目标方法、参数信息。

考核重点：

- MVC 最终调用的是 bean 上的某个方法，不只是类。
- 参数解析和返回值处理都依赖方法元数据。
- 与反射 `Method` 相比，它保留了 Spring bean 上下文。

本项目用 `WebHandler` 简化表达了类似概念。

一句话表达：

> `HandlerMethod` 是“哪个 bean 的哪个方法处理请求”的完整描述。

## `HandlerMethodArgumentResolver`

它负责解析 controller 方法参数，例如 `@RequestParam`、`@PathVariable`、`@RequestBody`、`HttpServletRequest`。

考核重点：

- MVC 参数解析是策略链，不是写死在 DispatcherServlet。
- 新增自定义参数注解时通常扩展这个接口。
- 参数解析常和类型转换、数据绑定、消息转换器协作。

本项目对应：

- `src/main/java/tech/insight/spring/web/Param.java`
- `src/main/java/tech/insight/spring/web/DispatcherServlet.java`

一句话表达：

> 参数解析器把 HTTP 请求里的数据转换成 controller 方法需要的 Java 参数。

## `HandlerMethodReturnValueHandler`

它负责处理 controller 方法返回值，例如视图名、`ModelAndView`、`@ResponseBody`、异步返回值。

考核重点：

- 返回字符串可能是视图名，也可能是响应体，取决于注解和处理器。
- `@ResponseBody` 会走消息转换器。
- `ModelAndView` 会进入视图解析。

本项目对应：

- `src/main/java/tech/insight/spring/web/ModelAndView.java`
- `src/main/java/tech/insight/spring/web/ResponseBody.java`
- `src/main/java/tech/insight/spring/web/DispatcherServlet.java`

一句话表达：

> 返回值处理器决定 controller 的返回值最终变成 HTML、JSON、文本还是异步结果。

## `HttpMessageConverter`

`HttpMessageConverter` 负责 HTTP body 和 Java 对象之间的转换。

考核重点：

- `@RequestBody` 读请求体，`@ResponseBody` 写响应体。
- JSON 通常由 Jackson 对应的 converter 处理。
- `Content-Type` 和 `Accept` 会影响 converter 选择。

本项目中 JSON 输出是简化实现，可在 `DispatcherServlet` 中对照。

一句话表达：

> `HttpMessageConverter` 是 MVC 里对象和 HTTP body 互转的策略接口。

## `ModelAndView` / `ViewResolver`

`ModelAndView` 表示模型和视图名，`ViewResolver` 把逻辑视图名解析成真正的视图。

考核重点：

- 返回页面和返回 JSON 是两条不同路径。
- 视图解析不应该混在 controller 业务逻辑里。
- 模板引擎、JSP、静态资源都有不同视图解析策略。

本项目对应：

- `src/main/java/tech/insight/spring/web/ModelAndView.java`
- `src/main/resources/index.html`

一句话表达：

> `ModelAndView` 携带页面数据，`ViewResolver` 决定逻辑视图名最终渲染哪个页面。

## `HandlerInterceptor`

`HandlerInterceptor` 是 MVC 拦截器，提供 handler 调用前、调用后、完成后的扩展点。

考核重点：

- 拦截器作用在 MVC 层，过滤器作用在 Servlet 容器层。
- `preHandle()` 返回 false 可以中断处理链。
- 常用于鉴权、日志、Trace、Locale、灰度标记。

一句话表达：

> `HandlerInterceptor` 是 DispatcherServlet 调用 handler 前后的 MVC 扩展点。

## `HandlerExceptionResolver`

`HandlerExceptionResolver` 负责把异常解析成响应。

考核重点：

- controller 抛异常后不应该直接暴露堆栈。
- `@ExceptionHandler`、`@ControllerAdvice` 都会接入异常解析体系。
- REST API 和页面应用的异常响应策略不同。

一句话表达：

> `HandlerExceptionResolver` 把异常从 Java 调用失败转换成可控的 HTTP 响应。

## 本节高频问题

1. `DispatcherServlet` 为什么不直接调用 controller 方法？
2. `HandlerMapping` 和 `HandlerAdapter` 分别解决什么问题？
3. `@ResponseBody` 最终为什么会走 `HttpMessageConverter`？
4. 参数绑定失败、业务异常、返回 JSON 分别由哪些组件处理？
5. 拦截器和过滤器的边界是什么？
