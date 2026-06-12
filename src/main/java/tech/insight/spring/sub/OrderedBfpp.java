package tech.insight.spring.sub;

import tech.insight.spring.Component;
import tech.insight.spring.beans.BeanFactoryPostProcessor;
import tech.insight.spring.beans.ConfigurableListableBeanFactory;
import tech.insight.spring.beans.Ordered;

/**
 * 排序演示:实现 {@link Ordered},排在 PriorityOrdered 之后、无序 BFPP 之前。
 *
 * @author mini-spring
 **/
@Component
public class OrderedBfpp implements BeanFactoryPostProcessor, Ordered {

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        System.out.println("[order] 2.Ordered BFPP (order=100)");
    }

    @Override
    public int getOrder() {
        return 100;
    }
}
