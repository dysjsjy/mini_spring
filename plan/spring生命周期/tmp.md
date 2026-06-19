



这是一个个人随笔，一般不具有参考价值，除非特别指出，否则请忽略这个文件夹，

spring:
reflesh
扫描包，创建所有bean，

spring的核心就是reflesh创建所有bean实例以及tomcat和对应的Controller绑定，


reflesh，12，

reflesh, prepareReflesh, obtainFreshBeanFactory, prepareBeanFactory, postProcessBeanFactory, invokeBeanFactoryPostProcessors,
registerBeanPostProcessors, initMessageSource, initApplicationEventMulticaster, onRefresh, registerListeners,
finishBeanFactoryInitialization, finishRefresh,


这里的初始化基本属于填充空对象，而不是真正完整创建对象，

12步reflesh完成获取基本环境变量，初始化BeanFactory，

prepareReflesh:
envConfig, sysConfig,
获取环境变量，项目位置以及一些系统基本配置信息比如Java版本，系统信息，以及application.property，
创建BeanFactory但没有真正创建，


obtainFreshBeanFactory: AbstractApplicationContext
beanDefinitionMap，beanPostProcessors，ClassPathBeanDefinitionScanner，
scan，Component.class，BeanDefinition，registerBeanDefinition, ConfigurationClassPostProcessor, DefaultListableBeanFactory，
创建一个BeanFactory，并扫描所有包信息，


prepareBeanFactory：setApplicationContext，setEnvironment，addBeanPostProcessor,
之前不是拿了一堆环境变量吗这里就注入BeanFactory中以及初始化BeanPostProcessor，


ConfigurableListableBeanFactory：obtainFreshBeanFactory，ConfigurationClassPostProcessor，

postProcessBeanFactory:
**修改框架/上下文子类，其实看前面一个步骤可以看见prepareBeanFactory准备好了beanfactory后确实可以修改框架或者工厂方法啥的了，

invokeBeanFactoryPostProcessors: AbstractApplicationContext
BeanDefinitionRegistryPostProcessor, registryPostProcessors,  getBean(), doGetSingleton, OrderComparatorUtils.sort,
ConfigurationClassPostProcessor, postProcessBeanDefinitionRegistry, BeanFactoryPostProcessor
就造了两个类型的bean实例，BeanDefinitionRegistryPostProcessor，BeanFactoryPostProcessor
这里其实还是只是注册了些系统的实例对象，并没有到注册具体的controller、response、service啥的，


registerBeanPostProcessors: AbstractApplicationContext
BeanPostProcessor.class
其实就是创造了BeanPostProcessor.class的bean实例，是一些属性注入器、AOP 代理器、生命周期回调器啥的，

我的理解就是invokeBeanFactoryPostProcessors这步创建了这两个类型的bean实例，而registerBeanPostProcessors这步创建了BeanPostProcessor.class类型的bean实例，
逻辑说说为什么这么安排以及他们这些类型到底创建了什么bean，为接下来的什么做了准备

initMessageSource: initMessageSource
如果自定义有国际化的MessageSource，则使用在前面创建好的bean，如果没有就创建一个默认的，
默认的jdk中的实现就是ResourceBundle实现的，通过在resource中放需要的不同的locale的对应数据，

initApplicationEventMulticaster: SimpleApplicationEventMulticaster
ApplicationEvent, ApplicationListener,
有一个event进来就轮询所有这部分的listener，然后交给对应的listener执行，


onRefresh: LogManager, DispatcherServlet, Tomcat，
初始化日志和tomcat，


registerListeners: getBeans, ApplicationListener.class, addApplicationListener
从beanfactory中注册ApplicationListener.class，其实我也没怎么看明白这里真正开发中会注册些什么，但是这里注册了日志监听器，
先注册了事件广播，然后注册了日志和tomcat的东西，然后才注册广播里的监听器，
先把东西框架准备好最后再放进去，


finishBeanFactoryInitialization: preInstantiateSingletons, Lazy.class, getBean, bean生命周期,
实例化所有非懒加载单例，getBean完成创建所有，


super.finishRefresh(): AbstractApplicationContext
initLifecycleProcessor, onRefresh, publishEvent, DemoLifecycleBean, webServerStartStop
启动Lifecycle，webServerStartStop, 希望在spring所有东西都准备好了的时候做些啥以及最后一步退出时做些啥，启动tomcat，
目前就是new了一个DemoLifecycleBean然后执行了他的reflesh，并且将他放到事件监听循环中触发了一些东西，就是启动webServerStartStop，
启动tomcat相关的，

onRefresh: DefaultLifecycleProcessor(beanFactory, running),


publishEvent: AbstractApplicationContext, ApplicationEvent(source),
eventMulticaster,
同步广播所有监听器，


eventMulticaster: SimpleApplicationEventMulticaster(listeners),
supportsEvent,



registerSingleton: DefaultSingletonBeanRegistry,
singletonObjects, earlySingletonObjects, singletonFactories,
将实例化完成的bean注册并移除三级缓存，

WebServerStartStopLifecycle: WebServerStartStopLifecycle(tomcat, port),
start,
将tomcat和port组合，启动tomcat，


Tomcat: Tomcat,
addContext, addServlet, DispatcherServlet.class,
tomcat启动,获取当前路径信息，将其和分发request和response的DispatcherServlet注册进tomcat，

finishRefresh: AnnotationServletWebApplicationContext,
DispatcherServlet.class, Tomcat.addServlet, addServletMappingDecoded, getBeanFactory, WebServerStartStopLifecycle, super.finishRefresh(),
启动tomcat相关的并完成api接口映射，


getBean: DefaultListableBeanFactory, beanDefinitionMap, isSingleton, doGetSingleton, createBean, (beanDefinitionMap, beanPostProcessors. applicationContext, environment)
获取bean分为没有没有定义beanDefinition, 是单例isSingleton, 直接创建createBean，这里可以说是完整的如何创建bean，
进缓存池的bean与不进缓存池的bean，





BeanDefinition：
beanType，name，Scope.class,Lazy.class，Primary.class，constructor，postConstructMethod，autowiredFields，valueFields


DefaultListableBeanFactory：
beanDefinitionMap

doGetSingleton:
beforeSingletonCreation, createBean, getSingleton, afterSingletonCreation
创建单例，创建前检查，创建中使用三级缓存，创建后


createBean:
instantiate, isSingleton, populateBean, Qualifier.class, Value.class, initializeBean, invokeAwareMethods, beforeInitializeBean, invokeInitMethods,
getPostConstructMethod, InitializingBean, afterInitializeBean, needsDestruction,


getSingleton: DefaultSingletonBeanRegistry
singletonObjects, earlySingletonObjects, singletonFactories
获取单例对象，分为是单例，单例正在创建，单例工厂创建，


registerShutdownHook: AbstractApplicationContext
close,


close:
publishEvent, lifecycleProcessor, destroyBeans, clearSingletonCache,
发布关闭事件，停止lifecycleProcessor循环(tomcat实例)，销毁bean实例，清空三级缓存池(单例池),


BeanPostProcessor可以在bean初始化前后做一些事，


--
--

Lazy.class sample:
isLazyInit, finishBeanFactoryInitialization,
实例化所有bean的时候不实例化有Lazy.class注解的，且懒加载的每次都用的时候才实例化，用完就销毁了，
实例化了所有beanfactory中注册过的，


循环依赖:

真正的流程(只有一个 a0、一个 b0)

getBean("serviceA")
└─ 做标记: ① singletonsCurrentlyInCreation 加 "serviceA"  ② new 出 a0
└─ 把工厂放进三级缓存: AFactory = ()->getEarlyBeanReference(a0)   ← 工厂只会包代理,不注入
└─ populateBean(a0): A 要 B → getBean("bService")
└─ new 出 b0,放 b0 的工厂进三级缓存
└─ populateBean(b0): B 要 A → getBean("serviceA")
└─ 查缓存:一级没有 → 在创建中 → 命中三级 AFactory
└─ 执行 AFactory → 把 a0 包成 proxy_A,升级到二级缓存
└─ 返回 proxy_A,注入 b0.serviceA = proxy_A
└─ b0 初始化(@PostConstruct 打印),入池 singletonObjects["bService"]=b0
└─ getBean("bService") 返回 b0
└─ 注入 a0.bService = b0          ← B 是在这里、A 自己的 populateBean 里装进 a0 的!
└─ initializeBean(a0): after 阶段发现 serviceA 已 earlyProxied,不再重复包(直接返回 a0)
└─ 回到 doGetSingleton: 查二级缓存拿到 proxy_A → 用它替换 → 入池 singletonObjects["serviceA"]=proxy_A

帮我找一下他到底是怎么实现└─ 执行 AFactory → 把 a0 包成 proxy_A的，
我说的是tech/insight/spring/Main.java中的案例

反射的对象并不要求立刻注入属性，

三级缓存里 AFactory 执行时把 a0 包成代理的逻辑，关键在 getEarlyBeanReference。我来定位一下。

Thought for 10s, searched for 2 patterns, read 1 file (ctrl+o to expand)

● 核心逻辑分布在三个文件。我并行读一下三级缓存的注册/升级、getEarlyBeanReference 的调用点，以及实际做代理的 LogAutoProxyCreator。

Thought for 5s, searched for 1 pattern, read 2 files (ctrl+o to expand)

● 全部串起来了。"AFactory 执行 → 把 a0 包成 proxy_A" 这条线，在你这份代码里由三段拼成。

1. 工厂是什么(放进三级缓存的那一刻)

DefaultListableBeanFactory.java:212,在 a0 new 出来之后立刻执行:

Object raw = bean;                                   // raw 就是 a0
addSingletonFactory(name, () -> getEarlyBeanReference(raw, name));

所以你图里写的 AFactory = ()->getEarlyBeanReference(a0) 完全准确。三级缓存存的不是 a0,而是这个 lambda。它只在被调用时才决定产出原始对象还是代理。

2. 谁触发工厂(B 注入时回头找 A)

DefaultSingletonBeanRegistry.java:63 的 getSingleton。B 在 populate 阶段 getBean("serviceA"),走到这里:一级没有 → A 在创建中 → 二级没有 → 命中三级工厂,于是:

singletonObject = factory.getObject();          // ← 执行 AFactory,即 getEarlyBeanReference(a0)
this.earlySingletonObjects.put(name, singletonObject);  // 升级到二级
this.singletonFactories.remove(name);           // 三级移除,保证只产出一次

3. 工厂内部怎么把 a0 变 proxy_A

factory.getObject() 调的就是 DefaultListableBeanFactory.java:248 的 getEarlyBeanReference,它遍历所有 BPP:

for (BeanPostProcessor bpp : beanPostProcessors) {
exposed = bpp.getEarlyBeanReference(exposed, beanName);
}

其中那个真正干活的 BPP 是 LogAutoProxyCreator.java:33:

public Object getEarlyBeanReference(Object bean, String beanName) {
earlyProxied.add(beanName);     // ① 记一笔"serviceA 已提前代理"
return wrapIfNeeded(bean);      // ② 用 JDK 动态代理包成 proxy_A
}

wrapIfNeeded(LogAutoProxyCreator.java:46)判断 ServiceA 带了 @Log 且实现了接口,就 Proxy.newProxyInstance(...) 返回代理。这就是 a0 → proxy_A 的那一步。

为什么后面不会再包一次 / 替换得上

- earlyProxied 那个 Set 是关键。afterInitializeBean(:39)发现 serviceA 已在集合里,直接 return bean 原样返回,不二次代理。对应你图里 "after 阶段发现已 earlyProxied,不再重复包"。
- 回到 doGetSingleton(DefaultListableBeanFactory.java:129):getSingleton(name, false) 从二级缓存取出 proxy_A(此时 a0 已被升级替换),覆盖掉局部的 bean,再 registerSingleton 入一级池。这保证 getBean("serviceA") 和 B
  持有的是同一个 proxy_A,也就是 Main.java:33 那行 b.getServiceA() == a 打印 true 的原因。

一句话总结:三级缓存存的是"现在还不包、被引用那一刻才包"的工厂,而真正执行包装的是 LogAutoProxyCreator.getEarlyBeanReference 里的
Proxy.newProxyInstance。这正是非要三级而不是二级的理由——代理对象的产出时机被推迟到了"第一次被别人引用"那一刻。



getMessagei18: AbstractApplicationContext
resolveCode,
感觉就是用了jdk自带的转换，


--
--


● 这是个好问题,核心在于 BeanDefinitionRegistryPostProcessor(下简称 BDRPP)和普通 BeanFactoryPostProcessor(BFPP)能做的事不一样,而且有先后依赖。两个阶段就是为了"先让能加 BeanDefinition 的人加完,再让所有人改已有的
BeanDefinition"。

两种 PostProcessor 的能力差异

看接口就清楚了:

- BFPPpostProcessBeanFactory(beanFactory):此时所有 BeanDefinition 已经注册好了,它只能修改/读取已有的 BeanDefinition(改属性值、改 scope 等),不能可靠地新增。
- BDRPP 继承自 BFPP,额外多一个 postProcessBeanDefinitionRegistry(registry):它能往容器里注册新的 BeanDefinition。Spring 里最典型的就是 ConfigurationClassPostProcessor —— 解析 @Configuration / @Bean,把 @Bean 方法变成新的
  BeanDefinition 塞进去。

为什么必须分两阶段(顺序依赖)

关键约束:新增 BeanDefinition 的动作必须早于"改 BeanDefinition"的动作。

设想一个场景:某个 BDRPP 在 registry 阶段注册了一个新 bean fooBd,而另一个普通 BFPP 的职责是"遍历所有 BeanDefinition 把某属性统一改掉"。如果不分阶段、混在一起按顺序跑,那么 BFPP 能不能改到 fooBd,就完全取决于它俩谁先被调用
—— 结果不确定。

分两阶段后顺序被固定死:

阶段1: 所有 BDRPP.postProcessBeanDefinitionRegistry()   ← 新 BeanDefinition 全部就位
阶段2: 所有 BFPP.postProcessBeanFactory()               ← 此时再改,保证能看到阶段1的产物

这样阶段 2 的任何 BFPP 都能保证看到一个完整的 BeanDefinition 集合,包括阶段 1 动态注册进来的那些。代码注释 AbstractApplicationContext.java:112-113 说的就是这件事:"它们能注册新 BeanDefinition,如 @Bean,故必须早于普通
BFPP"。

那个 IdentityHashMap 是干嘛的

注意 BDRPP 本身也是 BFPP(继承关系)。所以阶段 2 按类型 getBeanNamesForType(BeanFactoryPostProcessor.class) 捞的时候,会把阶段 1 那批 BDRPP 也捞进来。

但 BDRPP 的 postProcessBeanFactory 方法在阶段 2 还是要执行的(它的两个方法各管一摊:registry 方法在阶段1,beanFactory 方法在阶段2)。processed 这个 IdentityHashMap 集合是用来去重的——不过这里其实有个细节:

AbstractApplicationContext.java:124-134 这段逻辑里,processed 只在阶段 2 内部添加,阶段 1 跑 registry 方法时并没有把那些 rpp 加进 processed。所以实际上 processed.add(bfpp) 在阶段 2 永远返回
true(每个实例第一次见),这个去重在当前代码里没起到"跳过阶段1已跑过的"作用——它防的是同一个实例在阶段2的列表里出现两次被重复调。

真实 Spring 的做法是:阶段 1 执行完 registry 方法后,会把那些 BDRPP 实例记下来,阶段 2 先单独调用这批 BDRPP 的 postProcessBeanFactory(因为它们是"特权"PP),再调用普通 BFPP,并用 processedBeans 跳过已处理的,避免普通 BFPP
被调两次。

小结

分两阶段的根本原因:BDRPP 能动态注册 BeanDefinition,普通 BFPP 只能修改已有的;为了让后者总能看到前者注册的全部内容,必须把"注册"统一排在"修改"之前。在两个独立的 list/循环里跑,就是把这个顺序用代码结构固定下来,而不是靠运气。

如果你想让这里更贴近真实 Spring(让 processed 真正生效、阶段2先跑特权 BDRPP),我可以帮你改 invokeBeanFactoryPostProcessors。


--
--

1. 模板方法 AbstractApplicationContext.postProcessBeanFactory(beanFactory)

这是 refresh() 里的一步，位置很关键：

prepareBeanFactory()              // 注册标准组件：environment、ApplicationContextAwareProcessor、
// ApplicationListenerDetector、忽略一批 Aware 依赖等
postProcessBeanFactory()          // ← 就是它，子类钩子
invokeBeanFactoryPostProcessors() // 跑用户/框架的 BFPP（@Configuration、占位符解析等）
registerBeanPostProcessors()
...

在 AbstractApplicationContext 里它是空实现，纯粹是个给子类用的扩展点。意义在于：标准 BeanFactory 配置已经做完，但还没跑任何 BFPP、还没实例化任何 bean，子类可以在这个时机往工厂里塞「框架级」的东西。

最典型的真实例子就是 Web 上下文（对应你的 AnnotationServletWebApplicationContext）。AbstractRefreshableWebApplicationContext / GenericWebApplicationContext 重写它，干这几件事：

- registerScope("request"/"session"/"application", ...) —— 注册 web 作用域
- 注册 web 专属 BPP，比如 ServletContextAwareProcessor（让 bean 能拿到 ServletContext/ServletConfig）
- ignoreDependencyInterface(ServletContextAware.class) 等 —— 让这些 Aware 走 BPP 回调而不是自动注入
- registerResolvableDependency(ServletRequest.class, ...) —— 让 @Autowired ServletRequest/HttpSession/WebRequest 这种能被解析

一句话：模板方法是"上下文类型决定的、对 BeanFactory 本身的定制"，跟具体业务 bean 无关。


--
--


- invokeBeanFactoryPostProcessors → 实例化并执行 BeanDefinitionRegistryPostProcessor 和 BeanFactoryPostProcessor 这两类
- registerBeanPostProcessors → 实例化 BeanPostProcessor 这一类(只登记不执行)

下面把"为什么这么排""到底造了什么 bean""为接下来准备什么"三点串起来。

第 5 步:invokeBeanFactoryPostProcessors

它内部其实分两小步,作用在 BeanDefinition 这套「图纸」上:

(a) 先跑 BeanDefinitionRegistryPostProcessor(BDRPP)——往容器里加图纸

这是 BFPP 的子接口,多一个 postProcessBeanDefinitionRegistry(registry) 方法,能力是注册新的 BeanDefinition。最核心的一个:

┌─────────────────────────────────┬─────────────────────────────────────────────────────────────────────────────────────────────────────────────┐
│            造的 bean            │                                                   干的事                                                    │
├─────────────────────────────────┼─────────────────────────────────────────────────────────────────────────────────────────────────────────────┤
│ ConfigurationClassPostProcessor │ 解析 @Configuration/@ComponentScan/@Bean/@Import,把你所有 @Component、@Bean 方法扫描并注册成 BeanDefinition │
└─────────────────────────────────┴─────────────────────────────────────────────────────────────────────────────────────────────────────────────┘


注意这里有个 loop:BDRPP 注册进来的新定义里,可能又有新的 BDRPP,所以 Spring 反复扫描直到不再冒出新的。你的业务 bean 定义就是在这一小步才真正进容器的(对应我们前面说的:注解上下文在第 5 步之前是空的)。

(b) 再跑 BeanFactoryPostProcessor(BFPP)——改图纸

图纸集合定稿后,执行普通 BFPP 改已有定义,比如:

┌──────────────────────────────────────┬──────────────────────────────────────┐
│              造的 bean               │                干的事                │
├──────────────────────────────────────┼──────────────────────────────────────┤
│ PropertySourcesPlaceholderConfigurer │ 把定义里的 ${...} 占位符替换成真实值 │
└──────────────────────────────────────┴──────────────────────────────────────┘

这一步为接下来准备了什么:一套定稿的、完整的 BeanDefinition 集合。 之后任何一步想"枚举容器里有哪些 bean",拿到的才是全集。

第 6 步:registerBeanPostProcessors

getBeanNamesForType(BeanPostProcessor.class) 找出所有 BPP 定义 → getBean 全部实例化 → 排序 → addBeanPostProcessor 塞进工厂的 beanPostProcessors 列表待命。作用对象是未来的 bean 实例:

┌────────────────────────────────────────┬───────────────────────────────────────────┐
│               造的 bean                │                 为谁准备                  │
├────────────────────────────────────────┼───────────────────────────────────────────┤
│ AutowiredAnnotationBeanPostProcessor   │ 处理 @Autowired/@Value 注入               │
├────────────────────────────────────────┼───────────────────────────────────────────┤
│ CommonAnnotationBeanPostProcessor      │ 处理 @Resource/@PostConstruct/@PreDestroy │
├────────────────────────────────────────┼───────────────────────────────────────────┤
│ AnnotationAwareAspectJAutoProxyCreator │ 给 bean 生成 AOP 代理                     │
└────────────────────────────────────────┴───────────────────────────────────────────┘

这一步为接下来准备了什么:第 11 步造业务 bean 时,要反复调用的那条「拦截流水线」。 现在先把质检员全部请到岗站好。

为什么必须按 5 → 6 → 11 这个顺序

关键就一条因果链,你抓住这条就全通了:

▎ 图纸定稿 → 才能凑齐处理器 → 才能开造业务 bean

1. 5 必须在 6 前:因为第 5 步(尤其是 ConfigurationClassPostProcessor)会往容器里追加新的 BeanDefinition,这里面可能就有新的 BPP 定义。所以必须等图纸定稿,第 6 步 getBeanNamesForType(BeanPostProcessor.class) 才能扫到全部
   BPP,不漏。
2. 6 必须在 11 前,且"只登记不执行":因为所有 BPP 必须在第一个业务 bean 出生前就全部到位,这样第 11 步每个 bean 才会过同一条、完整的流水线。否则先造的 bean 少几个 BPP、后造的多几个,就会出现"有的 bean 拿到 AOP
   代理、有的没拿到"的不一致。

一句话总结

- 第 5 步:实例化"改图纸的人",当场把图纸扫全 + 改定;
- 第 6 步:实例化"查成品的人",列队待命;
- 第 11 步:照着定稿图纸 + 完整查验队,批量造业务 bean。

顺序的本质就是:定稿(可追加)→ 集结(须凑齐)→ 开工,每一步都是下一步成立的前提。

你 mini-spring 里如果第 6 步是直接 getBeansOfType(BeanPostProcessor.class) 拿的,那它能成立恰恰就是因为第 5 步已经把定义扫全了——要不要我看看你这两步的衔接有没有踩到"先于定稿就枚举"的坑?


--
--

你这个理解正好踩在 Spring 最容易误解的点上。结论先放:obtainFreshBeanFactory 在注解上下文里,根本没拿到"所有"BeanDefinition,只拿到了寥寥几个。 我把它拆开讲。

obtainFreshBeanFactory 到底拿到了什么

它做的事是 refreshBeanFactory() + getBeanFactory()。关键全在 refreshBeanFactory(),而它的行为完全取决于上下文类型:

XML 上下文(AbstractRefreshableApplicationContext):
refreshBeanFactory():
destroyBeans();  createBeanFactory();
loadBeanDefinitions(beanFactory);  // ← 这里真的把 XML 全load进来
所以 XML 类确实在第 2 步就拿到全部定义。你的理解对 XML 是成立的。

注解上下文(GenericApplicationContext,也就是 AnnotationConfigApplicationContext 的父类):
refreshBeanFactory():
// 啥也不load!只是 CAS 标记一下 refreshed,把构造期就建好的 beanFactory 返回
注解类的 beanFactory 是在构造函数里 new 出来的,refreshBeanFactory() 只是个空壳校验。所以第 2 步它没扫描任何东西。

那注解上下文第 2 步时容器里有啥?

只有构造器里手动塞进去的那几个,具体是:

1. 你的配置类——new AnnotationConfigApplicationContext(AppConfig.class) 时,register(AppConfig.class) 把 AppConfig 注册成了一个 BeanDefinition。
2. 一批内置的处理器定义——构造 AnnotatedBeanDefinitionReader 时,AnnotationConfigUtils.registerAnnotationConfigProcessors() 注册了
   ConfigurationClassPostProcessor、AutowiredAnnotationBeanPostProcessor、CommonAnnotationBeanPostProcessor 等的定义(注意:只是定义,没实例化)。

就这些。你写的那一堆 @Component、@Service、@Bean——一个都还没进容器。

为什么 ConfigurationClassPostProcessor 拖到第 5 步才实例化

因为它就是那个"负责扫描"的人,而扫描这个动作 Spring 故意安排在第 5 步。逻辑是这样的:

第 2 步只是"把 BeanFactory 这个容器准备好",Spring 不在这里做扫描。真正的扫描被设计成一个标准的 BFPP 流程,交给 ConfigurationClassPostProcessor 在第 5 步 invokeBeanFactoryPostProcessors 里干:

▎ 第 5 步实例化 ConfigurationClassPostProcessor → 调它的 postProcessBeanDefinitionRegistry → 它读 AppConfig 上的 @ComponentScan,扫包、解析 @Bean/@Import,这时候才把你的业务 bean 定义批量注册进容器。

所以你看到的"第 5 步才实例化它",不是延迟,而是扫描本身就是第 5 步的工作内容。它必须先被实例化,才能执行扫描。

为什么 Spring 要这么设计(而不是第 2 步就扫)

把"扫描/解析配置类"做成一个可插拔的 BFPP,而不是写死在 refreshBeanFactory 里,好处是:

- 统一扩展点:扫描、占位符替换、@Bean 解析,全都走 BFPP 同一套机制和排序规则,框架内部和用户扩展一视同仁。
- 可被其他 BFPP 影响:比如别的 BFPP 可以在它之前调整 environment、加 property source,扫描时就能用上。
- 支持递归:配置类 @Import 进来的可能又是配置类,BDRPP 的 loop 机制天然处理这种"扫出来的又得再扫"。

修正你的心智模型

┌────────────────────────────────┬─────────────────────────┬───────────────────────────────────────────────────┐
│                                │        你以为的         │                 实际(注解上下文)                  │
├────────────────────────────────┼─────────────────────────┼───────────────────────────────────────────────────┤
│ 第 2 步 obtainFreshBeanFactory │ 拿到所有 BeanDefinition │ 只拿到配置类 + 内置处理器定义                     │
├────────────────────────────────┼─────────────────────────┼───────────────────────────────────────────────────┤
│ 业务 bean 定义何时进容器       │ 第 2 步                 │ 第 5 步,由 ConfigurationClassPostProcessor 扫进来 │
└────────────────────────────────┴─────────────────────────┴───────────────────────────────────────────────────┘

一句话:XML 是"第 2 步load定义",注解是"第 2 步建空容器、第 5 步才扫定义"。 你的直觉是按 XML 模型来的,搬到注解上下文就对不上了——而现在主流全是注解上下文,这也是为什么这个点这么容易绕。

你 mini-spring 现在是哪种?如果你的 obtainFreshBeanFactory 里直接做了 ClassPathBeanDefinitionScanner 扫描(从你 git status 看你有这个类),那其实你做的是个混合模型——扫描提前到了第 2 步。这本身能跑,但跟真实注解 Spring
的时序就不一样了。要不要我看看你 obtainFreshBeanFactory 和那个 scanner 的衔接,确认你现在是哪种模型?


--
--

@Component
@Service
@Repository
@Controller
@RestController


@Bean:用在方法上，实例化第三方组件注入spring中，

@Resource、@Autowired、@PostConstruct


invokeBeanFactoryPostProcessors, registerBeanPostProcessors:
这里要分清BeanDefinitionRegistryPostProcessor，BeanFactoryPostProcessor，BeanPostProcessor这三个类型的对象到底包括些什么，

BeanDefinitionRegistryPostProcessor (BDRPP), ConfigurationClassPostProcessor,
负责解析 @Configuration、@ComponentScan、@Import、@Bean 等核心注解
感觉这些名称和实际做的内容是强相关的，BeanDefinitionRegistry就是扫描注册beandefinition的意思，

BeanFactoryPostProcessor (BFPP), PropertySourcesPlaceholderConfigurer,
将 ${db.url} 这种占位符替换为 application.properties 或环境变量中的真实值。
而BeanFactory他就代表在具体实例化对象的时候修改beanfactory做的一些事情，

BeanPostProcessor (BPP), AutowiredAnnotationBeanPostProcessor（依赖注入核心）, AnnotationAwareAspectJAutoProxyCreator（AOP 核心）,
处理 @Autowired 和 @Value，把依赖的对象或配置值注入进去，
而BeanPost它实际上就是实例化后的后置处理，确实能强关联到属性依赖注入，


BeanDefinitionRegistryPostProcessor
关键词：Registry（注册表）
动作：往注册表里增删改图纸。
BeanFactoryPostProcessor
关键词：BeanFactory（容器本身）
动作：在实例化前，对容器里已有的图纸做全局属性替换和微调。
BeanPostProcessor
关键词：Post（后置）
动作：在真实的 Bean 被 new 出来之后，对真实的对象进行属性注入和 AOP 包装。
