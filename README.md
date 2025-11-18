JUnit tests are located under `src/test/java/MainTest.java` (JUnit 5).

Recommended: use Maven to run tests.

1) Ensure Maven is installed (or generate the Maven Wrapper locally):
   mvn -v

2) Run tests:
```cmd
mvn test
```

If you don't have Maven but want a wrapper, run locally once (on a machine with Maven):
```cmd
mvn -N io.takari:maven:wrapper
```
This will generate `mvnw`, `mvnw.cmd` and the `.mvn/wrapper` directory so other users can run `./mvnw test` without installing Maven.

Notes:
- I removed the temporary self-contained `TestRunner` to keep the repository clean; the canonical tests are in `src/test/java/MainTest.java` and are executed by Maven/JUnit.
- If you want, I can add the real Maven Wrapper files into the repository; I need permission to download and include the `maven-wrapper.jar` binary or you can generate the wrapper locally and commit it.
