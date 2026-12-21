# SonarQube Community Edition

Project key `simpl-open-contract-management-run9`, 2026-12-20T19:00:31, local container, 30 s. An observed check: it reports and never decides.

- Quality gate (Sonar way): OK
- Lines of code: 9197
- Reliability A: 0 bugs
- Security D: 6 vulnerabilities, 0 security hotspots to review
- Maintainability A: 1 code smells
- Duplicated lines: 0.0 %
- Java compiled classes: common/target/classes, contract-manager/target/classes, contract-ui/target/classes, target/classes

Bugs, vulnerabilities and blocker or critical issues (first 30):

| Type | Severity | File | Line | Rule | Message |
|---|---|---|---|---|---|
| VULNERABILITY | CRITICAL | contract-manager/src/main/java/eu/simpl/contract/manager/service/DocumentTypes.java | 50 | java:S5443 | Make sure publicly writable directories are used safely here. |
| VULNERABILITY | MAJOR | contract-manager/src/main/resources/application.yml | 43 | java:S5693 | The content length limit of 10485760 bytes is greater than the defined limit of 8388608; make sure it is safe here. |
| VULNERABILITY | MAJOR | contract-manager/src/main/resources/application.yml | 44 | java:S5693 | The content length limit of 11534336 bytes is greater than the defined limit of 8388608; make sure it is safe here. |
| VULNERABILITY | MINOR | contract-manager/src/test/java/eu/simpl/contract/manager/it/ManagerTestSupport.java | 90 | java:S4036 | Make sure the "PATH" variable only contains fixed, unwriteable directories. |
| CODE_SMELL | BLOCKER | contract-manager/src/test/java/eu/simpl/contract/manager/it/ManagerTestSupport.java | 250 | java:S1845 | Rename method "key" to prevent any misunderstanding/clash with field "KEY". |
| VULNERABILITY | MINOR | infra/postgres/Dockerfile | 12 | docker:S6471 | Scratch images run as "root" by default. Make sure it is safe here. |
| VULNERABILITY | MINOR | stubs/stubs.py | 279 | python:S5332 | Using HTTP protocol is insecure. Use HTTPS instead. |
