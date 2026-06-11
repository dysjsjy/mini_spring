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

    public void setApplicationContext(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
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
            registerSingleton(name, bean);
            return bean;
        } finally {
            afterSingletonCreation(name);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getBean(Class<T> beanType) {
        String beanName = beanDefinitionMap.values().stream()
            .filter(bd -> beanType.isAssignableFrom(bd.getBeanType()))
            .map(BeanDefinition::getName)
            .findFirst()
            .orElse(null);
        return (T) getBean(beanName);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> List<T> getBeans(Class<T> beanType) {
        return beanDefinitionMap.values().stream()
            .filter(bd -> beanType.isAssignableFrom(bd.getBeanType()))
            .map(BeanDefinition::getName)
            .map(this::getBean)
            .map(bean -> (T) bean)
            .toList();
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
            // 1. 实例化
            Object bean = bd.getConstructor().newInstance();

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
            Object value = getBean(field.getType());
            injectField(bean, field, value);
        }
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

    private void invokeAwareMethods(Object bean, String beanName) {
        if (bean instanceof BeanNameAware aware) {
            aware.setBeanName(beanName);
        }
        if (bean instanceof ApplicationContextAware aware && applicationContext != null) {
            aware.setApplicationContext(applicationContext);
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
