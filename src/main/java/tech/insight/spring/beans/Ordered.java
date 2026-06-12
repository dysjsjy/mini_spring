package tech.insight.spring.beans;

/**
 * 排序接口:getOrder 值越小越靠前。对应 Spring 的 {@code Ordered}。
 *
 * <p>用于 BFPP / BPP 的执行/注册顺序控制。
 *
 * @author mini-spring
 **/
public interface Ordered {

    int HIGHEST_PRECEDENCE = Integer.MIN_VALUE;
    int LOWEST_PRECEDENCE = Integer.MAX_VALUE;

    int getOrder();
}
