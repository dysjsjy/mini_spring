# Repository Guidelines

## Project Structure & Module Organization
This repository is a small Maven-based Java 17 project that recreates core Spring concepts. Production code lives under `src/main/java/tech/insight/spring`.

- `tech.insight.spring`: IoC container, annotations, bean metadata, and the `Main` bootstrap class.
- `tech.insight.spring.sub`: sample components and `BeanPostProcessor` extensions.
- `tech.insight.spring.web`: MVC annotations, dispatcher, embedded Tomcat startup, controllers, and web models.
- `src/main/resources`: HTML templates such as `index.html`.

There is currently no `src/test/java` tree. Add tests there when introducing automated coverage.

## Build, Test, and Development Commands
- `mvn test`: compiles the project and runs tests when present.
- `mvn -DskipTests package`: builds a jar without running tests.
- `mvn clean`: removes compiled output.
- Run `tech.insight.spring.Main` from IntelliJ to start the container; `TomcatServer` boots embedded Tomcat on `http://localhost:8080`.

If your environment cannot write to the default Maven cache, append `-Dmaven.repo.local=.m2/repository`.

## Coding Style & Naming Conventions
Use 4-space indentation and keep braces on the same line, matching the existing Java sources. Class, annotation, and controller names use `PascalCase`; fields and methods use `lowerCamelCase`; package names stay lowercase under `tech.insight.spring`.

Prefer small, focused classes. Keep custom annotations and container infrastructure in the root package, and place HTTP-specific logic in `web`. Resource view names should match files in `src/main/resources`.

## Testing Guidelines
No test framework or coverage gate is configured yet. For new work, add focused tests under `src/test/java` and name them `*Test`. Until automated tests are added, do a manual smoke check against `/hello/a`, `/hello/json`, and `/hello/html` after starting `Main`.

## Commit & Pull Request Guidelines
Existing commits use short, imperative subjects such as `spring mvc`, `update readme`, and `init`. Keep commits concise, lowercase if possible, and centered on one change.

Pull requests should include a brief summary, affected packages or endpoints, and the verification steps you ran. Include screenshots only when changing rendered HTML or request/response behavior. Do not commit generated directories such as `.idea/`, `.m2/`, or `target/`.
