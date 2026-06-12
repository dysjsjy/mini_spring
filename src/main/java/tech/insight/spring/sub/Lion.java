package tech.insight.spring.sub;

import tech.insight.spring.Component;

/** 另一个候选:需用 @Qualifier("lion") 才能精确选中。 */
@Component(name = "lion")
public class Lion implements Animal {
    @Override
    public String name() {
        return "lion";
    }
}
