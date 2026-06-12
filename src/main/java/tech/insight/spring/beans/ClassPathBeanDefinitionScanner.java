package tech.insight.spring.beans;

import tech.insight.spring.BeanDefinition;
import tech.insight.spring.Component;
import tech.insight.spring.Configuration;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;

/**
 * 类路径扫描器:扫描指定包下带 {@link Component} 的类,产出 BeanDefinition
 * 并注册进 {@link BeanDefinitionRegistry}。
 * 对应 Spring 的 {@code ClassPathBeanDefinitionScanner}。
 *
 * <p>这是 refresh 第 2 步 obtainFreshBeanFactory 的核心动作:把"扫描"从
 * 容器构造器里剥离成独立职责。
 *
 * @author mini-spring
 **/
public class ClassPathBeanDefinitionScanner {

    private final BeanDefinitionRegistry registry;

    public ClassPathBeanDefinitionScanner(BeanDefinitionRegistry registry) {
        this.registry = registry;
    }

    /** 扫描并注册;返回注册的 bean 数量。 */
    public int scan(String packageName) throws Exception {
        List<Class<?>> classes = doScan(packageName);
        int count = 0;
        for (Class<?> type : classes) {
            // 识别 @Component;@Configuration 也是候选(它语义上是配置类,需被解析 @Bean)。
            // 注:Java 的 isAnnotationPresent 不认元注解,故此处显式判断两者。
            if (type.isAnnotationPresent(Component.class) || type.isAnnotationPresent(Configuration.class)) {
                BeanDefinition bd = new BeanDefinition(type);
                registry.registerBeanDefinition(bd.getName(), bd);
                count++;
            }
        }
        return count;
    }

    private List<Class<?>> doScan(String packageName) throws Exception {
        List<Class<?>> classList = new ArrayList<>();
        URL resource = getClass().getClassLoader().getResource(packageName.replace(".", File.separator));
        Path path = Path.of(resource.toURI());
        Files.walkFileTree(path, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Path absolutePath = file.toAbsolutePath();
                if (absolutePath.toString().endsWith(".class")) {
                    String replaceStr = absolutePath.toString().replace(File.separator, ".");
                    int packageIndex = replaceStr.indexOf(packageName);
                    String className = replaceStr.substring(packageIndex, replaceStr.length() - ".class".length());
                    try {
                        classList.add(Class.forName(className));
                    } catch (ClassNotFoundException e) {
                        throw new RuntimeException(e);
                    }
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return classList;
    }
}
