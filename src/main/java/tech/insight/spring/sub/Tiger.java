package tech.insight.spring.sub;

import tech.insight.spring.Component;
import tech.insight.spring.Primary;

/** 默认候选(@Primary):多实现时优先被注入。 */
@Component(name = "tiger")
@Primary
public class Tiger implements Animal {
    @Override
    public String name() {
        return "tiger";
    }
}
