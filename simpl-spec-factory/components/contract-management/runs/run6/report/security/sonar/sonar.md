# SonarQube Community Edition

Project key `simpl-open-contract-management-run6`, 2026-12-19T14:01:42, local container, 28 s. An observed check: it reports and never decides.

- Quality gate (Sonar way): OK
- Lines of code: 8700
- Reliability C: 1 bugs
- Security C: 11 vulnerabilities, 0 security hotspots to review
- Maintainability A: 1 code smells
- Duplicated lines: 0.7 %
- Java compiled classes: backend/contract-manager/target/classes, backend/contract-ui/target/classes

Bugs, vulnerabilities and blocker or critical issues (first 30):

| Type | Severity | File | Line | Rule | Message |
|---|---|---|---|---|---|
| BUG | MAJOR | backend/common/src/main/java/eu/simpl/contract/common/NeighbourResponse.java | 4 | java:S6218 | Override equals, hashCode and toString to consider array's content in the method |
| VULNERABILITY | MAJOR | backend/contract-manager/src/main/resources/application.yaml | 44 | java:S5693 | The content length limit of 10485760 bytes is greater than the defined limit of 8388608; make sure it is safe here. |
| VULNERABILITY | MAJOR | backend/contract-manager/src/main/resources/application.yaml | 45 | java:S5693 | The content length limit of 11534336 bytes is greater than the defined limit of 8388608; make sure it is safe here. |
| CODE_SMELL | BLOCKER | backend/contract-ui/src/test/java/eu/simpl/contract/ui/it/ContractUiIT.java | 102 | java:S1845 | Rename method "key" to prevent any misunderstanding/clash with field "KEY". |
| VULNERABILITY | MINOR | stubs/stubs.py | 299 | python:S5332 | Using HTTP protocol is insecure. Use HTTPS instead. |
| VULNERABILITY | MAJOR | tools/fuzz.py | 75 | python:S2245 | Make sure that using this pseudorandom number generator is safe here. |
| VULNERABILITY | MAJOR | tools/fuzz.py | 76 | python:S2245 | Make sure that using this pseudorandom number generator is safe here. |
| VULNERABILITY | MAJOR | tools/fuzz.py | 77 | python:S2245 | Make sure that using this pseudorandom number generator is safe here. |
| VULNERABILITY | MAJOR | tools/fuzz.py | 78 | python:S2245 | Make sure that using this pseudorandom number generator is safe here. |
| VULNERABILITY | MAJOR | tools/fuzz.py | 81 | python:S2245 | Make sure that using this pseudorandom number generator is safe here. |
| VULNERABILITY | MAJOR | tools/fuzz.py | 83 | python:S2245 | Make sure that using this pseudorandom number generator is safe here. |
| VULNERABILITY | MAJOR | tools/fuzz.py | 85 | python:S2245 | Make sure that using this pseudorandom number generator is safe here. |
| VULNERABILITY | MAJOR | tools/fuzz.py | 86 | python:S2245 | Make sure that using this pseudorandom number generator is safe here. |
