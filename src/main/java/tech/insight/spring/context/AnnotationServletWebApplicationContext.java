package tech.insight.spring.context;

import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;
import org.slf4j.bridge.SLF4JBridgeHandler;
import tech.insight.spring.beans.ClassPathBeanDefinitionScanner;
import tech.insight.spring.beans.ConfigurableListableBeanFactory;
import tech.insight.spring.beans.DefaultListableBeanFactory;
import tech.insight.spring.web.DispatcherServlet;

import java.io.File;
import java.util.logging.LogManager;

/**
 * 内嵌 Web 服务器(Tomcat)的应用上下文。
 * 对应 Spring Boot 的 {@code ServletWebServerApplicationContext}。
 *
 * <p>面试点:内嵌 Tomcat 的生命周期对齐 refresh 的扩展点 ——
 * 在 {@link #onRefresh()}(第 8 步)创建服务器,在 {@link #finishRefresh()}
 * (第 11 步,此时 DispatcherServlet 已收集好 handler)真正 start 开始接收请求。
 *
 * @author mini-spring
 **/
public class AnnotationServletWebApplicationContext extends AbstractApplicationContext {

    private final String basePackage;
    private final int port;
    private Tomcat tomcat;

    public AnnotationServletWebApplicationContext(String basePackage) throws Exception {
        this(basePackage, 8080);
    }

    public AnnotationServletWebApplicationContext(String basePackage, int port) throws Exception {
        this.basePackage = basePackage;
        this.port = port;
        refresh();
    }

    @Override
    protected ConfigurableListableBeanFactory obtainFreshBeanFactory() throws Exception {
        DefaultListableBeanFactory beanFactory = new DefaultListableBeanFactory();
        new ClassPathBeanDefinitionScanner(beanFactory).scan(basePackage);
        // 注册内置 BFPP:解析 @Configuration / @Bean(对齐 Spring 的内置后置处理器)
        tech.insight.spring.BeanDefinition configPP = new tech.insight.spring.BeanDefinition(
            tech.insight.spring.beans.ConfigurationClassPostProcessor.class);
        beanFactory.registerBeanDefinition(configPP.getName(), configPP);
        return beanFactory;
    }

    /** 第 8 步:创建并配置 Tomcat,但还不 start。 */
    @Override
    protected void onRefresh() throws Exception {
        LogManager.getLogManager().reset();
        SLF4JBridgeHandler.removeHandlersForRootLogger();
        SLF4JBridgeHandler.install();
        this.tomcat = new Tomcat();
        this.tomcat.setPort(port);
        this.tomcat.getConnector();
    }

    /** 第 11 步:此时单例已创建完毕,DispatcherServlet 已收集好 handler,真正 start。 */
    @Override
    protected void finishRefresh() throws Exception {
        DispatcherServlet dispatcherServlet = getBean(DispatcherServlet.class);
        String contextPath = "";
        String docBase = new File(".").getAbsolutePath();
        Context context = tomcat.addContext(contextPath, docBase);
        tomcat.addServlet(contextPath, "dispatcherServlet", dispatcherServlet);
        context.addServletMappingDecoded("/*", "dispatcherServlet");
        tomcat.start();
        System.out.println("tomcat start...  port :" + port);

        // 发布 ContextRefreshedEvent(父类逻辑)
        super.finishRefresh();
    }

    /** 关闭时停止 Tomcat。 */
    @Override
    protected void onClose() throws Exception {
        if (this.tomcat != null) {
            this.tomcat.stop();
            this.tomcat.destroy();
            System.out.println("tomcat stopped");
        }
    }
}
