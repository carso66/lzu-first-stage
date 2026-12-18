# Spring MVC 拦截器与 WebMvcConfigurer 四问

## 一、为什么在 WebMvcConfig 中注册拦截器，Controller 方法执行前就会触发它？

Tomcat 等 Servlet 容器负责接收网络连接。Spring MVC 是 Spring 处理 Web 请求的框架，负责把请求分派给对应的 Controller 方法，并协调参数解析、方法调用和响应处理。

**启动时注册。** Spring 容器负责创建和管理 Controller、配置类等 Bean。拦截器也可以交给容器管理，但仅把它声明为 Bean，MVC 还不知道它要拦截哪些请求。`WebMvcConfig` 实现了 `WebMvcConfigurer` 接口并注册为 Bean 后，Spring MVC 会在初始化时调用它的 `addInterceptors` 方法，取得拦截器及其路径规则。

**请求时执行。** `DispatcherServlet` 通过 `HandlerMapping` 找到目标方法，并取得包含目标方法和匹配拦截器的执行链。它先调用链中各拦截器的 `preHandle`，全部返回 `true` 后，再通过 `HandlerAdapter` 调用 Controller 方法。执行顺序由 Spring MVC 的请求分派流程决定。

## 二、新增一个类，要满足什么条件才会经过已有拦截器？

以新增 Controller 为例，需要满足三个条件。

1. **能被识别。** 类已注册为 Spring Bean，通常在组件扫描范围内标注 `@Controller` 或 `@RestController`。
2. **能匹配请求。** 请求通过 Spring MVC 分派，路径和 HTTP 方法等条件能匹配到该类的处理方法。
3. **能匹配拦截规则。** 请求路径命中拦截器的包含范围，并且未命中排除规则。

例如，拦截范围为 `/orders/**`，排除 `/orders/help`。同一个 Controller 里，访问 `GET /orders/42` 会进入拦截器，访问 `GET /orders/help` 会跳过它。直接调用普通 Java 方法不会触发 MVC 请求分派。

## 三、拦截器是什么？

拦截器是 Spring MVC 在请求处理过程中回调的组件。实现 `HandlerInterceptor` 后，可以在多个接口中统一执行登录检查、耗时统计和资源清理。

| 回调方法 | 执行时机 | 典型用途 |
| --- | --- | --- |
| `preHandle` | 已找到处理器，尚未调用它 | 返回 `true` 继续，返回 `false` 中止执行链 |
| `postHandle` | 处理器正常返回后，视图渲染前 | 给页面模型补充公共数据 |
| `afterCompletion` | 本次请求处理结束时 | 释放资源，清理当前线程保存的用户信息 |

在普通同步请求中，只有自身 `preHandle` 成功返回 `true` 的拦截器才会收到 `afterCompletion` 回调。若登录检查失败，拦截器可以先写入 HTTP `401` 再返回 `false`。其中 `401` 由拦截器设置，`false` 负责中止执行链。

## 四、WebMvcConfigurer 定义了哪些功能？每个方法怎么用？

Spring MVC 6.1.15 的 `WebMvcConfigurer` 提供 18 个默认方法。它们让开发者在 MVC 初始化时定制规则，按需重写即可。下表按一次请求涉及的功能列出各示例。

| 配置范围 | 方法 |
| --- | --- |
| 路由与请求处理 | `configurePathMatch`、`addInterceptors`、`addCorsMappings`、`configureAsyncSupport` |
| 参数、返回值与校验 | `addFormatters`、`addArgumentResolvers`、`addReturnValueHandlers`、`getValidator`、`getMessageCodesResolver` |
| 内容协商与消息转换 | `configureContentNegotiation`、`configureMessageConverters`、`extendMessageConverters` |
| 异常处理 | `configureHandlerExceptionResolvers`、`extendHandlerExceptionResolvers` |
| 静态资源与页面 | `addResourceHandlers`、`configureDefaultServletHandling`、`addViewControllers`、`configureViewResolvers` |

下面各例独立使用。将所选示例的全部内容放入配置类的花括号内，按文末清单导入所需类型。示例中的 `record` 是 Java 数据类，和方法一起放在配置类中。

```java
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {
    // 放入某一个示例
}
```

### 1. configurePathMatch 统一添加路径前缀

给所有标注 `@RestController` 的类添加 `/v1` 前缀。原来映射到 `GET /orders` 的接口，配置后通过 `GET /v1/orders` 访问。

```java
@Override
public void configurePathMatch(PathMatchConfigurer configurer) {
    configurer.addPathPrefix("/v1",
            HandlerTypePredicate.forAnnotation(RestController.class));
}
```

### 2. addInterceptors 注册拦截器

给订单接口的响应添加 `X-Module` 标记。访问 `GET /orders/42` 时，响应头里会出现 `X-Module: orders`。访问 `GET /orders/help` 时，这个拦截器会被跳过。

```java
@Override
public void addInterceptors(InterceptorRegistry registry) {
    HandlerInterceptor marker = new HandlerInterceptor() {
        @Override
        public boolean preHandle(HttpServletRequest request,
                                 HttpServletResponse response,
                                 Object handler) {
            response.setHeader("X-Module", "orders");
            return true;
        }
    };

    registry.addInterceptor(marker)
            .addPathPatterns("/orders/**")
            .excludePathPatterns("/orders/help");
}
```

### 3. addCorsMappings 配置跨域访问

允许运行在 `http://localhost:5173` 的前端页面跨域读取订单接口。该规则允许的请求方法为 `GET`。

```java
@Override
public void addCorsMappings(CorsRegistry registry) {
    registry.addMapping("/orders/**")
            .allowedOrigins("http://localhost:5173")
            .allowedMethods("GET");
}
```

### 4. configureAsyncSupport 设置异步请求超时

将 MVC 异步请求的默认超时设为 5 秒。例如 Controller 返回 `Callable<String>` 时，异步等待超过 5 秒会进入超时处理流程。普通同步方法的执行时间由其他机制控制。

```java
@Override
public void configureAsyncSupport(AsyncSupportConfigurer configurer) {
    configurer.setDefaultTimeout(5_000L);
}
```

### 5. addFormatters 转换请求参数

把查询参数 `?month=2026-12` 转成 `YearMonth`。Controller 可直接用 `@RequestParam("month") YearMonth month` 接收，得到 2026 年 12 月。

```java
@Override
public void addFormatters(FormatterRegistry registry) {
    registry.addConverter(String.class, YearMonth.class, YearMonth::parse);
}
```

### 6. addArgumentResolvers 自定义 Controller 参数解析

将请求头 `X-Client-Name` 封装成 `ClientName`。Controller 声明一个 `ClientName client` 参数，传入请求头 `X-Client-Name: mobile` 时，`client.value()` 就是 `mobile`。

```java
record ClientName(String value) {}

@Override
public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
    resolvers.add(new HandlerMethodArgumentResolver() {
        @Override
        public boolean supportsParameter(MethodParameter parameter) {
            return parameter.getParameterType() == ClientName.class;
        }

        @Override
        public Object resolveArgument(MethodParameter parameter,
                                      ModelAndViewContainer container,
                                      NativeWebRequest request,
                                      WebDataBinderFactory binderFactory) {
            return new ClientName(request.getHeader("X-Client-Name"));
        }
    });
}
```

### 7. addReturnValueHandlers 自定义返回值处理

让普通 `@Controller` 方法返回 `new PageTitle("订单列表")` 时，自动选择 `orders` 视图，并向模型写入 `title`。这个示例用于页面渲染，方法上省去 `@ResponseBody`，避免返回值先被内置响应体处理器接收。

```java
record PageTitle(String text) {}

@Override
public void addReturnValueHandlers(List<HandlerMethodReturnValueHandler> handlers) {
    handlers.add(new HandlerMethodReturnValueHandler() {
        @Override
        public boolean supportsReturnType(MethodParameter type) {
            return type.getParameterType() == PageTitle.class;
        }

        @Override
        public void handleReturnValue(Object value, MethodParameter type,
                                      ModelAndViewContainer container,
                                      NativeWebRequest request) {
            container.setViewName("orders");
            if (value instanceof PageTitle title) {
                container.addAttribute("title", title.text());
            }
        }
    });
}
```

### 8. getValidator 提供全局校验器

为 MVC 提供支持 Jakarta Bean Validation 的校验器。假设 Controller 参数为 `@Valid @RequestBody OrderForm form`，提交 `{"quantity":0}` 时，`@Min(1)` 会产生校验错误。运行时需要 Hibernate Validator 等校验实现。

```java
record OrderForm(@Min(1) int quantity) {}

@Bean
@Override
public LocalValidatorFactoryBean getValidator() {
    return new LocalValidatorFactoryBean();
}
```

### 9. getMessageCodesResolver 定制校验错误码

给数据绑定错误码加上 `shop.` 前缀。例如表单对象 `orderForm` 的整数字段 `quantity` 收到字符串 `abc`，生成的候选错误码中会包含 `shop.typeMismatch.orderForm.quantity`。消息资源文件可以用这个键配置中文提示。

```java
@Override
public MessageCodesResolver getMessageCodesResolver() {
    DefaultMessageCodesResolver resolver = new DefaultMessageCodesResolver();
    resolver.setPrefix("shop.");
    return resolver;
}
```

### 10. configureContentNegotiation 配置内容协商

让客户端通过查询参数选择响应格式。对支持 JSON 输出的接口，请求 `GET /orders/42?format=json` 时，MVC 会把 `json` 解析为 `application/json`，再选择能写出这种格式的消息转换器。

```java
@Override
public void configureContentNegotiation(ContentNegotiationConfigurer configurer) {
    configurer.favorParameter(true)
            .parameterName("format")
            .mediaType("json", MediaType.APPLICATION_JSON);
}
```

### 11. configureMessageConverters 配置消息转换器列表

在只收发纯文本的 MVC 示例中，注册一个使用 UTF-8 的字符串转换器。支持 `text/plain` 的接口就能把请求体中的“订单已创建”读成 `String`。

```java
@Override
public void configureMessageConverters(List<HttpMessageConverter<?>> converters) {
    converters.add(new StringHttpMessageConverter(StandardCharsets.UTF_8));
}
```

Spring MVC 在该配置阶段结束时检查列表，若列表为空才补充框架默认转换器。Spring Boot 的自动配置也可能向同一列表添加转换器，最终内容取决于所有配置。

### 12. extendMessageConverters 调整已有消息转换器

在已有转换器中找到字符串转换器，统一设置默认字符集。返回纯文本且响应媒体类型没有显式指定字符集时，按 UTF-8 写出。

```java
@Override
public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
    for (HttpMessageConverter<?> converter : converters) {
        if (converter instanceof StringHttpMessageConverter textConverter) {
            textConverter.setDefaultCharset(StandardCharsets.UTF_8);
        }
    }
}
```

### 13. configureHandlerExceptionResolvers 配置异常解析器列表

在精简的 MVC 应用中显式注册 `ResponseStatusExceptionResolver`。当处理方法抛出 `new ResponseStatusException(HttpStatus.NOT_FOUND)` 时，该解析器把响应状态设为 `404`。

```java
@Override
public void configureHandlerExceptionResolvers(List<HandlerExceptionResolver> resolvers) {
    resolvers.add(new ResponseStatusExceptionResolver());
}
```

和消息转换器类似，配置阶段结束时列表已有内容，MVC 就会跳过整套默认异常解析器的自动添加。需要保留现有处理能力并增加一条规则时，可用下一种方法。

### 14. extendHandlerExceptionResolvers 为已有异常处理增加规则

在已有列表最前面添加一条规则。遇到 `OrderClosedException` 返回 `409`，其他异常交给后续解析器。空的 `ModelAndView` 表示异常已处理，无需渲染页面。

```java
static class OrderClosedException extends RuntimeException {}

@Override
public void extendHandlerExceptionResolvers(List<HandlerExceptionResolver> resolvers) {
    resolvers.add(0, (request, response, handler, exception) -> {
        if (exception instanceof OrderClosedException) {
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            return new ModelAndView();
        }
        return null;
    });
}
```

### 15. addResourceHandlers 映射静态资源

把 `/assets/**` 映射到类路径下的 `public` 目录。例如文件位于 `src/main/resources/public/logo.png`，启动后可通过 `GET /assets/logo.png` 读取。

```java
@Override
public void addResourceHandlers(ResourceHandlerRegistry registry) {
    registry.addResourceHandler("/assets/**")
            .addResourceLocations("classpath:/public/");
}
```

### 16. configureDefaultServletHandling 委托容器处理静态文件

适用于已注册默认 Servlet 的容器，且 `DispatcherServlet` 映射到 `/` 的场景。若 Web 应用根目录存在 `manual.pdf`，且没有更高优先级的 MVC 映射接收 `GET /manual.pdf`，就转发给容器的默认 Servlet 读取。

```java
@Override
public void configureDefaultServletHandling(DefaultServletHandlerConfigurer configurer) {
    configurer.enable();
}
```

### 17. addViewControllers 直接把路径映射到视图

为无需执行业务逻辑的帮助页注册映射。访问 `GET /help` 时，MVC 直接选择名为 `help` 的视图，交给视图解析器查找页面。

```java
@Override
public void addViewControllers(ViewControllerRegistry registry) {
    registry.addViewController("/help").setViewName("help");
}
```

### 18. configureViewResolvers 把视图名解析为页面

在支持 JSP 的 Web 应用中，给视图名加上目录前缀和文件后缀。配合上一例，视图名 `help` 会解析为 `/WEB-INF/views/help.jsp`。

```java
@Override
public void configureViewResolvers(ViewResolverRegistry registry) {
    registry.jsp("/WEB-INF/views/", ".jsp");
}
```

## 附录　示例所用的 Java 类型

以下导入语句供各示例共用，放在配置类声明之前。示例按 Java 17 及以上版本编写。

```java
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.Min;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.MethodParameter;
import org.springframework.format.FormatterRegistry;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.validation.DefaultMessageCodesResolver;
import org.springframework.validation.MessageCodesResolver;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.HandlerTypePredicate;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.HandlerMethodReturnValueHandler;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.config.annotation.*;
import org.springframework.web.servlet.mvc.annotation.ResponseStatusExceptionResolver;
```
