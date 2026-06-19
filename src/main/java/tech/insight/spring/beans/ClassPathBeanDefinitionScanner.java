package tech.insight.spring.beans;

import tech.insight.spring.BeanDefinition;
import tech.insight.spring.Component;

import java.io.File;
import java.io.IOException;
import java.lang.annotation.Annotation;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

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
            // Match Spring's stereotype model: @Controller/@Configuration can be
            // discovered because their annotation types are meta-annotated with
            // @Component.
            if (isComponentCandidate(type)) {
                BeanDefinition bd = new BeanDefinition(type);
                registry.registerBeanDefinition(bd.getName(), bd);
                count++;
            }
        }
        return count;
    }

    private boolean isComponentCandidate(Class<?> type) {
        if (type.isAnnotation() || type.isInterface() || Modifier.isAbstract(type.getModifiers())) {
            return false;
        }
        return hasComponentStereotype(type, new LinkedHashSet<>());
    }

    private boolean hasComponentStereotype(Class<?> type, Set<Class<?>> visited) {
        if (!visited.add(type)) {
            return false;
        }
        if (type.isAnnotationPresent(Component.class)) {
            return true;
        }
        for (Annotation annotation : type.getAnnotations()) {
            Class<? extends Annotation> annotationType = annotation.annotationType();
            if (hasComponentStereotype(annotationType, visited)) {
                return true;
            }
        }
        return false;
    }

    private List<Class<?>> doScan(String packageName) throws Exception {
        String resourcePath = packageName.replace('.', '/');
        Enumeration<URL> resources = getClass().getClassLoader().getResources(resourcePath);
        if (!resources.hasMoreElements()) {
            throw new IllegalArgumentException("找不到扫描路径: " + packageName);
        }
        Set<Class<?>> classSet = new LinkedHashSet<>();
        while (resources.hasMoreElements()) {
            URL resource = resources.nextElement();
            Path path = Path.of(resource.toURI());
            Files.walkFileTree(path, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Path absolutePath = file.toAbsolutePath();
                    if (absolutePath.toString().endsWith(".class")) {
                        String replaceStr = absolutePath.toString().replace(File.separator, ".");
                        int packageIndex = replaceStr.indexOf(packageName);
                        String className = replaceStr.substring(packageIndex,
                            replaceStr.length() - ".class".length());
                        try {
                            classSet.add(Class.forName(className));
                        } catch (ClassNotFoundException e) {
                            throw new RuntimeException(e);
                        }
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        }
        return new ArrayList<>(classSet);
    }
}
