package tech.insight.spring;

import tech.insight.spring.beans.ApplicationContext;
import tech.insight.spring.context.AnnotationServletWebApplicationContext;

/**
 * 启动入口。
 *
 * <p>容器的启动全部收敛到 {@link ApplicationContext#refresh()} 模板方法里。
 * 这里只负责选择上下文类型(带内嵌 Tomcat 的 Web 上下文)并注册关闭钩子。
 *
 * @author gongxuanzhangmelt@gmail.com
 **/
public class Main {
    public static void main(String[] args) throws Exception {
        ApplicationContext context =
            new AnnotationServletWebApplicationContext("tech.insight.spring");
        context.registerShutdownHook();

        // 演示 @Lazy + @Scope("prototype"):上面启动日志里不会出现 PrototypeBean 的实例化,
        // 直到这里首次 getBean 才创建,且两次取到的是不同实例。
        System.out.println("=== 首次 getBean(PrototypeBean) ===");
        Object p1 = context.getBean("PrototypeBean");
        System.out.println("=== 再次 getBean(PrototypeBean) ===");
        Object p2 = context.getBean("PrototypeBean");
        System.out.println("两次原型是否同一实例: " + (p1 == p2));

        // 演示 AOP + 循环依赖:B 注入的 A 应是代理,且与 getBean(serviceA) 是同一对象。
        Object a = context.getBean("serviceA");
        tech.insight.spring.sub.BService b =
            (tech.insight.spring.sub.BService) context.getBean("bService");
        System.out.println("getBean(A) 是代理: " + a.getClass().getName().contains("Proxy"));
        System.out.println("B 持有的 A == getBean(A): " + (b.getServiceA() == a));
        System.out.println("调用代理方法:");
        ((tech.insight.spring.sub.ServiceA) a).work();

        // 演示 i18n(MessageSource):同一 code 按 locale 解析到不同语言,占位符 {0} 被填充。
        System.out.println("[i18n] en -> "
            + context.getMessage("greeting", new Object[]{"Tom"}, null, java.util.Locale.ENGLISH));
        System.out.println("[i18n] zh -> "
            + context.getMessage("greeting", new Object[]{"小明"}, null, java.util.Locale.SIMPLIFIED_CHINESE));
        System.out.println("[i18n] 缺失 code 回退默认 -> "
            + context.getMessage("not.exist", null, "fallback-default", java.util.Locale.ENGLISH));
    }
}
