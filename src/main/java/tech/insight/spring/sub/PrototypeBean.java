package tech.insight.spring.sub;

import tech.insight.spring.Component;
import tech.insight.spring.Lazy;
import tech.insight.spring.PostConstruct;
import tech.insight.spring.Scope;

/**
 * 演示 @Scope("prototype") + @Lazy:
 * 启动时不应实例化(lazy),首次 getBean 才创建;且每次 getBean 都是新实例(prototype)。
 *
 * @author mini-spring
 **/
@Component
@Scope("prototype")
@Lazy
public class PrototypeBean {

    public PrototypeBean() {
        System.out.println("[原型] PrototypeBean 实例化 @" + Integer.toHexString(hashCode()));
    }

    @PostConstruct
    public void init() {
        System.out.println("[原型] @PostConstruct @" + Integer.toHexString(hashCode()));
    }
}
