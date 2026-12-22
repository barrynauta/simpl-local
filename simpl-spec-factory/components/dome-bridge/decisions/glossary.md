# Glossary (final, step 30a): dome-bridge

Proposed 22 Dec 2026, not yet confirmed by the operator. Built from the step 23b draft (`validation/glossary.md`). The 9 terms that were `proposed` there are decided here (marked **decided**, with the decision id). The other 22 were `agreed` and are kept as they are. Use the term in the first column in code, tests, logs and reports; never use a retired synonym for the same meaning.

| Term | Definition | CDM class | API names | Retired synonyms | Decision |
|---|---|---|---|---|---|
| DOME Marketplace (DOME) | External marketplace with a TMF620 product catalogue. | none (external system) | none | 'DOME Product Catalogue' outside the architecture | agreed |
| Federation Manager | Governance Authority user who configures discovery, onboarding and the publication connection. | none (role) | realm role FEDERATION_MANAGER | none | agreed |
| Consumer | Participant user who searches the data space catalogues. | none (role) | none | none | agreed |
| GA AI services | The Governance Authority AI services: the caller that orders publication, alignment and withdrawal of an offering, with its own service account and the realm role dome-publisher. | none (external actor) | realm role dome-publisher | 'AI services client role', 'publisher'; 'Governance Authority AI services' only as the long form in prose | **decided** (D2, D39) |
| Query Mapper Adapter | Catalogue Service component that sends DOME searches to the Bridge and merges results. | none (external component) | realm role QUERY_MAPPER_ADAPTER | none | agreed |
| DOME environment | A DOME instance declared at deployment, with base URL and optional token endpoint. | DomeEnvironment (external: deployment values, D37) | DomeEnvironment; environment | none | agreed |
| Discovery configuration | The one setting per data space that enables DOME search. | DiscoveryConfiguration | DiscoveryConfiguration, DiscoveryConfigurationInput | 'DOME discovery enabled' as a noun | agreed |
| DOME search scope | The DOME Marketplace as an extra place a Consumer can search. | none (catalogue team) | Scope DOME; SearchScopeStatus.discoveryEnabled | 'DOME scope' | agreed |
| Quick-search attributes | Deployment list of DOME property paths the free text is matched on; configuration values that follow DOME (D6). | DiscoveryConfiguration.quickSearchAttributes | quickSearchAttributes | none | agreed |
| DOME search schema | Schema of the searchable fields of a DOME offering, shipped with the Bridge (D12). | DomeSchema type DOME_SEARCH (external: Schema Manager) | DomeSchema; searchSchemaVersion | none | agreed |
| DOME publication schema | Schema that maps an AI service description to a DOME offering; every listed field is required (D14). | DomeSchema type DOME_PUBLICATION (external: Schema Manager) | DomeSchema; publicationSchemaVersion | none | agreed |
| DOME offering | An offering as DOME holds it; DOME is authoritative. Its identity is the domeOfferingId. | DomeOffering (external: DOME) | DomeOfferingSummary (its id is the domeOfferingId); Offering.domeOfferingId | 'offering' alone; 'productOffering' outside the DOME adapter and stub | **decided** (D35) |
| Offering record | What the Bridge keeps about the publication of one AI service, keyed by aiServiceId. | Offering | Offering | 'record' alone, 'offering' alone | **decided** (D35) |
| Live offering | An offering record with a domeOfferingId whose state is not WITHDRAWN; it may exist in DOME. Deactivation retires every live offering. | Offering (rule) | domeOfferingId plus state; problem type offeringsStillPublished means 'live offerings remain'; remainingOfferings lists aiServiceIds | 'published offering' for this meaning ('published' means the state PUBLISHED only) | **decided** (D34) |
| AI service | A data space AI service that may be flagged for publication. | AiService (external: GA AI services) | aiServiceId, aiServiceVersion, description | 'data space AI service' | agreed |
| Publish | Create the DOME offering of an AI service. | Offering.state | publishOffering; PUBLISHING | 'publication request' as a verb | agreed |
| Align | Bring the DOME offering up to date with a change or a new version of the AI service. The DOME call is a patch. | Offering.state | alignOffering; ALIGNING; OfferingChange | 'propagate'; 'patch' except for the DOME call; 'change' except for the body name OfferingChange | **decided** (D39, D-011) |
| Withdraw offering | Retire the DOME offering of an AI service (lifecycleStatus retired). | Offering.state | withdrawOffering; WITHDRAWING, WITHDRAWN | 'delete' for the DOME side | agreed |
| Onboarding | The membership of the data space in DOME and its state. | Onboarding | Onboarding, OnboardingRequest | none | agreed |
| Onboarding profile | How the data space is presented in DOME. | OnboardingProfile | OnboardingProfile, OnboardingProfilePatch | 'DOME profile' outside the UI | agreed |
| Profile change | A prepared change of the profile that waits for DOME's answer. | ProfileChange | ProfileChange; ProfileDecision | 'pending change' as a noun | agreed |
| Onboarding decision | DOME's answer to the request, entered by the Federation Manager. | OnboardingDecision | OnboardingDecision; decisionNote, domeReference (stored and returned, D39) | 'result', 'DOME result' | agreed |
| Clarification | DOME asks for more information before it decides. | OnboardingDecision.decision | CLARIFICATION_REQUESTED | 'clarification or correction' | agreed |
| Onboarding correction | The prepared answer of the Federation Manager to a clarification. | Correction (proposed CDM name OnboardingCorrection, back to step 02) | CorrectionInput, CorrectionPackage, prepareOnboardingCorrection | 'answer to a clarification', 'correction' alone | **decided** (D39) |
| Onboarding withdrawal | The prepared withdrawal of an undecided onboarding request. | Withdrawal (proposed CDM name OnboardingWithdrawal, back to step 02) | WithdrawalPackage, withdrawOnboardingRequest | 'withdrawal' alone for the onboarding | **decided** (D39) |
| Publication connection | The set-up that lets the Bridge write offerings with the data space's credentials: the credential secret name and the publication schema version. | none yet (value object of Onboarding proposed, D36) | PublicationConnectionInput, putPublicationConnection | 'connect' as a noun | agreed |
| DOME credential | The machine credential DOME gave the data space (clientId, clientSecret, and accessToken without a token endpoint, D4). | none (never stored by the Bridge) | never in the API | 'machine credential' | agreed |
| Credential secret | The OpenBao entry secret/dome-bridge/<name> that holds the DOME credential; the Bridge stores only its name (D4, D5). | Onboarding: credentialSecretName (D36), secretRemovalRequired | credentialsSecretRef (the name); secretRemovalRequired | 'DOME credential secret', 'secret reference' for the entry itself | **decided** (D4, D5) |
| Deactivation | Leaving DOME: withdraw the live offerings, delete the credential secret, end the onboarding. | Onboarding.state | deactivateOnboarding; DEACTIVATING, DEACTIVATED; deactivationFailure | none | agreed |
| Degraded (DOME part) | DOME failed or was too slow; data space results are still returned. | none (catalogue team) | dome.status DEGRADED; Bridge 502 domeError, 503 domeUnavailable | none | agreed |
| DOME rejection | A DOME answer that is not a technical error: any 4xx other than 408 and 429, 401 and 403 included. A 404 on a retire is not one: it records WITHDRAWN (D41, proposed). Recorded with its reason, never retried. DOME 'rejects' offerings and onboarding requests and 'refuses' credentials and profile changes. | Offering.failureReason; OnboardingDecision | FAILED with failureReason; REJECTED; REFUSED | 'refuses' for an offering | **decided** (D17, D39; D41 proposed) |

## States

One name per state. CDM value = API value everywhere; the UI labels are the keys of `specs/ux/texts.json`.

### Discovery configuration

| State | Meaning | Version |
|---|---|---|
| (exists) | Discovery is enabled | starts at 1 at each create, +1 per change (D24) |
| (none) | Discovery not enabled; search answers 409 discoveryNotEnabled | none |

### Onboarding.state

| State | Reached by | Left by | Notes |
|---|---|---|---|
| REQUESTED | requestOnboarding (from none, WITHDRAWN, REJECTED, DEACTIVATED) | decision, withdrawal | version continues across requests (D24) |
| CLARIFICATION_REQUESTED | recordOnboardingDecision | decision, withdrawal | DOME may ask again |
| WITHDRAWN | withdrawOnboardingRequest | requestOnboarding | |
| APPROVED | recordOnboardingDecision | putPublicationConnection, deactivateOnboarding (D20) | |
| REJECTED | recordOnboardingDecision | requestOnboarding | |
| CONNECTED | putPublicationConnection; failed deactivation | deactivateOnboarding | the only state that allows publish, align and profile changes |
| DEACTIVATING | deactivateOnboarding (from APPROVED or CONNECTED) | end of the deactivation work item | publish and align refused; withdraw follows the record table (D21) |
| DEACTIVATED | all live offerings withdrawn, secret deleted or secretRemovalRequired | requestOnboarding | |

Deactivation from REQUESTED, CLARIFICATION_REQUESTED, REJECTED, WITHDRAWN, DEACTIVATING or DEACTIVATED: 409 invalidState (D20).

### Offering record state (no screen)

| State | Reached by | Notes |
|---|---|---|
| PUBLISHING | publishOffering | |
| PUBLISHED | DOME accepted the create or the patch; or the look-up before a retry found it (D16) | |
| ALIGNING | alignOffering | |
| WITHDRAWING | withdrawOffering, or the deactivation | |
| WITHDRAWN | DOME offering retired, or DOME answers 404 to the retire (D41), or no domeOfferingId and none found by the look-up | |
| FAILED | a DOME rejection (404 on a patch included, D17; a 404 on a retire records WITHDRAWN, D41), or technical retries spent, or a failed look-up, or an unreadable secret | live when it has a domeOfferingId |

DOME side: a withdrawn offering has lifecycleStatus `retired`. Search results pass on what DOME returns (D7).

### Profile change

| State | Reached by |
|---|---|
| PENDING | patchOnboardingProfile (not for an empty or unchanged patch, D29) |
| CONFIRMED | recordProfileDecision |
| REFUSED | recordProfileDecision |

### Other value sets

| Set | Values |
|---|---|
| Onboarding decision | APPROVED, REJECTED, CLARIFICATION_REQUESTED |
| DOME schema type | DOME_SEARCH, DOME_PUBLICATION |
| Result origin | DOME |
| Search scope (catalogue team) | DATA_SPACE, DOME |
| DOME part status (catalogue team) | OK, DEGRADED, ERROR |
| Audit result (D25) | accepted, success, failure |
