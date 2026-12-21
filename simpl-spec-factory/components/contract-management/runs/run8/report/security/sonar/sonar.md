# SonarQube Community Edition

Project key `simpl-open-contract-management-run8`, 2026-12-19T22:52:51, local container, 26 s. An observed check: it reports and never decides.

- Quality gate (Sonar way): OK
- Lines of code: 9444
- Reliability C: 2 bugs
- Security C: 3 vulnerabilities, 0 security hotspots to review
- Maintainability A: 2 code smells
- Duplicated lines: 3.4 %
- Java compiled classes: common/target/classes, contract-manager/target/classes, contract-ui/target/classes

Bugs, vulnerabilities and blocker or critical issues (first 30):

| Type | Severity | File | Line | Rule | Message |
|---|---|---|---|---|---|
| VULNERABILITY | MAJOR | contract-manager/src/main/resources/application.yaml | 41 | java:S5693 | The content length limit of 10485760 bytes is greater than the defined limit of 8388608; make sure it is safe here. |
| VULNERABILITY | MAJOR | contract-manager/src/main/resources/application.yaml | 42 | java:S5693 | The content length limit of 10551296 bytes is greater than the defined limit of 8388608; make sure it is safe here. |
| BUG | MAJOR | contract-manager/src/test/java/eu/simpl/contract/manager/it/Http.java | 98 | java:S2142 | Either re-interrupt this method or rethrow the "InterruptedException" that can be caught here. |
| CODE_SMELL | BLOCKER | contract-manager/src/test/java/eu/simpl/contract/manager/it/Infrastructure.java | 47 | java:S1845 | Rename method "stubs" to prevent any misunderstanding/clash with field "STUBS". |
| CODE_SMELL | BLOCKER | contract-manager/src/test/java/eu/simpl/contract/manager/it/Infrastructure.java | 51 | java:S1845 | Rename method "minio" to prevent any misunderstanding/clash with field "MINIO". |
| BUG | MAJOR | contract-ui/src/test/java/eu/simpl/contract/ui/it/Http.java | 98 | java:S2142 | Either re-interrupt this method or rethrow the "InterruptedException" that can be caught here. |
| VULNERABILITY | MINOR | stubs/stub.py | 267 | python:S5332 | Using HTTP protocol is insecure. Use HTTPS instead. |
