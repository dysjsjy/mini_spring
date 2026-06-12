package tech.insight.spring.sub;

import tech.insight.spring.Autowired;
import tech.insight.spring.Component;
import tech.insight.spring.PostConstruct;
import tech.insight.spring.Qualifier;

/**
 * 演示注入决议:
 * <ul>
 *   <li>{@code primary} 字段不带 @Qualifier → 命中 @Primary 的 {@link Tiger}</li>
 *   <li>{@code chosen} 字段带 @Qualifier("lion") → 精确命中 {@link Lion}</li>
 * </ul>
 *
 * @author mini-spring
 **/
@Component
public class ZooKeeper {

    @Autowired
    private Animal primary;            // 应注入 @Primary 的 Tiger

    @Autowired
    @Qualifier("lion")
    private Animal chosen;             // 应注入 @Qualifier 指定的 Lion

    @PostConstruct
    public void init() {
        System.out.println("[决议] @Primary -> " + primary.name()
            + " ; @Qualifier(lion) -> " + chosen.name());
    }
}
