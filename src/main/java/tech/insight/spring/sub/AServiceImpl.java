package tech.insight.spring.sub;

import tech.insight.spring.Autowired;
import tech.insight.spring.Component;
import tech.insight.spring.Log;

/**
 * 循环依赖 + AOP 的核心验证:
 * AServiceImpl 带 @Log(会被代理),又与 {@link BService} 互相依赖。
 * 验证 BService 里注入的 A 是<b>代理对象</b>,且与 getBean 拿到的代理是同一个。
 *
 * @author mini-spring
 **/
@Component(name = "serviceA")
@Log
public class AServiceImpl implements ServiceA {

    @Autowired
    private BService bService;

    @Override
    public String work() {
        return "A.work; holds B=" + (bService != null);
    }
}
