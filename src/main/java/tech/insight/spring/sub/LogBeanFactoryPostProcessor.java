package tech.insight.spring.sub;

import tech.insight.spring.beans.BeanFactoryPostProcessor;
import tech.insight.spring.beans.ConfigurableListableBeanFactory;
import tech.insight.spring.Component;

/**
 * 示例 BeanFactoryPostProcessor:在所有 bean 实例化之前执行,
 * 打印已注册的 BeanDefinition 数量 —— 证明 BFPP 能在实例化前访问/修改元数据。
 *
 * @author mini-spring
 **/
@Component
public class LogBeanFactoryPostProcessor implements BeanFactoryPostProcessor {

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        String[] names = beanFactory.getBeanDefinitionNames();
        System.out.println("[BFPP] 实例化前,已注册 " + names.length + " 个 BeanDefinition: "
            + String.join(", ", names));
    }
}
