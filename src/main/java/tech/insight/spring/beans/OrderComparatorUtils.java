package tech.insight.spring.beans;

import java.util.ArrayList;
import java.util.List;

/**
 * 后置处理器排序工具:把列表按 PriorityOrdered → Ordered → 无序 三档排列,
 * 组内按 {@link Ordered#getOrder()} 升序,无序组保持原始(扫描)顺序。
 * 对应 Spring 的 {@code PostProcessorRegistrationDelegate} 里的排序逻辑。
 *
 * @author mini-spring
 **/
public final class OrderComparatorUtils {

    private OrderComparatorUtils() {
    }

    public static <T> List<T> sort(List<T> list) {
        List<T> priorityOrdered = new ArrayList<>();
        List<T> ordered = new ArrayList<>();
        List<T> nonOrdered = new ArrayList<>();
        for (T item : list) {
            if (item instanceof PriorityOrdered) {
                priorityOrdered.add(item);
            } else if (item instanceof Ordered) {
                ordered.add(item);
            } else {
                nonOrdered.add(item);
            }
        }
        priorityOrdered.sort((a, b) -> Integer.compare(order(a), order(b)));
        ordered.sort((a, b) -> Integer.compare(order(a), order(b)));

        List<T> result = new ArrayList<>(list.size());
        result.addAll(priorityOrdered);
        result.addAll(ordered);
        result.addAll(nonOrdered);   // 无序组保持原始顺序
        return result;
    }

    private static int order(Object o) {
        return o instanceof Ordered ordered ? ordered.getOrder() : Ordered.LOWEST_PRECEDENCE;
    }
}
