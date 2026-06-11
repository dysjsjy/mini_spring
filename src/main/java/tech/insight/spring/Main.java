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
    }
}
