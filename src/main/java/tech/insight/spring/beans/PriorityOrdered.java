package tech.insight.spring.beans;

/**
 * 标记"最高优先级"的一组排序:整体排在普通 {@link Ordered} 之前。
 * 对应 Spring 的 {@code PriorityOrdered}。
 *
 * <p>分组规则:PriorityOrdered 组(组内按 getOrder 升序)→ Ordered 组(同)→
 * 无序组(保持原始顺序)。
 *
 * @author mini-spring
 **/
public interface PriorityOrdered extends Ordered {
}
