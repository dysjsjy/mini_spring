package tech.insight.spring.sub;

import tech.insight.spring.Autowired;
import tech.insight.spring.Component;
import tech.insight.spring.PostConstruct;

/**
 * 与 {@link AServiceImpl} 构成循环依赖。它持有的 serviceA 应是被 AOP 代理后的对象。
 *
 * @author mini-spring
 **/
@Component(name = "bService")
public class BService {

    @Autowired
    private ServiceA serviceA;

    @PostConstruct
    public void init() {
        // 这里调用会触发 [AOP] before/after,证明注入的是代理对象
        System.out.println("[循环] B 持有的 A 是否代理: "
            + serviceA.getClass().getName().contains("Proxy"));
    }

    public ServiceA getServiceA() {
        return serviceA;
    }
}
