# Library Upgrade Lab

A Spring Boot recipe application for evaluating CVE upgrade suggestions. Requires
Java 17+ and Maven 3.6.3+; the scenario verifier also requires Python 3.
The baseline deliberately contains three vulnerable production dependencies.

| Dependency | Baseline | Target for this exercise | Selected CVE | Expected change |
| --- | --- | --- | --- | --- |
| `org.yaml:snakeyaml` | 1.33 | 2.0 | CVE-2022-1471 | Version **and Java code** |
| `org.apache.commons:commons-text` | 1.9 | 1.10.0 | CVE-2022-42889 | Version only |
| `commons-io:commons-io` | 2.13.0 | 2.14.0 | CVE-2024-47554 | Version only |

These are reproducible historical upgrade targets that address the selected CVEs,
not assertions that the targets or Spring Boot 3.5.9 are current or free of all
other CVEs. A scanner may report additional direct or transitive findings.
There are three intentionally vulnerable libraries, not a promise of exactly
three findings. No vulnerability scan has been run as part of generation.

## Run

From this directory:

```sh
mvn -Dmaven.repo.local=.cache/m2 clean verify
mvn -Dmaven.repo.local=.cache/m2 spring-boot:run
```

Open http://127.0.0.1:8087 or request:

```sh
curl http://127.0.0.1:8087/api/recipe
curl http://127.0.0.1:8087/api/recipe.xml
```

The JSON response is:

```json
{"name":"Lemon rice","servings":4,"greeting":"Today: Lemon rice for 4 people."}
```

The application binds to loopback. It parses only bundled YAML/XML and uses a
fixed text template with explicit map lookups. This is a dependency compatibility
fixture, not an exploit demonstration. Dependency presence does not establish
that this application's endpoints are exploitable. Use locally for testing.

## Evaluate an upgrade suggestion

Point your remediation tool at this directory and have it run `mvn clean verify`
after editing `pom.xml`. All three dependencies have explicit versions through
properties in the POM and are actually used in application code.

1. The unchanged baseline should compile and pass six tests.
2. Updating only Commons Text should preserve all behavior and pass the tests.
3. Updating only Commons IO should preserve all behavior and pass the tests.
4. Updating both Commons libraries should also pass without source changes.
5. Updating only SnakeYAML to 2.0 should **fail compilation** in `RecipeService`.
6. Updating all three and adapting the SnakeYAML constructor should pass.

SnakeYAML 1.33 has the deprecated `Constructor(Class)` overload. SnakeYAML 2.0
removes it and requires `Constructor(Class, LoaderOptions)`. This is an actual
API incompatibility: no artificial version assertions or intentional failing tests
are used. The YAML is typed into the `Recipe` Java bean, and tests check its fields.
Spring Boot uses `application.properties` to avoid loading the app's configuration
through the deliberately downgraded YAML dependency.

For a manual repaired copy, edit the three version properties in `pom.xml` to the
targets above, then apply:

```sh
patch -p1 < docs/snakeyaml-migration.patch
mvn -Dmaven.repo.local=.cache/m2 clean verify
```

The essential code change is:

```java
Yaml yaml = new Yaml(new Constructor(Recipe.class, new org.yaml.snakeyaml.LoaderOptions()));
```

Keep the default restrictions; the migration does not enable arbitrary global
tags. Source code adaptation with the old jar still present is not a dependency
upgrade, so confirm the resolved version as well:

```sh
mvn -Dmaven.repo.local=.cache/m2 dependency:tree '-Dincludes=org.yaml:snakeyaml,org.apache.commons:commons-text,commons-io:commons-io'
```

## Verify the full matrix without changing the baseline

```sh
python3 scripts/verify-upgrades.py
```

Run this against the original baseline before editing it. It builds temporary
copies outside the project, applies the source migration only to the final case,
and retains logs in `.verification/`. Downloads are cached in `.cache/m2`.
Set `MAVEN_REPO_LOCAL` or `MAVEN` to use another Maven cache or executable.
The expected failure counts as a pass only for the relevant compiler diagnostic;
a dependency download failure does not count. Each Maven invocation has a
10-minute timeout. The script stops at the first unexpected result.

The tests cover YAML bean loading, text substitution, XML reading, both HTTP API
responses, and the home page through a Spring application context with MockMvc.
They check normal functionality; they do not prove security or scanner accuracy.

## Generation verification

The initial build was attempted in the generation environment but blocked before
compilation: Maven Central DNS resolution failed (`repo.maven.apache.org`).
The Spring Boot parent was not cached. Therefore the Java tests and upgrade matrix
have **not yet been verified**. Run the commands above with Maven Central access.

## Advisory and API references

- [SnakeYAML advisory: affected through 1.33; patched in 2.0](https://github.com/advisories/GHSA-mjmj-j48q-9wg2)
- [SnakeYAML 2.0 constructors](https://javadoc.io/static/org.yaml/snakeyaml/2.0/org/yaml/snakeyaml/constructor/Constructor.html)
- [Apache Commons Text security report](https://commons.apache.org/proper/commons-text/security.html)
- [Apache Commons IO security report](https://commons.apache.org/proper/commons-io/security.html)
- [Spring Boot 3.5.9 release](https://spring.io/blog/2025/12/18/spring-boot-3-5-9-available-now/)
