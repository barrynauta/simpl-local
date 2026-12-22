# SonarQube Community Edition

Project key `simpl-open-dome-bridge-run1`, 2026-12-22T23:04:12, local container, 38 s. An observed check: it reports and never decides.

- Quality gate (Sonar way): OK
- Lines of code: 24904
- Reliability C: 196 bugs
- Security E: 5 vulnerabilities, 0 security hotspots to review
- Maintainability A: 9 code smells
- Duplicated lines: 0.2 %
- Java compiled classes: backend/target/classes

Bugs, vulnerabilities and blocker or critical issues (first 30):

| Type | Severity | File | Line | Rule | Message |
|---|---|---|---|---|---|
| VULNERABILITY | MAJOR | backend/charts/dome-bridge/templates/deployment.yaml | 26 | kubernetes:S6870 | Specify a storage limit for this container. |
| BUG | MAJOR | backend/src/main/java/eu/europa/ec/simpl/domebridge/adapter/in/rest/TextRules.java | 15 | java:S5998 | Refactor this repetition that can lead to a stack overflow for large inputs. |
| CODE_SMELL | BLOCKER | backend/src/main/java/eu/europa/ec/simpl/domebridge/adapter/out/schema/HttpSchemaManager.java | 28 | java:S1845 | Rename field "json" to prevent any misunderstanding/clash with field "JSON". |
| CODE_SMELL | BLOCKER | backend/src/main/java/eu/europa/ec/simpl/domebridge/application/SchemaService.java | 29 | java:S1845 | Rename field "shipped" to prevent any misunderstanding/clash with field "SHIPPED". |
| CODE_SMELL | BLOCKER | backend/src/main/java/eu/europa/ec/simpl/domebridge/domain/OnboardingProfile.java | 10 | java:S1845 | Rename field "DESCRIPTION" to prevent any misunderstanding/clash with field "description". |
| CODE_SMELL | BLOCKER | backend/src/main/java/eu/europa/ec/simpl/domebridge/domain/OnboardingProfile.java | 12 | java:S1845 | Rename field "WEBSITE" to prevent any misunderstanding/clash with field "website". |
| VULNERABILITY | CRITICAL | backend/src/test/java/eu/europa/ec/simpl/domebridge/adapter/out/dome/SelfSigned.java | 18 | java:S5443 | Make sure publicly writable directories are used safely here. |
| VULNERABILITY | BLOCKER | backend/src/test/java/eu/europa/ec/simpl/domebridge/adapter/out/dome/SelfSigned.java | 39 | java:S6437 | Revoke and change this password, as it is compromised. |
| VULNERABILITY | BLOCKER | backend/src/test/java/eu/europa/ec/simpl/domebridge/adapter/out/dome/SelfSigned.java | 39 | java:S6437 | Revoke and change this password, as it is compromised. |
| CODE_SMELL | BLOCKER | backend/src/test/java/eu/europa/ec/simpl/domebridge/it/OnboardingTest.java | 24 | java:S1845 | Rename method "request" to prevent any misunderstanding/clash with field "REQUEST" defined in superclass "eu.europa.ec.simpl.domebridge.it.BridgeTest". |
| CODE_SMELL | BLOCKER | backend/src/test/java/eu/europa/ec/simpl/domebridge/it/SchemaMemoryTest.java | 21 | java:S1845 | Rename field "schemas" to prevent any misunderstanding/clash with field "SCHEMAS" defined in superclass "eu.europa.ec.simpl.domebridge.it.BridgeTest". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/ApiOperation.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/ContractRoute.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/DiscoveryController$DiscoveryConfigurationBody.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/DiscoveryController$DomeEnvironment.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/DiscoveryController$DomeEnvironmentList.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/DiscoveryController.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/JsonBody.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/OfferingController$OfferingBody.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/OfferingController.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/OnboardingBody$Change.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/OnboardingBody$DeactivationFailure.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/OnboardingBody$Profile.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/OnboardingBody.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/OnboardingController$CorrectionPackage.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/OnboardingController$ProfileVerdict.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/OnboardingController$WithdrawalPackage.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/OnboardingController.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/ProblemAdvice.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
| BUG | MAJOR | reports/jacoco/eu.europa.ec.simpl.domebridge.adapter.in.rest/ProblemErrorValve.html | 1 | Web:S5256 | Add "<th>" headers to this "<table>". |
