# Glossary and data model

The words of this component, from the glossary of the specifications. Code, tests and logs use the first column.

| Term | Meaning | CDM class | In the API |
|---|---|---|---|
| DOME Marketplace (DOME) | External marketplace with a TMF620 product catalogue. | none (external system) | none |
| Federation Manager | Governance Authority user who configures discovery, onboarding and the publication connection. | none (role) | realm role FEDERATION_MANAGER |
| Consumer | Participant user who searches the data space catalogues. | none (role) | none |
| GA AI services | The Governance Authority AI services: the caller that orders publication, alignment and withdrawal of an offering, with its own service account and the realm role dome-publisher. | none (external actor) | realm role dome-publisher |
| Query Mapper Adapter | Catalogue Service component that sends DOME searches to the Bridge and merges results. | none (external component) | realm role QUERY_MAPPER_ADAPTER |
| DOME environment | A DOME instance declared at deployment, with base URL and optional token endpoint. | DomeEnvironment (external: deployment values, D37) | DomeEnvironment; environment |
| Discovery configuration | The one setting per data space that enables DOME search. | DiscoveryConfiguration | DiscoveryConfiguration, DiscoveryConfigurationInput |
| DOME search scope | The DOME Marketplace as an extra place a Consumer can search. | none (catalogue team) | Scope DOME; SearchScopeStatus.discoveryEnabled |
| Quick-search attributes | Deployment list of DOME property paths the free text is matched on; configuration values that follow DOME (D6). | DiscoveryConfiguration.quickSearchAttributes | quickSearchAttributes |
| DOME search schema | Schema of the searchable fields of a DOME offering, shipped with the Bridge (D12). | DomeSchema type DOME_SEARCH (external: Schema Manager) | DomeSchema; searchSchemaVersion |
| DOME publication schema | Schema that maps an AI service description to a DOME offering; every listed field is required (D14). | DomeSchema type DOME_PUBLICATION (external: Schema Manager) | DomeSchema; publicationSchemaVersion |
| DOME offering | An offering as DOME holds it; DOME is authoritative. Its identity is the domeOfferingId. | DomeOffering (external: DOME) | DomeOfferingSummary (its id is the domeOfferingId); Offering.domeOfferingId |
| Offering record | What the Bridge keeps about the publication of one AI service, keyed by aiServiceId. | Offering | Offering |
| Live offering | An offering record with a domeOfferingId whose state is not WITHDRAWN; it may exist in DOME. Deactivation retires every live offering. | Offering (rule) | domeOfferingId plus state; problem type offeringsStillPublished means 'live offerings remain'; remainingOfferings lists aiServiceIds |
| AI service | A data space AI service that may be flagged for publication. | AiService (external: GA AI services) | aiServiceId, aiServiceVersion, description |
| Publish | Create the DOME offering of an AI service. | Offering.state | publishOffering; PUBLISHING |
| Align | Bring the DOME offering up to date with a change or a new version of the AI service. The DOME call is a patch. | Offering.state | alignOffering; ALIGNING; OfferingChange |
| Withdraw offering | Retire the DOME offering of an AI service (lifecycleStatus retired). | Offering.state | withdrawOffering; WITHDRAWING, WITHDRAWN |
| Onboarding | The membership of the data space in DOME and its state. | Onboarding | Onboarding, OnboardingRequest |
| Onboarding profile | How the data space is presented in DOME. | OnboardingProfile | OnboardingProfile, OnboardingProfilePatch |
| Profile change | A prepared change of the profile that waits for DOME's answer. | ProfileChange | ProfileChange; ProfileDecision |
| Onboarding decision | DOME's answer to the request, entered by the Federation Manager. | OnboardingDecision | OnboardingDecision; decisionNote, domeReference (stored and returned, D39) |
| Clarification | DOME asks for more information before it decides. | OnboardingDecision.decision | CLARIFICATION_REQUESTED |
| Onboarding correction | The prepared answer of the Federation Manager to a clarification. | Correction (proposed CDM name OnboardingCorrection, back to step 02) | CorrectionInput, CorrectionPackage, prepareOnboardingCorrection |
| Onboarding withdrawal | The prepared withdrawal of an undecided onboarding request. | Withdrawal (proposed CDM name OnboardingWithdrawal, back to step 02) | WithdrawalPackage, withdrawOnboardingRequest |
| Publication connection | The set-up that lets the Bridge write offerings with the data space's credentials: the credential secret name and the publication schema version. | none yet (value object of Onboarding proposed, D36) | PublicationConnectionInput, putPublicationConnection |
| DOME credential | The machine credential DOME gave the data space (clientId, clientSecret, and accessToken without a token endpoint, D4). | none (never stored by the Bridge) | never in the API |
| Credential secret | The OpenBao entry secret/dome-bridge/<name> that holds the DOME credential; the Bridge stores only its name (D4, D5). | Onboarding: credentialSecretName (D36), secretRemovalRequired | credentialsSecretRef (the name); secretRemovalRequired |
| Deactivation | Leaving DOME: withdraw the live offerings, delete the credential secret, end the onboarding. | Onboarding.state | deactivateOnboarding; DEACTIVATING, DEACTIVATED; deactivationFailure |
| Degraded (DOME part) | DOME failed or was too slow; data space results are still returned. | none (catalogue team) | dome.status DEGRADED; Bridge 502 domeError, 503 domeUnavailable |
| DOME rejection | A DOME answer that is not a technical error: any 4xx other than 408 and 429, 401 and 403 included. A 404 on a retire is not one: it records WITHDRAWN (D41, proposed). Recorded with its reason, never retried. DOME 'rejects' offerings and onboarding requests and 'refuses' credentials and profile changes. | Offering.failureReason; OnboardingDecision | FAILED with failureReason; REJECTED; REFUSED |

## From the API to the data model

The CDM is the Common Data Model of the Bridge (`CDM.md` of the architecture). Value sets have the same values in the CDM, the API, the domain enums and the checks of the tables.

| API schema | CDM class | Domain class | Table |
|---|---|---|---|
| DomeEnvironment | DomeEnvironment, external | DomeProperties.Environment | none, a deployment value |
| DomeEnvironmentList | wrapper of DomeEnvironment | none | none |
| DiscoveryConfiguration, DiscoveryConfigurationInput | DiscoveryConfiguration | DiscoveryConfiguration | discovery_configuration |
| SearchRequest, SearchResult | wrappers of a search | SearchCriteria, SearchResult | none |
| SearchScopeStatus | none, says whether a DiscoveryConfiguration exists | none | none |
| DomeOfferingSummary | DomeOffering, external | DomeOffering | none, DOME holds it |
| Onboarding, OnboardingRequest | Onboarding | Onboarding | onboarding |
| OnboardingProfile, OnboardingProfilePatch | OnboardingProfile | OnboardingProfile | onboarding |
| ProfileChange, ProfileDecision | ProfileChange | ProfileChange | onboarding, columns profile_change_* |
| OnboardingDecision | OnboardingDecision | OnboardingDecision | onboarding, columns dome_reference and decision_note |
| CorrectionInput, CorrectionPackage | OnboardingCorrection | none, prepared and not stored | none |
| WithdrawalPackage | OnboardingWithdrawal | none, prepared and not stored | none |
| PublicationConnectionInput | PublicationConnection | PublicationConnection | onboarding, columns credential_secret_name and publication_schema_version |
| Offering, OfferingRequest, OfferingChange | Offering, with AiService (external) as its source | Offering | offering |
| none | DomeSchema, external | DomeSchema | none, the Schema Manager holds it |
| none | none, technical | WorkItem | work_item |
| Problem and the named answers | none, technical | ProblemType, ProblemException | none |
