# Traceability

Made by `python3 -I tools/traceability.py <input directory>` from the names of the own tests; do not edit by hand.
Class names are those of `backend/src/main/java`, unless a path is given. Out of scope of this build: DOME-7 to DOME-9 and DOME-20 to DOME-23.

## Decisions

| Decision | Topic | Built in | Own tests that name it |
|---|---|---|---|
| D1 | Input scan hits in engine briefs | No code: about the input of the factory | - |
| D2 | Roles per operation | ApiOperation (roles), SecurityConfiguration | EveryOperationTest.sharedChecks |
| D3 | Token checks | SecurityConfiguration, application.yaml | DiscoveryTest.tokens |
| D4 | Content of the credential secret and write authentication | DomeAccess, DomeCredentials | OnboardingTest.noTokenEndpoint |
| D5 | Secret names, who writes the secret | TextRules, OpenBaoSecretStore, stack/openbao/bridge-policy.hcl | ContractTest.identifiers, OnboardingTest.refusedConnections |
| D6 | The DOME search query | Tmf620Catalogue | - |
| D7 | Retired DOME offerings in search results | Tmf620Translator (passes on what DOME returns) | - |
| D8 | Provider contact points | Tmf620Translator | - |
| D9 | Search retries and answers | SearchService, DomeRoutes | SearchTest.retried |
| D10 | Data from DOME | Tmf620Catalogue, Tmf620Translator, DomeErrors | DomeAdapterTest.reasons, OfferingTest.longReason, SearchTest.untrustedAnswers |
| D11 | Search schema not available | SchemaService, SearchService | - |
| D12 | Who puts the DOME schemas into the Schema Manager | SchemaService, src/main/resources (shipped schemas) | - |
| D13 | Neighbour contracts: base paths and failure answers | HttpSchemaManager | - |
| D14 | Publication schema: required fields and mapping | PublicationMapper | ProblemTest.schemaAndActions |
| D15 | External reference attribute for the look-up | Tmf620Catalogue, application.yaml | OfferingTest.severalFound |
| D16 | Offering found by the look-up before a retry | PublicationWork | OfferingTest.lostAnswer, OfferingTest.severalFound |
| D17 | DOME no longer knows the offering (404) | PublicationWork; read together with D41 | OfferingTest.failedChanges |
| D18 | Deactivation that DOME keeps refusing | DeactivationWork | - |
| D19 | Takeover of a stopped deactivation | Work items with a lease: WorkRoutes, JdbcWorkItemRepository | FailureTest.takeover |
| D20 | Deactivation per onboarding state | Onboarding (state rules) | DeactivationTest.approved |
| D21 | Offering orders by state | Offering (state rules), OfferingService | DeactivationTest.deleteWhileDeactivating, OfferingTest.whileWithdrawing |
| D22 | Time bounds for 'later' | PublicationWork, DomeProperties | PublicationWorkTest.circuitOpenTooLong, PublicationWorkTest.circuitClosesInTime, PublicationWorkTest.lastLookUp |
| D23 | Conditional requests and order of checks | RequestCheckFilter, SecurityConfiguration, the services | EveryOperationTest.sharedChecks, EveryOperationTest.oddIdentifiers, SearchTest.searchWithoutBody |
| D24 | Versions after re-creation and fields cleared | Onboarding, DiscoveryConfiguration | OnboardingTest.request, ProblemTest.discoveryConfiguration, DiscoveryTest.remove, OnboardingTest.requestAgain |
| D25 | Audit entries | TraceAndAuditFilter, PublicationWork, DeactivationWork | EveryOperationTest.sharedChecks |
| D26 | Own dependencies down or slow | ProblemAdvice, SearchService, application.yaml (time-outs) | StoreDownTest.storeDown |
| D27 | Limits | RequestCheckFilter, JsonBody, TextRules, SearchController | EveryOperationTest.chunked, OfferingTest.refusedPublications, OnboardingTest.refusedRequests, OnboardingTest.correction, SearchTest.limits, SearchTest.atTheLimits |
| D28 | Characters of aiServiceId | TextRules | ContractTest.identifiers, EveryOperationTest.oddIdentifiers, OfferingTest.refusedPublications |
| D29 | Empty or unchanged profile patch | OnboardingBody, Onboarding | OnboardingTest.unchangedProfile, OnboardingTest.mergePatch |
| D30 | Collection answers as objects | DiscoveryController, SearchController | - |
| D31 | Correlation id | TraceContext, TraceAndAuditFilter | DomeAdapterTest.trace |
| D32 | Health endpoints | application.yaml (management port) | EveryOperationTest.management |
| D33 | Content of the prepared onboarding request | OnboardingController | - |
| D34 | Term for an offering that may be in DOME | OfferingRepository, DeactivationWork | - |
| D35 | Offering record and DOME offering | Offering, DomeOffering | - |
| D36 | Publication connection in the data model | PublicationConnection | - |
| D37 | Owned and external classes | No table for external classes: db/changelog | - |
| D38 | Content negotiation and unknown properties | RequestCheckFilter, JsonBody | EveryOperationTest.acceptable, EveryOperationTest.notAcceptable |
| D39 | Smaller points the writers would guess | OnboardingBody, Onboarding, OfferingService | - |
| D40 | Contract changes (for the writers and for step 70 fuzzing) | openapi/dome-bridge-v1.yaml, ContractRoute | ContractTest.servedContract, SearchTest.searchWithoutBody |
| E1 | Identity provider, users and roles | stack/keycloak/simpl-realm.json | - |
| E2 | Store and secret store | stack/compose.yaml, stack/openbao | - |
| E3 | Stubs that keep state | stubs/ | - |
| E4 | Deployment values and ports for the tests | stack/compose.yaml | - |
| E5 | Test order without a store reset | No code: about the order of the tests; the API lets a test set up its own state | - |
| Q1 | Performance efficiency: response time and throughput | tools/measure.py, tools/silent-dome.sh, QUALITY.md | - |
| Q2 | Limits (capacity) | stack/compose.yaml, QUALITY.md | - |
| Q3 | Reliability: availability, recovery, backup | tools/restore-test.sh, QUALITY.md | - |
| Q4 | Design load and scaling | backend/charts, QUALITY.md | - |
| Q5 | Maintainability | backend/pom.xml, QUALITY.md | - |
| E6 | Reuse per capability | REUSE.md | - |
| D41 | DOME answers 404 to a retire | PublicationWork | DeactivationTest.unknownInDome, OfferingTest.withdrawUnknown |
| D42 | Where the Accept check (406) sits in the order of checks | RequestCheckFilter | EveryOperationTest.sharedChecks, EveryOperationTest.nothingDone |
| E7 | Test setup for a schema that is not in memory | stack.sh schema-forget | - |
| E8 | Test setup for configured quick-search attributes (DOME-6 AC21) | stack.sh quick-search | - |
| E9 | Quick-search attributes outside the four stub names | Tmf620Catalogue; the stub DomeStub | - |

## Stories and criteria

### DOME-1: [API] Federation Manager lists the declared DOME environments

Code: DiscoveryController, DomeProperties

| Criterion | What | Own tests |
|---|---|---|
| DOME-1/AC1 | I receive 200 OK | DiscoveryTest.environments |
| DOME-1/AC2 | I receive 403 Forbidden with a problem body | DiscoveryTest.environments |
| DOME-1/AC3 | I receive 401 Unauthorized | DiscoveryTest.environments |
| DOME-1/AC4 | I receive 200 OK with an empty items list | NoEnvironmentTest.noEnvironments |

### DOME-2: [API] Federation Manager enables DOME discovery for the data space

Code: DiscoveryController, DiscoveryService, SchemaService, HttpSchemaManager, JdbcDiscoveryConfigurationRepository

| Criterion | What | Own tests |
|---|---|---|
| DOME-2/AC1 | I receive 201 Created with environment sandbox and version 1 | DiscoveryTest.enable |
| DOME-2/AC2 | I receive 201 Created with environment sandbox | DiscoveryTest.enable |
| DOME-2/AC3 | I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:unknownEnvironment | DiscoveryTest.refusedEnable |
| DOME-2/AC4 | I receive 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:schemaNotLoaded | DiscoveryTest.refusedEnable |
| DOME-2/AC5 | I receive 403 Forbidden | DiscoveryTest.refusedEnable |
| DOME-2/AC6 | I receive 400 Bad Request with a problem body whose invalidParams names environment | DiscoveryTest.refusedEnable |
| DOME-2/AC7 | I receive 401 Unauthorized | DiscoveryTest.refusedEnable |
| DOME-2/AC8 | I receive 201 Created | DiscoveryTest.enable |
| DOME-2/AC9 | the structured log holds for each synchronous call one audit entry with the user or service account, the time, the operation as action and the result  | EveryOperationTest.sharedChecks, OnboardingTest.audited |
| DOME-2/AC10 | the structured log holds for each synchronous call one audit entry with the user or service account, the time, the operation as action and the result  | EveryOperationTest.sharedChecks, OnboardingTest.audited |
| DOME-2/AC11 | each answers 413 with problem type urn:problem-type:simpl:domeBridge:payloadTooLarge | EveryOperationTest.sharedChecks |
| DOME-2/AC12 | each answers 415 with problem type urn:problem-type:simpl:domeBridge:unsupportedMediaType | EveryOperationTest.sharedChecks |
| DOME-2/AC13 | each answers 406 with problem type urn:problem-type:simpl:domeBridge:notAcceptable | EveryOperationTest.sharedChecks |

### DOME-3: [API] Federation Manager views the DOME discovery configuration

Code: DiscoveryController, DiscoveryService

| Criterion | What | Own tests |
|---|---|---|
| DOME-3/AC1 | I receive 200 OK with environment sandbox and version 3 | DiscoveryTest.read |
| DOME-3/AC2 | I receive 404 Not Found | DiscoveryTest.read |
| DOME-3/AC3 | I receive 401 Unauthorized | DiscoveryTest.read |
| DOME-3/AC4 | I receive 403 Forbidden with a problem body | DiscoveryTest.read |
| DOME-3/AC5 | I receive 200 OK | SchemaMemoryTest.quickSearchAttributes |

### DOME-4: [API] Federation Manager changes the DOME environment of the discovery configuration

Code: DiscoveryController, DiscoveryService, JdbcDiscoveryConfigurationRepository

| Criterion | What | Own tests |
|---|---|---|
| DOME-4/AC1 | I receive 200 OK with environment production and version 3 | DiscoveryTest.change |
| DOME-4/AC2 | I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch | DiscoveryTest.change |
| DOME-4/AC3 | I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired | DiscoveryTest.change |
| DOME-4/AC4 | exactly one receives 200 OK and the other receives 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch | DiscoveryTest.simultaneous |

### DOME-5: [API] Federation Manager removes the DOME discovery configuration

Code: DiscoveryController, DiscoveryService, JdbcDiscoveryConfigurationRepository

| Criterion | What | Own tests |
|---|---|---|
| DOME-5/AC1 | I receive 204 No Content | DiscoveryTest.remove |
| DOME-5/AC2 | it receives 409 Conflict with problem type urn:problem-type:simpl:domeBridge:discoveryNotEnabled | SearchTest.notEnabled |
| DOME-5/AC3 | I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch | DiscoveryTest.remove |
| DOME-5/AC4 | I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired | DiscoveryTest.remove |
| DOME-5/AC5 | I receive 404 Not Found | DiscoveryTest.remove |
| DOME-5/AC6 | I receive 403 Forbidden | DiscoveryTest.remove |
| DOME-5/AC7 | I receive 401 Unauthorized | DiscoveryTest.remove |

### DOME-6: [API] Query Mapper Adapter searches the DOME Marketplace through the Bridge

Code: SearchController, SearchService, Tmf620Catalogue, Tmf620Translator, DomeRoutes, DomeCircuits

| Criterion | What | Own tests |
|---|---|---|
| DOME-6/AC1 | I receive 200 OK | SearchTest.match |
| DOME-6/AC2 | the query the Bridge sends to DOME matches translation on name, description, category name and product specification name | SearchTest.match |
| DOME-6/AC3 | the answer does not contain Translation AI | SearchTest.removedInDome |
| DOME-6/AC4 | it receives 503 Service Unavailable with problem type urn:problem-type:simpl:domeBridge:domeUnavailable within 10.5 seconds | SearchTest.silent |
| DOME-6/AC5 | it receives 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:domeError | SearchTest.domeError |
| DOME-6/AC6 | it receives 503 Service Unavailable with problem type urn:problem-type:simpl:domeBridge:domeUnavailable | SearchTest.circuit |
| DOME-6/AC7 | it receives 409 Conflict with problem type urn:problem-type:simpl:domeBridge:discoveryNotEnabled | SearchTest.notEnabled |
| DOME-6/AC8 | I receive 403 Forbidden | SearchTest.callers |
| DOME-6/AC9 | it receives 400 Bad Request with a problem body whose invalidParams names size | SearchTest.limits |
| DOME-6/AC10 | it receives 200 OK with Translation AI | SearchTest.filters |
| DOME-6/AC11 | I receive 401 Unauthorized | SearchTest.callers |
| DOME-6/AC12 | I receive 200 OK | SearchTest.filters |
| DOME-6/AC13 | I receive 200 OK with discoveryEnabled true | SearchTest.scope |
| DOME-6/AC14 | I receive 200 OK with discoveryEnabled false | SearchTest.scope |
| DOME-6/AC15 | I receive 403 Forbidden | SearchTest.scope |
| DOME-6/AC16 | a request reaches DOME | SearchTest.circuit |
| DOME-6/AC17 | a request reaches DOME | SearchTest.circuit |
| DOME-6/AC18 | a request reaches DOME | SearchTest.circuit |
| DOME-6/AC19 | it receives 200 OK with 20 offerings and total 25 | SearchTest.pages |
| DOME-6/AC20 | it receives 200 OK with 5 offerings and total 25 | SearchTest.pages |
| DOME-6/AC21 | the query the Bridge sends to DOME matches translation on name and product specification name only | SchemaMemoryTest.quickSearchAttributes |
| DOME-6/AC22 | it receives 400 Bad Request with a problem body whose invalidParams names size | SearchTest.limits |
| DOME-6/AC23 | it receives 200 OK | SearchTest.atTheLimits |
| DOME-6/AC24 | it receives 400 Bad Request with a problem body whose invalidParams names page | SearchTest.limits |
| DOME-6/AC25 | it receives 400 Bad Request with a problem body whose invalidParams names text | SearchTest.atTheLimits |
| DOME-6/AC26 | I receive 401 Unauthorized | SearchTest.scope |
| DOME-6/AC27 | it receives 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:schemaNotLoaded | SchemaMemoryTest.noSchema |

### DOME-10: [API] Federation Manager requests the onboarding of the data space into DOME

Code: OnboardingController, OnboardingBody, OnboardingService, Onboarding, JdbcOnboardingRepository

| Criterion | What | Own tests |
|---|---|---|
| DOME-10/AC1 | I receive 201 Created with state REQUESTED and version 1 | OnboardingTest.request |
| DOME-10/AC2 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OnboardingTest.requestWhileRunning |
| DOME-10/AC3 | I receive 201 Created with state REQUESTED | OnboardingTest.requestAgain |
| DOME-10/AC4 | I receive 403 Forbidden | OnboardingTest.refusedRequests |
| DOME-10/AC5 | I receive 400 Bad Request with a problem body whose invalidParams names contactEmail | ContractTest.emails, OnboardingTest.refusedRequests |
| DOME-10/AC6 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OnboardingTest.requestWhileRunning |
| DOME-10/AC7 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OnboardingTest.requestWhileRunning |
| DOME-10/AC8 | I receive 201 Created with state REQUESTED | OnboardingTest.requestAgain |
| DOME-10/AC9 | I receive 400 Bad Request with a problem body whose invalidParams names contactEmail | OnboardingTest.refusedRequests |
| DOME-10/AC10 | I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:unknownEnvironment | OnboardingTest.refusedRequests |
| DOME-10/AC11 | I receive 201 Created with state REQUESTED | OnboardingTest.requestAgain |
| DOME-10/AC12 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OnboardingTest.requestWhileRunning |
| DOME-10/AC13 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OnboardingTest.requestWhileRunning |
| DOME-10/AC14 | I receive 400 Bad Request with a problem body whose invalidParams names displayName | OnboardingTest.refusedRequests |
| DOME-10/AC15 | I receive 404 Not Found | OnboardingTest.request |

### DOME-11: [API] Federation Manager records the onboarding decision of DOME

Code: OnboardingController, OnboardingBody, OnboardingService, Onboarding, JdbcOnboardingRepository

| Criterion | What | Own tests |
|---|---|---|
| DOME-11/AC1 | I receive 200 OK with state APPROVED and version 2 | OnboardingTest.decisions |
| DOME-11/AC2 | I receive 200 OK with state REJECTED | OnboardingTest.rejection |
| DOME-11/AC3 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OnboardingTest.refusedDecisions |
| DOME-11/AC4 | I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch | OnboardingTest.refusedDecisions |
| DOME-11/AC5 | I receive 400 Bad Request with a problem body whose invalidParams names decision | OnboardingTest.refusedDecisions |
| DOME-11/AC6 | I receive 200 OK with state CLARIFICATION_REQUESTED and version 2 | OnboardingTest.decisions |
| DOME-11/AC7 | I receive 200 OK with state APPROVED and version 3 | OnboardingTest.decisions |
| DOME-11/AC8 | I receive 200 OK with state CLARIFICATION_REQUESTED and version 3 | OnboardingTest.decisions |
| DOME-11/AC9 | I receive 200 OK with decisionNote Missing legal entity | OnboardingTest.rejection |
| DOME-11/AC10 | I receive 404 Not Found | OnboardingTest.refusedDecisions |
| DOME-11/AC11 | I receive 403 Forbidden | OnboardingTest.refusedDecisions |
| DOME-11/AC12 | I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired | OnboardingTest.refusedDecisions |
| DOME-11/AC13 | I receive 403 Forbidden | OnboardingTest.refusedDecisions |

### DOME-12: [API] Federation Manager configures the publication connection with DOME

Code: OnboardingController, OnboardingBody, OnboardingService, Onboarding, JdbcOnboardingRepository, DomeAccess, OpenBaoSecretStore, SchemaService

| Criterion | What | Own tests |
|---|---|---|
| DOME-12/AC1 | I receive 200 OK with state CONNECTED and a publicationSchemaVersion | OnboardingTest.connect |
| DOME-12/AC2 | I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:credentialsRefused | OnboardingTest.failedConnect |
| DOME-12/AC3 | I receive 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:schemaNotLoaded | OnboardingTest.failedConnect |
| DOME-12/AC4 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OnboardingTest.refusedConnections |
| DOME-12/AC5 | neither the answer, nor GET /domeBridge/v1/onboarding, nor the technical log contains s3cr3t-value | OnboardingTest.connect |
| DOME-12/AC6 | I receive 403 Forbidden | OnboardingTest.refusedConnections |
| DOME-12/AC7 | I receive 200 OK with state CONNECTED | OnboardingTest.replaceSecret |
| DOME-12/AC8 | I receive 200 OK | OnboardingTest.connect |
| DOME-12/AC9 | I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:unknownSecretReference | OnboardingTest.failedConnect |
| DOME-12/AC10 | I receive 503 Service Unavailable with problem type urn:problem-type:simpl:domeBridge:domeUnavailable | OnboardingTest.failedConnect |
| DOME-12/AC11 | I receive 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:domeError | OnboardingTest.failedConnect |
| DOME-12/AC12 | I receive 200 OK with state CONNECTED | OnboardingTest.noTokenEndpoint |
| DOME-12/AC13 | I receive 404 Not Found | OnboardingTest.refusedConnections |
| DOME-12/AC14 | I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:credentialsRefused | OnboardingTest.replaceSecret |
| DOME-12/AC15 | I receive 400 Bad Request with a problem body whose invalidParams names credentialsSecretRef | OnboardingTest.refusedConnections |
| DOME-12/AC16 | I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch | OnboardingTest.refusedConnections |
| DOME-12/AC17 | I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired | OnboardingTest.refusedConnections |

### DOME-13: [API] Federation Manager updates the onboarding profile

Code: OnboardingController, OnboardingBody, OnboardingService, Onboarding, JdbcOnboardingRepository, OnboardingProfile

| Criterion | What | Own tests |
|---|---|---|
| DOME-13/AC1 | I receive 200 OK with version 5 and a profileChange in state PENDING | OnboardingTest.profileChange |
| DOME-13/AC2 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OnboardingTest.refusedProfileChanges, OnboardingTest.pendingAfterDeactivation |
| DOME-13/AC3 | I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch | OnboardingTest.refusedProfileChanges |
| DOME-13/AC4 | I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired | OnboardingTest.refusedProfileChanges |
| DOME-13/AC5 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OnboardingTest.refusedProfileChanges |
| DOME-13/AC6 | I receive 200 OK with the earlier displayName, version 6 and a profileChange in state REFUSED | OnboardingTest.profileChange |
| DOME-13/AC7 | I receive 200 OK with displayName Energy Data Space EU, version 6 and a profileChange in state CONFIRMED | OnboardingTest.profileChange |
| DOME-13/AC8 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OnboardingTest.refusedProfileChanges |
| DOME-13/AC9 | I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch | OnboardingTest.refusedProfileChanges |
| DOME-13/AC10 | I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired | OnboardingTest.refusedProfileChanges |
| DOME-13/AC11 | I receive 400 Bad Request with a problem body whose invalidParams names decision | OnboardingTest.refusedProfileChanges |
| DOME-13/AC12 | I receive 404 Not Found | OnboardingTest.refusedProfileChanges |
| DOME-13/AC13 | I receive 404 Not Found | OnboardingTest.refusedProfileChanges |
| DOME-13/AC14 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OnboardingTest.profileChange |
| DOME-13/AC15 | I receive 403 Forbidden | OnboardingTest.refusedProfileChanges |
| DOME-13/AC16 | I receive 403 Forbidden | OnboardingTest.refusedProfileChanges |
| DOME-13/AC17 | I receive 400 Bad Request with a problem body whose invalidParams names contactEmail | OnboardingTest.refusedProfileChanges |
| DOME-13/AC18 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OnboardingTest.pendingAfterDeactivation |
| DOME-13/AC19 | I receive 201 Created with state REQUESTED and no profileChange | OnboardingTest.pendingAfterDeactivation |

### DOME-14: [API] Federation Manager deactivates the onboarding of the data space

Code: OnboardingController, OnboardingBody, OnboardingService, Onboarding, JdbcOnboardingRepository, DeactivationWork, OpenBaoSecretStore

| Criterion | What | Own tests |
|---|---|---|
| DOME-14/AC1 | I receive 202 Accepted with state DEACTIVATING | DeactivationTest.withoutOfferings |
| DOME-14/AC2 | I receive 202 Accepted with state DEACTIVATING | DeactivationTest.withOfferings |
| DOME-14/AC3 | I receive 202 Accepted | DeactivationTest.remaining |
| DOME-14/AC4 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | DeactivationTest.withoutOfferings |
| DOME-14/AC5 | I receive 403 Forbidden | DeactivationTest.refused |
| DOME-14/AC6 | I receive 202 Accepted | DeactivationTest.withoutOfferings |
| DOME-14/AC7 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | DeactivationTest.whilePublishing |
| DOME-14/AC8 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:notOnboarded | DeactivationTest.whilePublishing |
| DOME-14/AC9 | I receive 202 Accepted | DeactivationTest.withOfferings |
| DOME-14/AC10 | I receive 202 Accepted | FailureTest.secretCannotBeDeleted |
| DOME-14/AC11 | I receive 404 Not Found | DeactivationTest.refused |
| DOME-14/AC12 | I receive 202 Accepted with state DEACTIVATING | DeactivationTest.whilePublishing |
| DOME-14/AC13 | I receive 202 Accepted with state DEACTIVATING | DeactivationTest.whileInWork |
| DOME-14/AC14 | I receive 202 Accepted with state DEACTIVATING | DeactivationTest.whileInWork |
| DOME-14/AC15 | I receive 202 Accepted with state DEACTIVATING | DeactivationTest.rejectedMeanwhile |
| DOME-14/AC16 | I receive 202 Accepted with state DEACTIVATING | DeactivationTest.remaining |
| DOME-14/AC17 | I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch | DeactivationTest.refused |
| DOME-14/AC18 | I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired | DeactivationTest.refused |
| DOME-14/AC19 | I receive 202 Accepted with state DEACTIVATING | DeactivationTest.lookUpFails |

### DOME-15: [API] Governance Authority AI services publish an AI service as a DOME offering

Code: OfferingController, OfferingService, PublicationWork, DomeGateway, Offering, JdbcOfferingRepository, PublicationMapper

| Criterion | What | Own tests |
|---|---|---|
| DOME-15/AC1 | I receive 202 Accepted with state PUBLISHING | OfferingTest.publishOnce |
| DOME-15/AC2 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:notOnboarded | OfferingTest.refusedPublications |
| DOME-15/AC3 | I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:mappingFailed whose invalidParams names provider | SchemaMemoryTest.mappingFails |
| DOME-15/AC4 | GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason and attempts 4 | OfferingTest.publishGivesUp |
| DOME-15/AC5 | I receive 200 OK with the existing record | OfferingTest.publishOnce |
| DOME-15/AC6 | I receive 403 Forbidden | OfferingTest.refusedPublications |
| DOME-15/AC7 | I receive 401 Unauthorized | OfferingTest.refusedPublications |
| DOME-15/AC8 | GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that contains category missing and attempts 1 | OfferingTest.publishRejected |
| DOME-15/AC9 | I receive 202 Accepted | OfferingTest.publishOnce |
| DOME-15/AC10 | I receive 202 Accepted with state PUBLISHING | OfferingTest.publishAfterFailed |
| DOME-15/AC11 | I receive 202 Accepted with state PUBLISHING | OfferingTest.publishAfterWithdrawn |
| DOME-15/AC12 | I receive 202 Accepted | OfferingTest.publishLiveAgain |
| DOME-15/AC13 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OfferingTest.publishOnce |
| DOME-15/AC14 | I receive 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:schemaNotLoaded | SchemaMemoryTest.noSchema |
| DOME-15/AC15 | another replica finishes the work | FailureTest.storeFailsAfterCreate |
| DOME-15/AC16 | it first looks the offering up in DOME by the data space and aiServiceId in the external reference attribute | FailureTest.storeFailsAfterCreate, OfferingTest.lostAnswer |
| DOME-15/AC17 | I receive 202 Accepted with state PUBLISHING and aiServiceVersion 1.1 | OfferingTest.publishAfterFailed |
| DOME-15/AC18 | I receive 202 Accepted with state PUBLISHING and aiServiceVersion 1.1 | OfferingTest.publishLiveAgain |
| DOME-15/AC19 | I receive 202 Accepted with state PUBLISHING and aiServiceVersion 1.1 | OfferingTest.publishAfterWithdrawn |
| DOME-15/AC20 | the look up by the external reference takes the new offering, not the retired one | OfferingTest.lostAnswer |
| DOME-15/AC21 | I receive 200 OK with the existing record | OfferingTest.whilePublishing |
| DOME-15/AC22 | one answer is 202 Accepted and the other is 200 OK with the same record | OfferingTest.simultaneousPublications |
| DOME-15/AC23 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OfferingTest.whilePublishing |
| DOME-15/AC24 | GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state PUBLISHED with attempts 2 | OfferingTest.publishAfterFailed |
| DOME-15/AC25 | GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with that failureReason and attempts 1 | OfferingTest.publishRejected |
| DOME-15/AC26 | the Bridge looks the offering up in DOME before it records the result | OfferingTest.lastAnswerLost |
| DOME-15/AC27 | GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that names the credentials and attempts 1 | OfferingTest.publishRejected, OfferingTest.publishWithoutCredentials |
| DOME-15/AC28 | GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that names the credentials and attempts 1 | OfferingTest.publishWithoutCredentials |
| DOME-15/AC29 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:notOnboarded | DeactivationTest.withoutOfferings, OfferingTest.refusedPublications |
| DOME-15/AC30 | I receive 400 Bad Request with a problem body whose invalidParams names aiServiceId | OfferingTest.refusedPublications |
| DOME-15/AC31 | I receive 400 Bad Request with a problem body whose invalidParams names aiServiceId | OfferingTest.refusedPublications |
| DOME-15/AC32 | I receive 404 Not Found | OfferingTest.publishOnce |
| DOME-15/AC33 | GET /domeBridge/v1/offerings/svc-1 later, within 380 seconds, answers state FAILED with a failureReason and no domeOfferingId | OfferingTest.lastLookUpFails |

### DOME-16: [API] Governance Authority AI services align a DOME offering with a new version

Code: OfferingController, OfferingService, PublicationWork, DomeGateway, Offering, JdbcOfferingRepository, PublicationMapper

| Criterion | What | Own tests |
|---|---|---|
| DOME-16/AC1 | I receive 202 Accepted with state ALIGNING | OfferingTest.align |
| DOME-16/AC2 | I receive 404 Not Found | OfferingTest.refusedChanges |
| DOME-16/AC3 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OfferingTest.refusedChanges |
| DOME-16/AC4 | GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state PUBLISHED with aiServiceVersion 1.1 and attempts 2 | OfferingTest.align |
| DOME-16/AC5 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OfferingTest.align |
| DOME-16/AC6 | I receive 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:schemaNotLoaded | SchemaMemoryTest.noSchema |
| DOME-16/AC7 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | DeactivationTest.whilePublishing |
| DOME-16/AC8 | another replica finishes the alignment | FailureTest.takeover |
| DOME-16/AC9 | GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with that failureReason and attempts 1 | OfferingTest.publishLiveAgain |
| DOME-16/AC10 | GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason and attempts 4 | OfferingTest.failedChanges |
| DOME-16/AC11 | GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that names the credentials and attempts 1 | OfferingTest.failedChanges |
| DOME-16/AC12 | GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that names the credentials and attempts 1 | OfferingTest.failedChanges |
| DOME-16/AC13 | I receive 403 Forbidden | OfferingTest.refusedChanges |
| DOME-16/AC14 | I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:mappingFailed whose invalidParams names provider | SchemaMemoryTest.mappingFails |
| DOME-16/AC15 | I receive 400 Bad Request with a problem body whose invalidParams names description | OfferingTest.refusedChanges |

### DOME-17: [API] Governance Authority AI services withdraw a DOME offering

Code: OfferingController, OfferingService, PublicationWork, DomeGateway, Offering, JdbcOfferingRepository

| Criterion | What | Own tests |
|---|---|---|
| DOME-17/AC1 | I receive 202 Accepted with state WITHDRAWING | OfferingTest.withdrawPublished |
| DOME-17/AC2 | I receive 404 Not Found | OfferingTest.withdrawPublished |
| DOME-17/AC3 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OfferingTest.withdrawPublished |
| DOME-17/AC4 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OfferingTest.whilePublishing |
| DOME-17/AC5 | I receive 202 Accepted with state WITHDRAWING | OfferingTest.withdrawWithoutId |
| DOME-17/AC6 | I receive 202 Accepted with state WITHDRAWING | OfferingTest.failedWithdrawal |
| DOME-17/AC7 | I receive 202 Accepted | OfferingTest.failedWithdrawal |
| DOME-17/AC8 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OfferingTest.align |
| DOME-17/AC9 | another replica finishes the withdrawal | FailureTest.takeover |
| DOME-17/AC10 | GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason and attempts 4 | OfferingTest.failedWithdrawal |
| DOME-17/AC11 | I receive 202 Accepted with state WITHDRAWING | OfferingTest.withdrawWithoutId |
| DOME-17/AC12 | GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that names the credentials and attempts 1 | OfferingTest.failedWithdrawal |
| DOME-17/AC13 | GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that names the credentials and attempts 1 | OfferingTest.withdrawWithoutCredentials |
| DOME-17/AC14 | I receive 403 Forbidden | OfferingTest.withdrawPublished |
| DOME-17/AC15 | I receive 202 Accepted with state WITHDRAWING | OfferingTest.withdrawLookUpFails |
| DOME-17/AC16 | I receive 202 Accepted with state WITHDRAWING | OfferingTest.withdrawUnknown |

### DOME-18: [API] Federation Manager withdraws a pending onboarding request

Code: OnboardingController, OnboardingBody, OnboardingService, Onboarding, JdbcOnboardingRepository

| Criterion | What | Own tests |
|---|---|---|
| DOME-18/AC1 | I receive 200 OK with state WITHDRAWN and onboardingVersion 2 | OnboardingTest.withdrawRequest |
| DOME-18/AC2 | I receive 200 OK with state WITHDRAWN and onboardingVersion 3 | OnboardingTest.withdrawRequest |
| DOME-18/AC3 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OnboardingTest.refusedWithdrawals |
| DOME-18/AC4 | I receive 403 Forbidden | OnboardingTest.refusedWithdrawals |
| DOME-18/AC5 | I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch | OnboardingTest.refusedWithdrawals |
| DOME-18/AC6 | I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired | OnboardingTest.refusedWithdrawals |
| DOME-18/AC7 | I receive 201 Created with state REQUESTED | OnboardingTest.requestAgain |
| DOME-18/AC8 | I receive 404 Not Found | OnboardingTest.refusedWithdrawals |

### DOME-19: [API] Federation Manager prepares the answer to a clarification request of DOME

Code: OnboardingController, OnboardingBody, OnboardingService, Onboarding, JdbcOnboardingRepository

| Criterion | What | Own tests |
|---|---|---|
| DOME-19/AC1 | I receive 200 OK with the message and onboardingVersion 2 | OnboardingTest.correction |
| DOME-19/AC2 | I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState | OnboardingTest.correction |
| DOME-19/AC3 | I receive 403 Forbidden | OnboardingTest.correction |
| DOME-19/AC4 | I receive 400 Bad Request with a problem body whose invalidParams names message | OnboardingTest.correction |
| DOME-19/AC5 | I receive 404 Not Found | OnboardingTest.correction |
| DOME-19/AC6 | I receive 200 OK | OnboardingTest.correction |
| DOME-19/AC7 | I receive 400 Bad Request with a problem body whose invalidParams names message | OnboardingTest.correction |
