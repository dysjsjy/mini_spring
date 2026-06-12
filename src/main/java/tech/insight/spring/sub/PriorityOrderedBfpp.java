package tech.insight.spring.sub;

import tech.insight.spring.Component;
import tech.insight.spring.beans.BeanFactoryPostProcessor;
import tech.insight.spring.beans.ConfigurableListableBeanFactory;
import tech.insight.spring.beans.PriorityOrdered;

/**
 * 排序演示:实现 {@link PriorityOrdered},应最先执行。
 * 与 {@link OrderedBfpp}、{@link LogBeanFactoryPostProcessor}(无序)对照,
 * 验证 PriorityOrdered → Ordered → 无序 的执行顺序。
 *
 * @author mini-spring
 **/
@Component
public class PriorityOrderedBfpp implements BeanFactoryPostProcessor, PriorityOrdered {

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        System.out.println("[order] 1.PriorityOrdered BFPP (order=0)");
    }

    @Override
    public int getOrder() {
        return 0;
    }
}
