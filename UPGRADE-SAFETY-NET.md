# Upgrade Safety Net: Properties Migrator Fail Mode + Spring Boot 4.2 Behaviour Changes

Every Spring Boot upgrade renames or removes some configuration keys. Spring Boot does **not** fail on keys it no longer knows: it silently ignores them. After an upgrade, an old key can stop working while the app still starts and the tests still pass.

This guide shows how to catch old keys with `spring-boot-properties-migrator`, how to make the build **fail** with Spring Boot 4.2's new fail mode, how to run the check **only in CI**, and which 4.2 behaviour changes don't show up as errors.

Project: **tiffin-delivery** (Spring Boot 4.2, Java 25).

**Legend**
- ✅ = checked in the Spring Boot `v4.2.0` / `v4.1.3` source code.
- ⚠️ = third-party information, or console output whose exact wording may differ.

---

## 1. Background

### The properties migrator
`spring-boot-properties-migrator` compares the application's configuration keys with Spring Boot's configuration metadata at startup and logs two reports:

| Report | Meaning | Effect |
|---|---|---|
| **WARN: "renamed"** | The old key has a replacement **of the same type** | Spring Boot temporarily maps the old key to the new one |
| **ERROR: "no longer supported"** | No replacement, or the replacement has a **different type** | The old key is **not** applied |

✅ Source: `PropertyMigration` (compatible-type rule), `PropertiesMigrationReport` (report texts).

### New in Spring Boot 4.2: fail mode ✅
```properties
spring.properties.migrator.fail=never | on-error | on-warning
```

| Value | Startup fails when… |
|---|---|
| `never` (default) | never; the migrator only logs the reports |
| `on-error` | keys that are no longer supported are found |
| `on-warning` | any old key is found (renamed or no longer supported) |

When it fails, startup stops with `IllegalStateException: Found configuration keys that need to be migrated`, and the full report is still logged.

✅ Source: `PropertiesMigrationListener` in v4.2.0. Not available in 4.1.3.

### Example keys in this project ✅

| Old key | 4.2 metadata | Report |
|---|---|---|
| `server.tomcat.use-relative-redirects` | replaced by `server.tomcat.servlet.use-relative-redirects` (since 4.2.0), both Boolean | WARN (renamed) |
| `management.otlp.tracing.endpoint` | replaced by `management.opentelemetry.tracing.export.otlp.endpoint` (since 4.0.0), both String | WARN (renamed) |
| `server.forward-headers-strategy` | replaced by `server.request.header.forwarded.strategy` (since 4.2.0), but old type `ForwardHeadersStrategy` ≠ new type `ForwardedHeaderStrategy` | ERROR: "Replacement key '…' uses an incompatible target type" |
| `spring.mvc.pathmatch.matching-strategy` | deprecated since 4.2.0, "Path matching is no longer configurable", no replacement | ERROR (no longer supported) |

> `server.forward-headers-strategy` has a replacement, but because the type changed it is reported as an **error** and must be migrated by hand.

---

## 2. Find old keys locally

### 2.1 Add the migrator (temporarily)
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-properties-migrator</artifactId>
    <scope>runtime</scope>
</dependency>
```

### 2.2 Run the app and read the reports
At the end of the startup log ⚠️ (layout and line numbers vary):
```
WARN  ... PropertiesMigrationListener :
The use of configuration keys that have been renamed was found in the environment:

Property source '...application.properties...':
	Key: server.tomcat.use-relative-redirects
		Line: 30
		Replacement: server.tomcat.servlet.use-relative-redirects

Each configuration key has been temporarily mapped to its replacement for your convenience. To silence this warning, please update your configuration to use the new keys.

ERROR ... PropertiesMigrationListener :
The use of configuration keys that are no longer supported was found in the environment:

Property source '...application.properties...':
	Key: server.forward-headers-strategy
		Line: 32
		Reason: Replacement key 'server.request.header.forwarded.strategy' uses an incompatible target type

Please refer to the release notes or reference guide for potential alternatives.
```

### 2.3 Make startup fail
```properties
spring.properties.migrator.fail=on-warning
```
Startup now fails while any old key is present. Use `on-error` to fail only on keys that are no longer supported.

Without changing `application.properties`, use the environment variable (Spring Boot relaxed binding):
```bash
SPRING_PROPERTIES_MIGRATOR_FAIL=on-warning mvn spring-boot:run
```
PowerShell: `$env:SPRING_PROPERTIES_MIGRATOR_FAIL="on-warning"; mvn spring-boot:run`

---

## 3. Run the check only in CI

The migrator reads all configuration metadata at startup and is meant for upgrades, not for production. Keep it out of the production artifact with an **inactive Maven profile** that only CI turns on.

### 3.1 `pom.xml`
```xml
<profiles>
    <!-- Only for CI: checks application properties for old Spring Boot keys.
         Never active by default, so production builds don't contain it. -->
    <profile>
        <id>properties-migration</id>
        <dependencies>
            <dependency>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-properties-migrator</artifactId>
                <scope>test</scope>
            </dependency>
        </dependencies>
    </profile>
</profiles>
```
`test` scope: the migrator is on the classpath when tests start a Spring context, but it is never packaged into the JAR.

### 3.2 `.github/workflows/build.yml`
```yaml
name: build

on:
  push:
    branches: [ master ]
  pull_request:

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '25'
          cache: maven

      # 1. Normal build (what goes to production): no migrator
      - name: Build and test
        run: mvn -B clean verify

      # 2. Safety net: same tests with the migrator, failing on ANY old property key
      - name: Check for old Spring Boot properties
        run: mvn -B -P properties-migration test
        env:
          SPRING_PROPERTIES_MIGRATOR_FAIL: on-warning
```
Every test that starts a Spring context (`@WebMvcTest`, `@RestClientTest`, `@SpringBootTest`) runs `SpringApplication`, so the migrator checks the configuration there.

Run the same check locally:
```bash
SPRING_PROPERTIES_MIGRATOR_FAIL=on-warning mvn -P properties-migration test
```

### 3.3 Limitation
CI only checks configuration that is in the repository (`application*.properties` under `src/main/resources` and `src/test/resources`). Keys set only in a deployment environment (environment variables, Kubernetes ConfigMaps, a config server) are not checked. For those, run the application once in a staging environment with the migrator and `SPRING_PROPERTIES_MIGRATOR_FAIL=on-warning` before upgrading production.

---

## 4. Migrate the keys

```properties
server.tomcat.servlet.use-relative-redirects=false
management.opentelemetry.tracing.export.otlp.endpoint=http://localhost:4318/v1/traces
server.request.header.forwarded.strategy=framework
# spring.mvc.pathmatch.matching-strategy: removed, path matching is no longer configurable
```
⚠️ `server.request.header.forwarded.strategy` uses a new enum type. Check the allowed values with IDE auto-completion or the Spring Boot 4.2 *Common Application Properties* appendix.

> In tiffin-delivery, `management.opentelemetry.otlp.endpoint` already covers tracing, so the tracing endpoint line can simply be removed.

Verify:
```bash
SPRING_PROPERTIES_MIGRATOR_FAIL=on-warning mvn -P properties-migration test
```
Expected: `BUILD SUCCESS` and no migrator reports.

---

## 5. Spring Boot 4.2 behaviour changes that don't show up as errors

### 5.1 Relative redirects are on by default ✅
In 4.1.3, `useRelativeRedirects` defaulted to `false`. In 4.2.0, `server.tomcat.servlet.use-relative-redirects` defaults to `true`.

Example endpoint:
```java
@Controller
public class RedirectDemoController {

    @GetMapping("/riders")
    public String riders() {
        return "redirect:/api/deliveries/riders";
    }
}
```
```bash
curl -i http://localhost:8080/riders
```

| Setting | `Location` header |
|---|---|
| 4.2 default (`true`) | `/api/deliveries/riders` |
| `server.tomcat.servlet.use-relative-redirects=false` (4.1 behaviour) | `http://localhost:8080/api/deliveries/riders` |

Clients or tests that expect an absolute URL in `Location` need to handle relative URLs, or keep the old behaviour explicitly.

### 5.2 `ProblemDetail.instance` ⚠️
Third-party upgrade checklists report that Spring Framework 7.1 no longer fills `ProblemDetail.instance` automatically. `GlobalExceptionHandler` in this project sets it explicitly:
```java
problem.setInstance(URI.create(request.getRequestURI()));
```

### 5.3 Micrometer's global registry in tests ✅
In tests, Spring Boot 4.2 no longer binds meters to `Metrics.globalRegistry` by default (`spring-boot-micrometer-metrics-test`). Opt in with `@AutoConfigureMetrics(useGlobalRegistry = true)` or by setting `management.metrics.use-global-registry` explicitly, or inject the `MeterRegistry` bean instead.

---

## 6. Spring Boot upgrade checklist

```
[ ] Read the release notes ("Upgrading from Spring Boot x.y")
[ ] Upgrade to the latest patch of your current version first
[ ] Add spring-boot-properties-migrator (runtime / CI profile)
[ ] Run locally: read WARN (renamed) + ERROR (no longer supported)
[ ] CI: SPRING_PROPERTIES_MIGRATOR_FAIL=on-warning
[ ] Fix keys by hand (watch "incompatible target type")
[ ] Compile with -Xlint:deprecation and fix deprecation warnings
[ ] Compare behaviour: redirects, error JSON, metrics in tests
[ ] Remove the migrator from the production build
```

---

## 7. Troubleshooting

| Problem | Cause | Fix |
|---|---|---|
| No migrator report at all | Dependency missing or not on the runtime classpath, or no old keys | Check the dependency scope; the report is logged at the end of startup (or on failure) |
| An expected key isn't reported | Its module isn't on the classpath (metadata comes from each module's JAR) | Only keys of modules the application uses are checked |
| `on-error` doesn't fail with only renamed keys | Renamed keys are warnings | Use `on-warning` |
| CI environment variable has no effect | Variable not passed to the test JVM, or a typo | Use `SPRING_PROPERTIES_MIGRATOR_FAIL=on-warning`; test with a deliberate old key |
| `Location` still absolute | `use-relative-redirects=false` still set in a profile or environment variable | Search all profiles; the migrator reports the old key |
| `server.request.header.forwarded.strategy` value rejected | New enum type | Use the documented values |

---

## Sources
- Spring Boot `v4.2.0` source, `core/spring-boot-properties-migrator`: `PropertiesMigrationListener` (`spring.properties.migrator.fail`), `PropertyMigration`, `PropertiesMigrationReport`: https://github.com/spring-projects/spring-boot/tree/v4.2.0
- Spring Boot `v4.2.0` source: `ServerProperties`, `TomcatServerProperties`, `WebMvcProperties.Pathmatch`, `spring-boot-micrometer-tracing-opentelemetry` metadata, `spring-boot-micrometer-metrics-test` (`AutoConfigureMetrics`)
- Spring Boot `v4.1.3` source: `TomcatServerProperties` (`useRelativeRedirects` default `false`), `PropertiesMigrationListener` without fail mode: https://github.com/spring-projects/spring-boot/tree/v4.1.3
- Third-party (⚠️ `ProblemDetail.instance`): https://ankurm.com/spring-boot-4-2-spring-framework-7-1-upgrade-checklist/
