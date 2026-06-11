package tech.insight.spring;

import tech.insight.spring.beans.DisposableBean;
import tech.insight.spring.beans.InitializingBean;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

/**
 * Bean 的元数据描述。对应 Spring 的 {@code BeanDefinition}。
 *
 * <p>它不持有 bean 实例,只描述"如何创建这个 bean":构造器、作用域、
 * 是否懒加载、初始化/销毁方法、需要注入的字段等。BeanFactoryPostProcessor
 * 能在实例化前修改这些元数据。
 *
 * @author gongxuanzhangmelt@gmail.com
 **/
public class BeanDefinition {

    public static final String SCOPE_SINGLETON = "singleton";
    public static final String SCOPE_PROTOTYPE = "prototype";

    private final String name;
    private final Constructor<?> constructor;
    private final Method postConstructMethod;
    private final List<Field> autowiredFields;
    private final Class<?> beanType;

    /** 作用域:singleton(默认)或 prototype。 */
    private String scope = SCOPE_SINGLETON;
    /** 是否懒加载;false 时在 refresh 阶段就预实例化。 */
    private boolean lazyInit = false;
    /** 自定义初始化方法名(对应 Spring 的 init-method)。 */
    private String initMethodName;
    /** 自定义销毁方法名(对应 Spring 的 destroy-method)。 */
    private String destroyMethodName;

    public BeanDefinition(Class<?> type) {
        this.beanType = type;
        Component component = type.getDeclaredAnnotation(Component.class);
        this.name = component.name().isEmpty() ? type.getSimpleName() : component.name();
        try {
            this.constructor = type.getConstructor();
            this.postConstructMethod = Arrays.stream(type.getDeclaredMethods())
                .filter(m -> m.isAnnotationPresent(PostConstruct.class))
                .findFirst()
                .orElse(null);
            this.autowiredFields =
                Arrays.stream(type.getDeclaredFields())
                    .filter(f -> f.isAnnotationPresent(Autowired.class))
                    .toList();
        } catch (NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    public boolean isSingleton() {
        return SCOPE_SINGLETON.equals(scope);
    }

    public boolean isPrototype() {
        return SCOPE_PROTOTYPE.equals(scope);
    }

    /** 是否实现了 InitializingBean(初始化回调)。 */
    public boolean isInitializingBean() {
        return InitializingBean.class.isAssignableFrom(beanType);
    }

    /** 是否实现了 DisposableBean,或配置了 destroy-method。 */
    public boolean needsDestruction() {
        return DisposableBean.class.isAssignableFrom(beanType) || destroyMethodName != null;
    }

    public String getName() {
        return name;
    }

    public Constructor<?> getConstructor() {
        return constructor;
    }

    public Method getPostConstructMethod() {
        return postConstructMethod;
    }

    public List<Field> getAutowiredFields() {
        return autowiredFields;
    }

    public Class<?> getBeanType() {
        return beanType;
    }

    public String getScope() {
        return scope;
    }

    public void setScope(String scope) {
        this.scope = scope;
    }

    public boolean isLazyInit() {
        return lazyInit;
    }

    public void setLazyInit(boolean lazyInit) {
        this.lazyInit = lazyInit;
    }

    public String getInitMethodName() {
        return initMethodName;
    }

    public void setInitMethodName(String initMethodName) {
        this.initMethodName = initMethodName;
    }

    public String getDestroyMethodName() {
        return destroyMethodName;
    }

    public void setDestroyMethodName(String destroyMethodName) {
        this.destroyMethodName = destroyMethodName;
    }
}
