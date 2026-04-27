# Mini Spring (DI Container) — Pure Java

This project is a **Mini Spring-like Dependency Injection (DI) container** implemented in **pure Java** (no external dependencies). It is designed to teach, end-to-end, how Spring-style IoC/DI works internally:

- **Inversion of Control (IoC)**: your code *registers* components; the container decides *when/how* to create and wire them.
- **Dependency Injection (DI)**: dependencies are provided by the container (constructor injection mandatory; field injection optional).
- **Bean lifecycle management**: singleton/prototype scopes, eager vs lazy initialization.
- **Dependency graph resolution**: recursive creation + cycle detection.
- **Stretch**: AOP-lite via **JDK dynamic proxies** (interface-based).

## Project structure

```
mini-spring/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/
    │   │   └── com/minispring/
    │   │       ├── annotations/
    │   │       ├── context/
    │   │       ├── exception/
    │   │       ├── resolver/
    │   │       ├── scanner/
    │   │       └── demo/
    │   └── resources/
    │       └── application.properties
```

## Architecture (high level)

- **`scanner`**: finds classes in a base package (classpath scanning).
- **`context`**: the public API (`ApplicationContext`) + implementation (`MiniApplicationContext`).
- **`resolver`**: creates objects using reflection, resolves constructor/field dependencies, applies scopes, laziness, and AOP proxies.
- **`annotations`**: metadata that marks components and injection points (`@Component`, `@Inject`, `@Scope`, `@Lazy`, `@Value`, `@Transactional`).
- **`exception`**: clear runtime errors (missing bean, ambiguous injection, cycles, etc.).

## How to run (demo)

From the repo root:

```bash
cd "mini-spring"
mvn -q clean package
java -jar target/mini-spring-1.0.0.jar
```

You should see logs demonstrating:
- component scanning
- singleton vs prototype
- lazy bean creation
- configuration injection via `@Value`
- optional AOP-lite proxy for `@Transactional`
- circular dependency detection (demo includes a toggle)

## Step-by-step execution flow (container)

### 1) Bootstrapping the context

You create the container by passing a **base package**:

```java
ApplicationContext ctx = new MiniApplicationContext("com.minispring.demo");
```

The context does:

1. **Scan classpath** under the base package and list all `.class` files.
2. **Load each class** via `Class.forName`.
3. **Filter** only classes annotated with `@Component`.
4. Create a **`BeanDefinition`** per component: type, name, scope, lazy flag.
5. **Eagerly instantiate** all **non-lazy singletons** at startup.

### 2) How classpath scanning works

The scanner converts:

- base package: `com.minispring.demo`
- into a path: `com/minispring/demo`

Then it calls:
- `ClassLoader.getResources(path)` → returns one or more URLs.
- For `file:` URLs, it recursively walks directories to find `.class`.
- For `jar:` URLs, it iterates jar entries under the package path.
- Each `.class` becomes a fully qualified class name (`com.minispring.demo.UserService`) and is loaded with `Class.forName`.

### 3) How `@Component` classes are detected

After loading each class:
- `clazz.isAnnotationPresent(Component.class)` decides if it is a bean.
- Bean name defaults to a lowerCamelCase of the simple class name, e.g. `UserService` → `userService` (unless `@Component("name")` is provided).

### 4) How beans are created using reflection

For a requested bean type `T`:

1. Find its `BeanDefinition`.
2. If **singleton** and already created → return cached instance.
3. Otherwise create a new instance:
   - pick an injection constructor:
     - prefer a constructor annotated with `@Inject`
     - else, if there is exactly one constructor, use it
     - else, use the no-args constructor if present
4. For each constructor parameter, resolve dependency recursively.
5. Call `constructor.newInstance(resolvedArgs...)`.
6. Perform **field injection** (optional):
   - for each field annotated `@Inject`, resolve and set accessible + assign.
7. Perform **`@Value`** injection:
   - parse `${key}` and fetch from `application.properties`.
   - convert to the target primitive/wrapper/String type.
8. Apply **AOP-lite proxy** if needed (transactional).

### 5) How dependencies are resolved recursively

Dependency resolution is a DFS:

- Creating `UserService` requires `UserRepository`
- container calls `getBean(UserRepository.class)`
- which creates it first (or returns existing singleton)
- then returns to finish constructing `UserService`

### 6) How singleton vs prototype scope is handled

- **Singleton**: one instance per container.
  - created once (eager by default) and stored in `singletonObjects`.
- **Prototype**: new instance each request.
  - not cached.

### 7) How circular dependencies are detected (VISITING/VISITED)

During bean creation:

- mark the bean as **VISITING**
- recursively resolve its dependencies
- once completed, mark it **VISITED**

If during resolution you try to create a bean that is already **VISITING**, you found a cycle:

`A -> B -> C -> A`

The container throws `CircularDependencyException` with the dependency chain.

### 8) How `@Lazy` works here

- `@Lazy` on a **singleton** prevents eager creation during context startup.
- The first `getBean(...)` call triggers creation.

Additionally, if a lazy bean is injected **as an interface type**, the container can inject a **JDK dynamic proxy** which initializes the real bean on first method call (lazy proxy).

## Example usage

See `com.minispring.demo.DemoApplication`.

## Comparison with Spring (what’s similar vs different)

### Similar to Spring
- component scanning + bean definitions
- singleton/prototype scopes
- constructor injection
- bean creation via reflection
- circular dependency detection (conceptually)
- lazy initialization + lazy proxies (interface-based here)
- AOP via proxies (interface-based like Spring JDK proxies)

### Different from Spring (by design, for learning)
- limited scanning (filesystem only; Spring supports classpath/jar/module scanning)
- no full bean lifecycle callbacks (`BeanPostProcessor`, `InitializingBean`, etc.)
- simplified autowiring rules (Spring has qualifiers, primaries, profiles, conditional beans, etc.)
- AOP is minimal (no pointcuts, no CGLIB class proxies)

