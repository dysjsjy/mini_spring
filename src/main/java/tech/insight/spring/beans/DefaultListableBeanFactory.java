package tech.insight.spring.beans;

import tech.insight.spring.BeanDefinition;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 默认的容器实现:既是 BeanDefinition 注册中心,又是单例池(继承三级缓存),
 * 还负责"创建 bean 并走完整生命周期"。
 * 对应 Spring 的 {@code DefaultListableBeanFactory}(此处大幅简化)。
 *
 * <p>ApplicationContext 内部 <b>持有</b> 一个本类实例(组合而非继承),
 * 复刻 Spring "上下文包一个 BeanFactory" 的真实结构。
 *
 * @author mini-spring
 **/
public class DefaultListableBeanFactory extends DefaultSingletonBeanRegistry
        implements ConfigurableListableBeanFactory {

    private final Map<String, BeanDefinition> beanDefinitionMap = new LinkedHashMap<>();

    private final List<BeanPostProcessor> beanPostProcessors = new ArrayList<>();

    /** 回填:用于 ApplicationContextAware 注入。可为空(纯 BeanFactory 场景)。 */
    private ApplicationContext applicationContext;

    /** 配置环境:用于 @Value 占位符解析。可为空。 */
    private tech.insight.spring.env.Environment environment;

    public void setApplicationContext(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    public void setEnvironment(tech.insight.spring.env.Environment environment) {
        this.environment = environment;
    }

    // ---------------- BeanDefinitionRegistry ----------------

    @Override
    public void registerBeanDefinition(String name, BeanDefinition beanDefinition) {
        if (beanDefinitionMap.containsKey(name)) {
            throw new RuntimeException("bean名字重复: " + name);
        }
        beanDefinitionMap.put(name, beanDefinition);
    }

    @Override
    public BeanDefinition getBeanDefinition(String name) {
        return beanDefinitionMap.get(name);
    }

    @Override
    public boolean containsBeanDefinition(String name) {
        return beanDefinitionMap.containsKey(name);
    }

    @Override
    public String[] getBeanDefinitionNames() {
        return beanDefinitionMap.keySet().toArray(new String[0]);
    }

    @Override
    public List<String> getBeanNamesForType(Class<?> type) {
        return beanDefinitionMap.values().stream()
            .filter(bd -> type.isAssignableFrom(bd.getBeanType()))
            .map(BeanDefinition::getName)
            .toList();
    }

    // ---------------- BeanPostProcessor 注册 ----------------

    @Override
    public void addBeanPostProcessor(BeanPostProcessor beanPostProcessor) {
        this.beanPostProcessors.remove(beanPostProcessor);
        this.beanPostProcessors.add(beanPostProcessor);
    }

    public List<BeanPostProcessor> getBeanPostProcessors() {
        return this.beanPostProcessors;
    }

    // ---------------- refresh 第 10 步:预实例化单例 ----------------

    @Override
    public void preInstantiateSingletons() {
        for (BeanDefinition bd : new ArrayList<>(beanDefinitionMap.values())) {
            if (bd.isSingleton() && !bd.isLazyInit()) {
                getBean(bd.getName());
            }
        }
    }

    // ---------------- BeanFactory:取 bean ----------------

    @Override
    public Object getBean(String name) {
        if (name == null) {
            return null;
        }
        BeanDefinition bd = beanDefinitionMap.get(name);
        if (bd == null) {
            // 无定义但可能是直接注册进来的单例(如 multicaster)
            return getSingleton(name);
        }
        if (bd.isSingleton()) {
            Object singleton = getSingleton(name, true);
            if (singleton != null) {
                return singleton;
            }
            return doGetSingleton(bd);
        }
        // 原型:每次新建,不进缓存
        return createBean(bd);
    }

    private Object doGetSingleton(BeanDefinition bd) {
        String name = bd.getName();
        beforeSingletonCreation(name);
        try {
            Object bean = createBean(bd);
            // 若在循环依赖中已被提前曝光(二级缓存有),以提前曝光的引用为准,
            // 保证别人拿到的和最终入池的是同一个对象(尤其 AOP 代理场景)。
            // 对应 Spring doCreateBean 末尾的 earlySingletonExposure 段。
            Object earlyReference = getSingleton(name, false);
            if (earlyReference != null) {
                bean = earlyReference;
            }
            registerSingleton(name, bean);
            return bean;
        } finally {
            afterSingletonCreation(name);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getBean(Class<T> beanType) {
        String beanName = determineCandidate(beanType, null);
        return (T) getBean(beanName);
    }

    /**
     * 同类型多候选时的决议:唯一→直接用;@Qualifier 指定→按名字;@Primary→优先;
     * 否则抛"期望单个却找到多个"。对应 Spring 的 {@code determineAutowireCandidate}。
     */
    private String determineCandidate(Class<?> type, String qualifier) {
        List<String> names = getBeanNamesForType(type);
        if (names.isEmpty()) {
            return null;
        }
        if (names.size() == 1) {
            return names.get(0);
        }
        if (qualifier != null && names.contains(qualifier)) {
            return qualifier;
        }
        List<String> primaries = names.stream()
            .filter(n -> getBeanDefinition(n) != null && getBeanDefinition(n).isPrimary())
            .toList();
        if (primaries.size() == 1) {
            return primaries.get(0);
        }
        throw new RuntimeException(
            "类型 " + type.getName() + " 有多个候选 bean " + names
                + ",需用 @Primary 或注入点 @Qualifier 消歧");
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> List<T> getBeans(Class<T> beanType) {
        java.util.LinkedHashMap<String, T> result = new java.util.LinkedHashMap<>();
        // 1. 来自 BeanDefinition 的 bean
        beanDefinitionMap.values().stream()
            .filter(bd -> beanType.isAssignableFrom(bd.getBeanType()))
            .forEach(bd -> result.put(bd.getName(), (T) getBean(bd.getName())));
        // todo 我有个问题，为什么这里大家都能代表ApplicationEvent？也就是符合beanType.isAssignableFrom(bd.getBeanType())？
        // todo 为什么在onRefresh的时候都能代表tech.insight.spring.context.Lifecycle？
        // 2. 手动注册、没有 BeanDefinition 的单例(如 WebServerStartStopLifecycle、
        //    事件广播器)。对齐 Spring:getBeanNamesForType 同时覆盖手动单例。
        for (Map.Entry<String, Object> entry : getSingletonObjects().entrySet()) {
            if (!result.containsKey(entry.getKey())
                    && !beanDefinitionMap.containsKey(entry.getKey())
                    && beanType.isInstance(entry.getValue())) {
                result.put(entry.getKey(), (T) entry.getValue());
            }
        }
        return new ArrayList<>(result.values());
    }

    // ---------------- 创建 bean:完整生命周期 ----------------

    /**
     * 完整 Bean 生命周期(对齐 Spring):
     * 1.实例化 → 2.提前曝光(三级缓存)→ 3.属性注入 → 4.Aware 回调 →
     * 5.BPP before → 6.初始化(@PostConstruct / InitializingBean / init-method)→
     * 7.BPP after → 8.登记销毁回调。
     */
    protected Object createBean(BeanDefinition bd) {
        String name = bd.getName();
        try {
            // 1. 实例化:工厂方法(@Bean)或构造器
            Object bean = instantiate(bd);

            // 2. 提前曝光:把 ObjectFactory 放入三级缓存(仅单例),供循环依赖引用
            if (bd.isSingleton()) {
                Object raw = bean;
                addSingletonFactory(name, () -> getEarlyBeanReference(raw, name));
            }

            // 3. 属性注入
            populateBean(bean, bd);

            // 4~7. 初始化
            Object exposed = initializeBean(bean, bd);

            // 8. 登记销毁回调
            if (bd.isSingleton() && bd.needsDestruction()) {
                registerDisposableBean(name, exposed);
            }
            return exposed;
        } catch (Exception e) {
            throw new RuntimeException("创建 bean 失败: " + name, e);
        }
    }

    /** 实例化:@Bean 方法走"调配置类方法",否则走无参构造器。 */
    private Object instantiate(BeanDefinition bd) throws Exception {
        if (bd.getFactoryMethod() != null) {
            Object factoryBean = getBean(bd.getFactoryBeanName());
            java.lang.reflect.Method fm = bd.getFactoryMethod();
            Class<?>[] paramTypes = fm.getParameterTypes();
            Object[] args = new Object[paramTypes.length];
            for (int i = 0; i < paramTypes.length; i++) {
                args[i] = getBean(paramTypes[i]);   // 形参依赖按类型注入
            }
            fm.setAccessible(true);
            return fm.invoke(factoryBean, args);
        }
        return bd.getConstructor().newInstance();
    }

    /** 三级缓存的代理插入点:依次询问 BPP 是否要把提前引用换成代理对象。 */
    protected Object getEarlyBeanReference(Object bean, String beanName) {
        Object exposed = bean;
        for (BeanPostProcessor bpp : beanPostProcessors) {
            exposed = bpp.getEarlyBeanReference(exposed, beanName);
        }
        return exposed;
    }

    private void populateBean(Object bean, BeanDefinition bd) throws IllegalAccessException {
        for (Field field : bd.getAutowiredFields()) {
            // 注入点带 @Qualifier 时按名字精确匹配,否则按类型决议(含 @Primary)
            String qualifier = field.isAnnotationPresent(tech.insight.spring.Qualifier.class)
                ? field.getAnnotation(tech.insight.spring.Qualifier.class).value()
                : null;
            String candidate = determineCandidate(field.getType(), qualifier);
            injectField(bean, field, getBean(candidate));
        }
        // @Value 字段:解析占位符 → 类型转换 → 注入
        for (Field field : bd.getValueFields()) {
            String expr = field.getAnnotation(tech.insight.spring.Value.class).value();
            String resolved = environment != null ? environment.resolvePlaceholders(expr) : expr;
            injectField(bean, field, convert(resolved, field.getType()));
        }
    }

    /** 极简类型转换:String → 基本类型/包装类型/String。 */
    private Object convert(String value, Class<?> targetType) {
        if (targetType == String.class) {
            return value;
        }
        if (targetType == int.class || targetType == Integer.class) {
            return Integer.valueOf(value);
        }
        if (targetType == long.class || targetType == Long.class) {
            return Long.valueOf(value);
        }
        if (targetType == boolean.class || targetType == Boolean.class) {
            return Boolean.valueOf(value);
        }
        if (targetType == double.class || targetType == Double.class) {
            return Double.valueOf(value);
        }
        throw new RuntimeException("@Value 暂不支持的类型: " + targetType.getName());
    }

    private Object initializeBean(Object bean, BeanDefinition bd) throws Exception {
        // 4. Aware 回调
        invokeAwareMethods(bean, bd.getName());

        // 5. BPP before
        Object current = bean;
        for (BeanPostProcessor bpp : beanPostProcessors) {
            current = bpp.beforeInitializeBean(current, bd.getName());
        }

        // 6. 初始化方法:@PostConstruct → InitializingBean → init-method
        invokeInitMethods(current, bd);

        // 7. BPP after
        for (BeanPostProcessor bpp : beanPostProcessors) {
            current = bpp.afterInitializeBean(current, bd.getName());
        }
        return current;
    }

    /**
     * 只处理"工厂级"Aware(在 BPP before 之前回调)。上下文级的
     * {@link ApplicationContextAware} 已移交 {@code ApplicationContextAwareProcessor}(BPP)。
     */
    private void invokeAwareMethods(Object bean, String beanName) {
        if (bean instanceof BeanNameAware aware) {
            aware.setBeanName(beanName);
        }
        if (bean instanceof BeanFactoryAware aware) {
            aware.setBeanFactory(this);
        }
    }

    private void invokeInitMethods(Object bean, BeanDefinition bd) throws Exception {
        if (bd.getPostConstructMethod() != null) {
            bd.getPostConstructMethod().invoke(bean);
        }
        if (bean instanceof InitializingBean initializingBean) {
            initializingBean.afterPropertiesSet();
        }
        if (bd.getInitMethodName() != null) {
            bean.getClass().getMethod(bd.getInitMethodName()).invoke(bean);
        }
    }

    protected ApplicationContext getApplicationContext() {
        return applicationContext;
    }

    protected Map<String, BeanDefinition> getBeanDefinitionMap() {
        return beanDefinitionMap;
    }

    /** 供生命周期处理类(AbstractAutowireCapable 部分)访问字段注入。 */
    protected void injectField(Object bean, Field field, Object value) throws IllegalAccessException {
        field.setAccessible(true);
        field.set(bean, value);
    }
}
