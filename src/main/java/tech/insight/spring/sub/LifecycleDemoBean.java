package tech.insight.spring.sub;

import tech.insight.spring.Component;
import tech.insight.spring.PostConstruct;
import tech.insight.spring.beans.ApplicationContext;
import tech.insight.spring.beans.ApplicationContextAware;
import tech.insight.spring.beans.BeanNameAware;
import tech.insight.spring.beans.DisposableBean;
import tech.insight.spring.beans.InitializingBean;

/**
 * 生命周期活教材:同时实现多个回调接口,打印出 Spring Bean 的完整生命周期顺序。
 *
 * <p>预期输出顺序:
 * 构造器 → setBeanName(Aware) → setApplicationContext(Aware) →
 * @PostConstruct → afterPropertiesSet(InitializingBean) → (使用) →
 * destroy(DisposableBean,容器关闭时)。
 *
 * @author mini-spring
 **/
@Component
public class LifecycleDemoBean
        implements BeanNameAware, ApplicationContextAware, InitializingBean, DisposableBean {

    public LifecycleDemoBean() {
        System.out.println("[Lifecycle] 1.构造器实例化");
    }

    @Override
    public void setBeanName(String name) {
        System.out.println("[Lifecycle] 2.BeanNameAware.setBeanName -> " + name);
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        System.out.println("[Lifecycle] 3.ApplicationContextAware.setApplicationContext");
    }

    @PostConstruct
    public void postConstruct() {
        System.out.println("[Lifecycle] 4.@PostConstruct");
    }

    @Override
    public void afterPropertiesSet() {
        System.out.println("[Lifecycle] 5.InitializingBean.afterPropertiesSet");
    }

    @Override
    public void destroy() {
        System.out.println("[Lifecycle] 6.DisposableBean.destroy(容器关闭)");
    }
}
