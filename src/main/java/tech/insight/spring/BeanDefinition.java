package tech.insight.spring;

import tech.insight.spring.beans.DisposableBean;
import tech.insight.spring.beans.InitializingBean;

import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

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
    /** 带 @Value 的字段(占位符注入)。 */
    private List<Field> valueFields = List.of();

    /** 工厂方法场景:产出该 bean 的配置类 bean 名;为空表示走构造器创建。 */
    private String factoryBeanName;
    /** 工厂方法场景:标注 {@link tech.insight.spring.Bean} 的方法。 */
    private Method factoryMethod;

    /** 作用域:singleton(默认)或 prototype。 */
    private String scope = SCOPE_SINGLETON;
    /** 是否懒加载;false 时在 refresh 阶段就预实例化。 */
    private boolean lazyInit = false;
    /** 自定义初始化方法名(对应 Spring 的 init-method)。 */
    private String initMethodName;
    /** 自定义销毁方法名(对应 Spring 的 destroy-method)。 */
    private String destroyMethodName;
    /** 同类型多候选时是否优先注入(@Primary)。 */
    private boolean primary = false;

    public BeanDefinition(Class<?> type) {
        this.beanType = type;
        this.name = resolveName(type);
        // 读取 @Scope / @Lazy / @Primary 元数据(扫描阶段就固化进 BeanDefinition)
        if (type.isAnnotationPresent(Scope.class)) {
            this.scope = type.getAnnotation(Scope.class).value();
        }
        if (type.isAnnotationPresent(Lazy.class)) {
            this.lazyInit = type.getAnnotation(Lazy.class).value();
        }
        this.primary = type.isAnnotationPresent(Primary.class);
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
            this.valueFields =
                Arrays.stream(type.getDeclaredFields())
                    .filter(f -> f.isAnnotationPresent(Value.class))
                    .toList();
        } catch (NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 工厂方法专用构造:用于 {@code @Bean} 方法产出的 bean。
     * 不要求 beanType 有无参构造器(它由 factoryMethod 调用产出)。
     */
    public BeanDefinition(String name, Class<?> beanType,
                          String factoryBeanName, Method factoryMethod) {
        this.name = name;
        this.beanType = beanType;
        this.factoryBeanName = factoryBeanName;
        this.factoryMethod = factoryMethod;
        this.constructor = null;
        // @Bean 产出的 bean 仍支持 @PostConstruct(在其类型上查找)
        this.postConstructMethod = Arrays.stream(beanType.getDeclaredMethods())
            .filter(m -> m.isAnnotationPresent(PostConstruct.class))
            .findFirst()
            .orElse(null);
        this.autowiredFields = List.of();
    }

    /** bean 名来源:@Component/@Configuration/@Controller 等组件注解上的 value/name,否则用简单类名。 */
    private static String resolveName(Class<?> type) {
        for (Annotation annotation : type.getDeclaredAnnotations()) {
            if (isComponentStereotype(annotation.annotationType())) {
                String name = resolveNameAttribute(annotation);
                if (!name.isEmpty()) {
                    return name;
                }
            }
        }
        return type.getSimpleName();
    }

    private static boolean isComponentStereotype(Class<?> annotationType) {
        return annotationType == Component.class || hasComponentStereotype(annotationType, new LinkedHashSet<>());
    }

    private static boolean hasComponentStereotype(Class<?> type, Set<Class<?>> visited) {
        if (!visited.add(type)) {
            return false;
        }
        if (type.isAnnotationPresent(Component.class)) {
            return true;
        }
        for (Annotation annotation : type.getAnnotations()) {
            if (hasComponentStereotype(annotation.annotationType(), visited)) {
                return true;
            }
        }
        return false;
    }

    private static String resolveNameAttribute(Annotation annotation) {
        String value = getStringAttribute(annotation, "value");
        String name = getStringAttribute(annotation, "name");
        if (!value.isEmpty() && !name.isEmpty() && !value.equals(name)) {
            throw new RuntimeException(annotation.annotationType().getName()
                + " 的 value 和 name 不能配置为不同值");
        }
        return !value.isEmpty() ? value : name;
    }

    private static String getStringAttribute(Annotation annotation, String attributeName) {
        try {
            Method method = annotation.annotationType().getMethod(attributeName);
            if (method.getReturnType() != String.class) {
                return "";
            }
            return (String) method.invoke(annotation);
        } catch (NoSuchMethodException e) {
            return "";
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("读取注解属性失败: " + annotation.annotationType().getName()
                + "#" + attributeName, e);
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

    public List<Field> getValueFields() {
        return valueFields;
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

    public String getFactoryBeanName() {
        return factoryBeanName;
    }

    public Method getFactoryMethod() {
        return factoryMethod;
    }

    public boolean isPrimary() {
        return primary;
    }

    public void setPrimary(boolean primary) {
        this.primary = primary;
    }
}
