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
 * 在 {@link #onRefresh()}(第 9 步)创建并配置服务器,在 {@link #finishRefresh()}
 * (第 12 步,此时 DispatcherServlet 已收集好 handler)把它包装成
 * {@link WebServerStartStopLifecycle} 注册进容器,真正的 {@code start()} 交给
 * {@code LifecycleProcessor} 统一驱动(对齐 Spring Boot)。
 *
 * @author mini-spring
 **/
public class AnnotationServletWebApplicationContext extends AbstractApplicationContext {

    /** 内嵌容器生命周期 bean 的约定名。 */
    public static final String WEB_SERVER_LIFECYCLE_BEAN_NAME = "webServerStartStop";

    private final String basePackage;
    private final Integer portOverride;
    private int port;
    private Tomcat tomcat;

    public AnnotationServletWebApplicationContext(String basePackage) throws Exception {
        this.basePackage = basePackage;
        this.portOverride = null;
        refresh();
    }

    public AnnotationServletWebApplicationContext(String basePackage, int port) throws Exception {
        this.basePackage = basePackage;
        this.portOverride = port;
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
        // 注册内置 AOP BPP:解析 @Aspect 并为命中切点的 bean 创建代理。
        tech.insight.spring.BeanDefinition aopCreator = new tech.insight.spring.BeanDefinition(
            tech.insight.spring.aop.AnnotationAwareAspectJAutoProxyCreator.class);
        beanFactory.registerBeanDefinition(aopCreator.getName(), aopCreator);
        return beanFactory;
    }

    /** 第 9 步:创建并配置 Tomcat,但还不 start。 */
    @Override
    protected void onRefresh() throws Exception {
        LogManager.getLogManager().reset();
        SLF4JBridgeHandler.removeHandlersForRootLogger();
        SLF4JBridgeHandler.install();
        DispatcherServlet.resetHandlers();
        this.tomcat = new Tomcat();
        this.tomcat.setAddDefaultWebXmlToWebapp(false);
        this.port = resolveServerPort();
        this.tomcat.setPort(this.port);
        this.tomcat.getConnector();
    }

    /**
     * 第 12 步:此时单例已创建完毕,DispatcherServlet 已收集好 handler。
     * 完成 servlet 映射,并把 Tomcat 包装成 {@link WebServerStartStopLifecycle}
     * 注册进容器 —— 真正的 start() 由父类 finishRefresh 里的 LifecycleProcessor 驱动。
     */
    @Override
    protected void finishRefresh() throws Exception {
        getBean(DispatcherServlet.class);
        String contextPath = "";
        String docBase = new File(".").getAbsolutePath();
        Context context = tomcat.addContext(contextPath, docBase);
        Tomcat.addServlet(context, "dispatcherServlet", DispatcherServlet.class.getName());
        context.addServletMappingDecoded("/*", "dispatcherServlet");

        // 注册为 SmartLifecycle(手动单例),交给 LifecycleProcessor.onRefresh() 启动
        getBeanFactory().registerSingleton(WEB_SERVER_LIFECYCLE_BEAN_NAME,
            new WebServerStartStopLifecycle(this.tomcat, port));

        // 父类:initLifecycleProcessor → onRefresh()(此处真正 start Tomcat)→ 发布刷新事件
        super.finishRefresh();
    }

    private int resolveServerPort() {
        if (this.portOverride != null) {
            return this.portOverride;
        }
        String configured = getEnvironment().resolvePlaceholders("${server.port:8080}");
        try {
            return Integer.parseInt(configured);
        } catch (NumberFormatException e) {
            throw new RuntimeException("server.port 不是合法端口: " + configured, e);
        }
    }
}
