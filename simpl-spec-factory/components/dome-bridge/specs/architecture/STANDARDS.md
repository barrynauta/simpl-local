# DOME Marketplace Bridge: approved baseline (standards, methods and approaches)

Status: draft. Every entry needs its owner's approval. Changed only through an ADR in `adr/`.

| Id | Entry | Kind | Applies to | Owner (role) | Status |
|---|---|---|---|---|---|
| STD-01 | Simpl-Open business processes and high-level requirements on code.europa.eu (foundations/business-processes): BP02F, BP02G, BP06 v2.0, SA12 | requirements source | step 1 | Simpl-Open product owner | adopted |
| STD-02 | Simpl-Open capability map: the Bridge realises Resource Discovery (Integration dimension), Marketplace and Search engine business services; Schema Management (Data dimension) | architecture | step 2 | Simpl-Open architect | adopted |
| STD-03 | Bridge positioning: a Simpl-Open bridge is part of Simpl-Open, named as such, realising existing capabilities; reuse, do not rebuild | architecture | steps 2, 5 | Simpl-Open architect | adopted (Jul 2026) |
| STD-04 | OpenAPI 3, API first, versioned path (/domeBridge/v1), RFC 9457 problem details, conditional requests (ETag, If-Match) for concurrent changes of the configurations and the onboarding, not of offerings ([ADR 0001](adr/0001-offering-concurrency.md)); the Belgif REST guide is authoritative (rules API-06, API-24, API-46), and a departure from it in SC-3's sprint 6 API contract is a bug (A10) | API guideline | steps 2, 3, 4, 5 | Simpl-Open architect | proposed; applies to steps 2 and 4 by the approver's decision (V5 of step 4, 22 Dec 2026) until the Simpl-Open architect adopts it |
| STD-05 | TM Forum TMF620 Product Catalogue Management v4 as the DOME interface | interoperability standard | steps 2, 5 | DOME initiative | adopted (D1.1.2) |
| STD-06 | Apache Camel as integration framework of the Bridge (ADR-01 of RI-DOME-01) | technology | steps 2, 5 | SC3 architect | adopted |
| STD-07 | Service account between the Query Mapper Adapter and the Bridge (ADR-02 of RI-DOME-01) | security | steps 2, 5 | SC3 architect | adopted |
| STD-08 | Technology stack of the integration domain: [technology-stack-dome-bridge.yaml](technology-stack-dome-bridge.yaml) (Java 25, Spring Boot 4.1.3, Camel 4.22.3, JDBC with Liquibase, PostgreSQL of the GA agent, Helm sub-chart; from the upstream develop branch, 19 Dec 2026) | technology stack | steps 2, 5, 6 | Simpl-Open architect | proposed, versions to freeze |
| STD-09 | Ports and adapters (hexagonal) inside each service; anti-corruption layer at every external interface | pattern | steps 2, 5 | Simpl-Open architect | proposed |
| STD-10 | Resilience patterns for external calls: timeout, bounded retry, circuit breaker, degraded answer | pattern | steps 2, 4, 5, 6 | Simpl-Open architect | proposed; applies to steps 2 and 4 by the approver's decision (V5 of step 4, 22 Dec 2026) until the Simpl-Open architect adopts it |
| STD-11 | Simpl-Open NFR01 to NFR15 (foundations, non-functional requirements) | quality | all steps | Simpl-Open product owner | adopted |
| STD-12 | Acceptance criteria in Given, When, Then; one action per criterion; main and corner criteria | method | step 3 | Simpl-Open product owner | adopted |
| STD-13 | SAIL engine rules (DDD, MACH, MSV, OWT, OWA, REUSE, NFR, SOA, BLG), numbered by factory step 11 | guideline rules | steps 2 to 6 | operator | adopted |
| STD-14 | Licence EUPL-1.2; repository layout as the other Simpl-Open components (Dockerfile, charts/, documents/, openapi/, LICENSE, NOTICE, CHANGELOG.md, README.md, sonar-project.properties, pipeline.variables.sh) | policy | step 5 | Simpl-Open product owner | adopted |
| STD-15 | AI risk: AI Act tier minimal; data level 1: the input is public programme material and the business owner's dictation of 21 Dec 2026 | policy | factory run | governance owner | proposed |
| STD-16 | User interface: WCAG 2.1 level AA (with label in name), and participant-fe-components for the Governance Authority UI ([ADR 0002](adr/0002-ui-accessibility-and-components.md); rule NFR-10) | user interface and accessibility | steps 4, 5, 6 | designer | adopted (22 Dec 2026, ADR 0002) |
