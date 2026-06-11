package tech.insight.spring.beans;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 单例注册中心,内部实现"三级缓存"以解决循环依赖。
 * 对应 Spring 的 {@code DefaultSingletonBeanRegistry}。
 *
 * <p>三级缓存:
 * <ul>
 *   <li>一级 {@code singletonObjects}:成品 bean(完成全部生命周期)。</li>
 *   <li>二级 {@code earlySingletonObjects}:半成品(已实例化、未初始化完)。</li>
 *   <li>三级 {@code singletonFactories}:对象工厂,可产出原始对象或代理对象。</li>
 * </ul>
 *
 * <p>面试点:为什么是三级而不是二级?二级缓存能解决普通对象的循环依赖,
 * 但无法保证"需要 AOP 代理"的对象在循环引用时拿到的是同一个代理。三级缓存
 * 存的是 {@code ObjectFactory},被提前引用时通过 getEarlyBeanReference 决定
 * 返回原始对象还是代理对象,保证全局唯一。
 *
 * @author mini-spring
 **/
public class DefaultSingletonBeanRegistry implements SingletonBeanRegistry {

    /** 一级缓存:成品单例。 */
    private final Map<String, Object> singletonObjects = new HashMap<>();
    /** 二级缓存:提前曝光的半成品。 */
    private final Map<String, Object> earlySingletonObjects = new HashMap<>();
    /** 三级缓存:对象工厂。 */
    private final Map<String, ObjectFactory<?>> singletonFactories = new HashMap<>();

    /** 正在创建中的 bean 名称,用于检测原型循环依赖。 */
    private final Set<String> singletonsCurrentlyInCreation = new LinkedHashSet<>();

    /** 需要销毁回调的单例(按注册顺序,销毁时逆序)。 */
    private final Map<String, Object> disposableBeans = new HashMap<>();
    private final List<String> disposableBeanNames = new ArrayList<>();

    @Override
    public void registerSingleton(String name, Object singletonObject) {
        synchronized (this.singletonObjects) {
            this.singletonObjects.put(name, singletonObject);
            this.earlySingletonObjects.remove(name);
            this.singletonFactories.remove(name);
        }
    }

    @Override
    public Object getSingleton(String name) {
        return getSingleton(name, true);
    }

    /**
     * 三级缓存查找:一级 → 二级 → 三级。命中三级则调用工厂、升级到二级。
     *
     * @param allowEarlyReference 是否允许从三级缓存拿提前曝光的引用(循环依赖时为 true)
     */
    public Object getSingleton(String name, boolean allowEarlyReference) {
        Object singletonObject = this.singletonObjects.get(name);
        if (singletonObject == null && isSingletonCurrentlyInCreation(name)) {
            singletonObject = this.earlySingletonObjects.get(name);
            if (singletonObject == null && allowEarlyReference) {
                ObjectFactory<?> factory = this.singletonFactories.get(name);
                if (factory != null) {
                    singletonObject = factory.getObject();
                    // 升级:三级 → 二级,并移除三级工厂
                    this.earlySingletonObjects.put(name, singletonObject);
                    this.singletonFactories.remove(name);
                }
            }
        }
        return singletonObject;
    }

    /** 实例化后立刻把 ObjectFactory 放进三级缓存,供循环依赖提前引用。 */
    public void addSingletonFactory(String name, ObjectFactory<?> factory) {
        synchronized (this.singletonObjects) {
            if (!this.singletonObjects.containsKey(name)) {
                this.singletonFactories.put(name, factory);
                this.earlySingletonObjects.remove(name);
            }
        }
    }

    @Override
    public boolean containsSingleton(String name) {
        return this.singletonObjects.containsKey(name);
    }

    public boolean isSingletonCurrentlyInCreation(String name) {
        return this.singletonsCurrentlyInCreation.contains(name);
    }

    public void beforeSingletonCreation(String name) {
        if (!this.singletonsCurrentlyInCreation.add(name)) {
            throw new RuntimeException("检测到无法解决的循环依赖(原型或构造器注入):" + name);
        }
    }

    public void afterSingletonCreation(String name) {
        this.singletonsCurrentlyInCreation.remove(name);
    }

    /** 登记需要销毁回调的单例。 */
    public void registerDisposableBean(String name, Object bean) {
        synchronized (this.disposableBeans) {
            this.disposableBeans.put(name, bean);
            this.disposableBeanNames.add(name);
        }
    }

    public Map<String, Object> getDisposableBeans() {
        return this.disposableBeans;
    }

    /** 销毁时逆序遍历的名称列表。 */
    public List<String> getDisposableBeanNamesReversed() {
        List<String> reversed = new ArrayList<>(this.disposableBeanNames);
        java.util.Collections.reverse(reversed);
        return reversed;
    }

    protected Map<String, Object> getSingletonObjects() {
        return this.singletonObjects;
    }

    public void clearSingletonCache() {
        synchronized (this.singletonObjects) {
            this.singletonObjects.clear();
            this.earlySingletonObjects.clear();
            this.singletonFactories.clear();
            this.disposableBeans.clear();
            this.disposableBeanNames.clear();
        }
    }
}
