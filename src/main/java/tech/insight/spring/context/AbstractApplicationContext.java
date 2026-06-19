package tech.insight.spring.context;

import tech.insight.spring.BeanDefinition;
import tech.insight.spring.beans.ApplicationContext;
import tech.insight.spring.beans.BeanDefinitionRegistryPostProcessor;
import tech.insight.spring.beans.BeanFactoryPostProcessor;
import tech.insight.spring.beans.BeanPostProcessor;
import tech.insight.spring.beans.ConfigurableListableBeanFactory;
import tech.insight.spring.beans.DefaultListableBeanFactory;
import tech.insight.spring.beans.OrderComparatorUtils;
import tech.insight.spring.event.ApplicationEvent;
import tech.insight.spring.event.ApplicationEventMulticaster;
import tech.insight.spring.event.ApplicationListener;
import tech.insight.spring.event.ContextClosedEvent;
import tech.insight.spring.event.ContextRefreshedEvent;
import tech.insight.spring.event.SimpleApplicationEventMulticaster;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * 抽象应用上下文:Spring 启动流程的灵魂所在 —— {@link #refresh()} 模板方法。
 * 对应 Spring 的 {@code AbstractApplicationContext}。
 *
 * <p>refresh() 把容器启动拆成一组有名字、有顺序的步骤,子类通过覆盖
 * {@link #onRefresh()} / {@link #onClose()} 等钩子扩展(如 Web 上下文启动 Tomcat)。
 *
 * @author mini-spring
 **/
public abstract class AbstractApplicationContext implements ApplicationContext {

    /** 上下文级 MessageSource bean 的约定名(对齐 Spring)。 */
    public static final String MESSAGE_SOURCE_BEAN_NAME = "messageSource";

    private DefaultListableBeanFactory beanFactory;
    private ApplicationEventMulticaster eventMulticaster;
    private long startupTime;
    private tech.insight.spring.env.Environment environment;
    private MessageSource messageSource;
    private LifecycleProcessor lifecycleProcessor;

    /**
     * 容器启动流程模板方法(对齐 Spring 的 12 步)。
     * 加 synchronized 防并发刷新,final 防子类破坏流程骨架。
     */
    @Override
    public final synchronized void refresh() throws Exception {
        // 1. 准备:记录启动时间等
        prepareRefresh();

        // 2. 创建 BeanFactory 并扫描注册 BeanDefinition
        ConfigurableListableBeanFactory beanFactory = obtainFreshBeanFactory();

        // 3. 准备 BeanFactory(回填上下文引用,供 Aware 使用)
        prepareBeanFactory(beanFactory);

        // 4. 子类扩展点
        postProcessBeanFactory(beanFactory);

        // 5. 执行 BeanFactoryPostProcessor(改元数据的最后机会)
        invokeBeanFactoryPostProcessors(beanFactory);

        // 6. 注册 BeanPostProcessor(只注册不执行)
        registerBeanPostProcessors(beanFactory);

        // 7. 初始化 MessageSource(i18n):取 messageSource bean,无则用兜底
        initMessageSource();

        // 8. 初始化事件广播器
        initApplicationEventMulticaster();

        // 9. 子类扩展:Web 容器在这里创建
        onRefresh();

        // 10. 注册监听器
        registerListeners();

        // 11. 实例化所有非懒加载单例(核心:bean 在这里走完整生命周期)
        finishBeanFactoryInitialization(beanFactory);

        // 12. 完成刷新:启动 Lifecycle、发布 ContextRefreshedEvent、启动 Web 容器等
        finishRefresh();
    }

    // ---------------- 各步骤默认实现 ----------------

    protected void prepareRefresh() {
        this.startupTime = System.currentTimeMillis();
        // 初始化配置环境(加载系统属性 + application.properties),供 @Value 占位符解析
        this.environment = new tech.insight.spring.env.StandardEnvironment();
    }

    /** 子类负责创建 BeanFactory 并完成扫描注册。 */
    protected abstract ConfigurableListableBeanFactory obtainFreshBeanFactory() throws Exception;

    protected void prepareBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        this.beanFactory = (DefaultListableBeanFactory) beanFactory;
        this.beanFactory.setApplicationContext(this);
        this.beanFactory.setEnvironment(this.environment);
        // 对齐 Spring:上下文级 Aware 回调由内置 BPP 完成,这里直接 add(不走扫描注册)。
        beanFactory.addBeanPostProcessor(new ApplicationContextAwareProcessor(this));
    }

    /** 默认空实现,子类可覆盖。对应 Spring 的同名钩子。 */
    protected void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
    }

    protected void invokeBeanFactoryPostProcessors(ConfigurableListableBeanFactory beanFactory) {
        // 阶段 1:先执行所有 BeanDefinitionRegistryPostProcessor 的 registry 方法
        // (它们能注册新 BeanDefinition,如 @Bean,故必须早于普通 BFPP)。
        List<BeanDefinitionRegistryPostProcessor> registryPostProcessors = new ArrayList<>();
        for (String name : beanFactory.getBeanNamesForType(BeanDefinitionRegistryPostProcessor.class)) {
            registryPostProcessors.add((BeanDefinitionRegistryPostProcessor) beanFactory.getBean(name));
        }
        for (BeanDefinitionRegistryPostProcessor rpp : OrderComparatorUtils.sort(registryPostProcessors)) {
            rpp.postProcessBeanDefinitionRegistry(beanFactory);
        }

        // 阶段 2:执行所有 BFPP 的 postProcessBeanFactory(含上面那批 registry PP)。
        // 用 IdentityHashMap 记录已执行实例,避免 registry PP 被重复调用。
        Set<BeanFactoryPostProcessor> processed =
            Collections.newSetFromMap(new IdentityHashMap<>());
        List<BeanFactoryPostProcessor> postProcessors = new ArrayList<>();
        for (String name : beanFactory.getBeanNamesForType(BeanFactoryPostProcessor.class)) {
            postProcessors.add((BeanFactoryPostProcessor) beanFactory.getBean(name));
        }
        for (BeanFactoryPostProcessor bfpp : OrderComparatorUtils.sort(postProcessors)) {
            if (processed.add(bfpp)) {
                bfpp.postProcessBeanFactory(beanFactory);
            }
        }
    }

    protected void registerBeanPostProcessors(ConfigurableListableBeanFactory beanFactory) {
        List<BeanPostProcessor> postProcessors = new ArrayList<>();
        for (String name : beanFactory.getBeanNamesForType(BeanPostProcessor.class)) {
            postProcessors.add((BeanPostProcessor) beanFactory.getBean(name));
        }
        // 按 PriorityOrdered → Ordered → 无序 排序后注册(此时只注册不执行)。
        for (BeanPostProcessor bpp : OrderComparatorUtils.sort(postProcessors)) {
            beanFactory.addBeanPostProcessor(bpp);
        }
    }

    protected void initApplicationEventMulticaster() {
        this.eventMulticaster = new SimpleApplicationEventMulticaster();
    }

    /**
     * 第 7 步:初始化 MessageSource(i18n)。
     * 若容器里有名为 {@code messageSource} 的 bean,就用它;否则用兜底
     * {@link DelegatingMessageSource}(返回 defaultMessage 或 code 本身)。
     * 对应 Spring 的 {@code initMessageSource}。
     */
    protected void initMessageSource() {
        if (this.beanFactory.containsBeanDefinition(MESSAGE_SOURCE_BEAN_NAME)) {
            Object bean = this.beanFactory.getBean(MESSAGE_SOURCE_BEAN_NAME);
            if (bean instanceof MessageSource ms) {
                this.messageSource = ms;
                return;
            }
        }
        this.messageSource = new DelegatingMessageSource();
    }

    /** 默认空,Web 上下文覆盖以创建 Tomcat。对应 Spring 的 {@code onRefresh}。 */
    protected void onRefresh() throws Exception {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    protected void registerListeners() {
        List<ApplicationListener> listeners = this.beanFactory.getBeans(ApplicationListener.class);
        for (ApplicationListener listener : listeners) {
            this.eventMulticaster.addApplicationListener(listener);
        }
    }

    protected void finishBeanFactoryInitialization(ConfigurableListableBeanFactory beanFactory) {
        beanFactory.preInstantiateSingletons();
    }

    protected void finishRefresh() throws Exception {
        // 初始化并启动 LifecycleProcessor:驱动所有 SmartLifecycle(含内嵌 Web 容器)启动
        initLifecycleProcessor();
        this.lifecycleProcessor.onRefresh();
        publishEvent(new ContextRefreshedEvent(this));
    }

    /** 初始化生命周期处理器(对应 Spring 的 {@code initLifecycleProcessor})。 */
    protected void initLifecycleProcessor() {
        this.lifecycleProcessor = new DefaultLifecycleProcessor(this.beanFactory);
    }

    // ---------------- 事件发布 ----------------

    @Override
    public void publishEvent(ApplicationEvent event) {
        if (this.eventMulticaster != null) {
            this.eventMulticaster.multicastEvent(event);
        }
    }

    // ---------------- 国际化(委托给 MessageSource) ----------------

    @Override
    public String getMessage(String code, Object[] args, String defaultMessage,
                             java.util.Locale locale) {
        return this.messageSource.getMessage(code, args, defaultMessage, locale);
    }

    // ---------------- 关闭流程 ----------------

    @Override
    public void close() {
        // 1. 发布关闭事件
        publishEvent(new ContextClosedEvent(this));
        // 2. 停止所有 Lifecycle(按 phase 降序;内嵌 Web 容器在此停止)
        if (this.lifecycleProcessor != null) {
            this.lifecycleProcessor.onClose();
        }
        // 3. 子类扩展:释放 Web 容器等剩余资源
        try {
            onClose();
        } catch (Exception e) {
            throw new RuntimeException("关闭 Web 容器失败", e);
        }
        // 4. 销毁单例(逆序调用销毁回调)
        destroyBeans();
        // 5. 清空单例池
        this.beanFactory.clearSingletonCache();
    }

    /** 默认空,Web 上下文覆盖以停止 Tomcat。 */
    protected void onClose() throws Exception {
    }

    private void destroyBeans() {
        for (String name : this.beanFactory.getDisposableBeanNamesReversed()) {
            Object bean = this.beanFactory.getDisposableBeans().get(name);
            try {
                if (bean instanceof tech.insight.spring.beans.DisposableBean disposable) {
                    disposable.destroy();
                }
                BeanDefinition bd = this.beanFactory.getBeanDefinition(name);
                if (bd != null && bd.getDestroyMethodName() != null) {
                    bean.getClass().getMethod(bd.getDestroyMethodName()).invoke(bean);
                }
            } catch (Exception e) {
                System.err.println("销毁 bean 失败: " + name + " -> " + e.getMessage());
            }
        }
    }

    @Override
    public void registerShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(this::close, "mini-spring-shutdown"));
    }

    // ---------------- BeanFactory 委托 ----------------

    @Override
    public Object getBean(String name) {
        return this.beanFactory.getBean(name);
    }

    @Override
    public <T> T getBean(Class<T> type) {
        return this.beanFactory.getBean(type);
    }

    @Override
    public <T> List<T> getBeans(Class<T> type) {
        return this.beanFactory.getBeans(type);
    }

    protected DefaultListableBeanFactory getBeanFactory() {
        return this.beanFactory;
    }

    protected long getStartupTime() {
        return this.startupTime;
    }

    protected tech.insight.spring.env.Environment getEnvironment() {
        return this.environment;
    }
}
