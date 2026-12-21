# SonarQube Community Edition

Project key `simpl-open-contract-management-run7`, 2026-12-19T18:44:47, local container, 28 s. An observed check: it reports and never decides.

- Quality gate (Sonar way): OK
- Lines of code: 9281
- Reliability C: 2 bugs
- Security C: 3 vulnerabilities, 0 security hotspots to review
- Maintainability A: 6 code smells
- Duplicated lines: 0.0 %
- Java compiled classes: common/target/classes, contract-manager/target/classes, contract-ui/target/classes

Bugs, vulnerabilities and blocker or critical issues (first 30):

| Type | Severity | File | Line | Rule | Message |
|---|---|---|---|---|---|
| CODE_SMELL | BLOCKER | common/src/main/java/eu/simpl/contract/common/json/JsonBody.java | 108 | java:S1845 | Rename method "id" to prevent any misunderstanding/clash with field "ID". |
| CODE_SMELL | BLOCKER | common/src/main/java/eu/simpl/contract/common/json/JsonBody.java | 112 | java:S1845 | Rename method "participant" to prevent any misunderstanding/clash with field "PARTICIPANT". |
| CODE_SMELL | BLOCKER | contract-manager/src/main/java/eu/simpl/contract/manager/service/Outbox.java | 15 | java:S1845 | Rename field "NOTIFY" to prevent any misunderstanding/clash with method "notify" defined in superclass "java.lang.Object". |
| CODE_SMELL | BLOCKER | contract-manager/src/main/java/eu/simpl/contract/manager/service/Outbox.java | 46 | java:S1845 | Rename method "validate" to prevent any misunderstanding/clash with field "VALIDATE". |
| CODE_SMELL | BLOCKER | contract-manager/src/main/java/eu/simpl/contract/manager/service/Outbox.java | 50 | java:S1845 | Rename method "sign" to prevent any misunderstanding/clash with field "SIGN". |
| CODE_SMELL | BLOCKER | contract-manager/src/main/java/eu/simpl/contract/manager/service/Outbox.java | 54 | java:S1845 | Rename method "email" to prevent any misunderstanding/clash with field "EMAIL". |
| VULNERABILITY | MAJOR | contract-manager/src/main/resources/application.yaml | 73 | java:S5693 | The content length limit of 10485760 bytes is greater than the defined limit of 8388608; make sure it is safe here. |
| VULNERABILITY | MAJOR | contract-manager/src/main/resources/application.yaml | 74 | java:S5693 | The content length limit of 11534336 bytes is greater than the defined limit of 8388608; make sure it is safe here. |
| BUG | MAJOR | contract-manager/src/test/java/eu/simpl/contract/manager/it/IntegrationBase.java | 215 | java:S2142 | Either re-interrupt this method or rethrow the "InterruptedException" that can be caught here. |
| BUG | MAJOR | contract-ui/src/test/java/eu/simpl/contract/ui/ContractUiIntegrationTest.java | 97 | java:S2142 | Either re-interrupt this method or rethrow the "InterruptedException" that can be caught here. |
| VULNERABILITY | MINOR | stubs/stubs.py | 280 | python:S5332 | Using HTTP protocol is insecure. Use HTTPS instead. |
