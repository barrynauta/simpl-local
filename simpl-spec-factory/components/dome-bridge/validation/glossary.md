# Glossary (draft): dome-bridge

Step 23b. Proposals, not decisions. Definitions are taken from the specs. Status: `agreed` = the sources use one term; `proposed` = one term chosen among synonyms; `open` = the sources disagree on the meaning. 'D-nnn' points to domain-findings.json. DOME-7 to 9 and 20 to 23 are out of scope and listed for context.

Terms: 31 (22 agreed, 9 proposed, 0 open).

| Term | Definition | CDM class | API schema and fields | Stories, ACs, steps | Synonyms found | Status |
|---|---|---|---|---|---|---|
| DOME Marketplace (DOME) | External marketplace with a TMF620 product catalogue (REQUIREMENTS section 3). | none (external system) | none | DOME-1 to DOME-23; BP-DOME.01 to .12 | 'DOME', 'DOME Marketplace', 'DOME Product Catalogue' (architecture) | agreed |
| Federation Manager | Governance Authority user who configures discovery, onboarding and the publication connection (section 3). | none (role) | security roles of I1, I2, I5 | DOME-1 to 5, 10 to 14, 18, 19; BP-DOME.01, .02, .06 to .10 | role FEDERATION_MANAGER (operator decision) | agreed |
| Consumer | Participant user who searches the data space catalogues (section 3). | none (role) | none | DOME-7, 8; BP-DOME.03 | none | agreed |
| GA AI services | Governance Authority AI services that ask for publication, alignment and withdrawal (section 3). | none (external actor) | service account of I6 | DOME-14/AC6, AC8; DOME-15 to 17; BP-DOME.11, .12 | 'Governance Authority AI services', 'AI services client role', 'dome-publisher' (D-013) | proposed |
| Query Mapper Adapter | Catalogue Service component that sends DOME searches and merges results (section 3). | none (external component) | service account of I3 | DOME-6, 7; BP-DOME.04, .05 | none | agreed |
| DOME environment | A DOME instance declared at deployment, with base URL and optional token endpoint (AD-09). | DomeEnvironment | DomeEnvironment; environment (string, name) in DiscoveryConfiguration, Onboarding, Offering | DOME-1, 2, 4, 10, 12; BP-DOME.01 | none | agreed |
| Discovery configuration | The one setting per data space that enables DOME search (Q9, AD-03). | DiscoveryConfiguration | DiscoveryConfiguration, DiscoveryConfigurationInput | DOME-2 to 5, 20; BP-DOME.01, .02 | 'DOME discovery enabled' (the configuration exists) | agreed |
| DOME search scope | The DOME Marketplace as an extra place a Consumer can search (DOME-R05). | none (D-007) | Scope=DOME; SearchScopeStatus.discoveryEnabled | DOME-6/AC13, AC14; DOME-7, 8; BP-DOME.03 | 'DOME scope', 'search scope of the data space' | agreed |
| Quick-search attributes | Deployment list of fields the free text is matched on (DOME-R09). | DiscoveryConfiguration.quickSearchAttributes | DiscoveryConfiguration.quickSearchAttributes | DOME-3, 6 | none (D-009) | agreed |
| DOME search schema | Schema of the searchable fields and shown properties of a DOME offering (DOME-R04). | DomeSchema (type DOME_SEARCH) | DomeSchema; DiscoveryConfiguration.searchSchemaVersion | DOME-2, 6, 9; BP-DOME.01 | DOME_SEARCH | agreed |
| DOME publication schema | Schema that maps an AI service to a DOME offering (DOME-R15). | DomeSchema (type DOME_PUBLICATION) | DomeSchema; Onboarding.publicationSchemaVersion | DOME-12, 15, 16; BP-DOME.08 | DOME_PUBLICATION | agreed |
| DOME offering | An offering as DOME holds it; DOME is authoritative (DOME-R08). | DomeOffering | DomeOfferingSummary (id, origin, name, description, href, providerContacts, properties); Offering.domeOfferingId, href | DOME-6 to 8, 14 to 17; BP-DOME.04, .05, .11, .12 | 'offering' alone (D-002); 'productOffering' (stub, TMF620); 'offering information' (UI label of properties) | proposed |
| Offering record | What the Bridge keeps about the publication of one AI service (DOME-15 How). | Offering | Offering (aiServiceId, aiServiceVersion, state, domeOfferingId, href, failureReason, attempts, environment) | DOME-14 to 17; BP-DOME.11, .12 | 'offering', 'record' (D-002) | proposed |
| Live offering | An offering record with a domeOfferingId that is not WITHDRAWN (DOME-14 How). | Offering (rule, not in CDM) | Offering.domeOfferingId + state | DOME-14, 15, 17 | 'published offering' (D-001) | proposed |
| AI service | A data space AI service that may be flagged for publication (DOME-R18). | AiService | aiServiceId, aiServiceVersion, description (OfferingRequest, OfferingChange) | DOME-14 to 17; BP-DOME.11, .12 | 'data space AI service' | agreed |
| Publish | Create the DOME offering of an AI service (DOME-R18). | Offering.state | publishOffering; PUBLISHING | DOME-15; BP-DOME.11 | 'publication request' | agreed |
| Align | Bring the DOME offering up to date with a change or new version (DOME-R19). | Offering.state | alignOffering; ALIGNING; OfferingChange | DOME-16; BP-DOME.12 | 'change', 'propagate', 'patch' (D-011) | proposed |
| Withdraw offering | Retire the DOME offering of an AI service (DOME-R20, A6). | Offering.state | withdrawOffering; WITHDRAWING, WITHDRAWN | DOME-14, 17; BP-DOME.12 | 'retire' (DOME lifecycleStatus retired; written mapping A6) | agreed |
| Onboarding | The membership of the data space in DOME and its state (DOME-R12, R13). | Onboarding | Onboarding; OnboardingRequest | DOME-10 to 14, 18, 19, 21, 23; BP-DOME.06 to .10 | 'onboarding request' (the undecided phase) | agreed |
| Onboarding profile | How the data space is presented in DOME (DOME-R16, DOME-13). | OnboardingProfile | OnboardingProfile, OnboardingProfilePatch | DOME-10, 13, 18, 22; BP-DOME.09 | 'DOME profile' (UI, DOME-22) | agreed |
| Profile change | A prepared change of the profile that waits for DOME's answer (DOME-13). | ProfileChange | ProfileChange; ProfileDecision | DOME-13, 22; BP-DOME.09 | 'pending change', 'answer of DOME' (decision) | agreed |
| Onboarding decision | DOME's answer to the request, entered by the Federation Manager (DOME-R13, A5). | OnboardingDecision | OnboardingDecision; Onboarding.decisionNote, domeReference | DOME-11; BP-DOME.07 | 'result', 'DOME result' | agreed |
| Clarification | DOME asks for more information before it decides (DOME-R13). | OnboardingDecision.decision | CLARIFICATION_REQUESTED | DOME-11, 19; BP-DOME.07 | 'clarification or correction' | agreed |
| Onboarding correction | The prepared answer to a clarification (DOME-R13, DOME-19). | Correction | CorrectionInput, CorrectionPackage | DOME-19; BP-DOME.07 | 'answer to a clarification', 'correction or additional information' (D-005) | proposed |
| Onboarding withdrawal | The prepared withdrawal of an undecided request (DOME-R12, DOME-18). | Withdrawal | WithdrawalPackage; withdrawOnboardingRequest | DOME-18; BP-DOME.06 | 'withdrawal' (D-005) | proposed |
| Publication connection | The set-up that lets the Bridge write offerings with the data space's credentials (DOME-R14). | missing (D-003) | PublicationConnectionInput; putPublicationConnection | DOME-12, 21; BP-DOME.08 | 'connect', 'connection' | agreed |
| DOME credential | The machine credential DOME gave the data space (DOME-R14). | missing (D-003) | never sent through the API | DOME-12, 14 to 17; BP-DOME.08 | 'DOME credentials', 'machine credential' | agreed |
| Credential secret | The entry in OpenBao that holds the DOME credential; known by its name (AD-08). | missing (D-003); Onboarding.secretRemovalRequired | PublicationConnectionInput.credentialsSecretRef; Onboarding.secretRemovalRequired | DOME-12, 14 to 17; BP-DOME.10 | 'secret', 'DOME credential secret', 'secret reference' | proposed |
| Deactivation | Leaving DOME: withdraw live offerings, remove the credential, end the onboarding (DOME-R17). | Onboarding.state | deactivateOnboarding; DEACTIVATING, DEACTIVATED; deactivationFailure | DOME-14, 23; BP-DOME.10 | none | agreed |
| Degraded (DOME part) | DOME failed or was too slow; data space results are still returned (DOME-R10, R11). | missing (D-007) | dome.status=DEGRADED; Bridge 502 domeError, 503 domeUnavailable | DOME-7, 8; BP-DOME.04, .05 | 'DOME unavailable notice' (UI) | agreed |
| DOME rejection | A no from DOME that is recorded and not retried (DOME-R18). | Offering.failureReason; OnboardingDecision | REJECTED; FAILED with failureReason | DOME-11, 14 to 17 | 'refuses' (D-010) | proposed |

## Value sets

UI labels are the keys in `specs/ux/texts.json`. 'CDM = API' means the same values.

### Onboarding.state

| CDM and API value | Set by (operation) | ACs | UI |
|---|---|---|---|
| REQUESTED | requestOnboarding | DOME-10/AC1, AC3, AC8, AC11; DOME-18/AC7 | Requested |
| CLARIFICATION_REQUESTED | recordOnboardingDecision | DOME-11/AC6, AC8; DOME-19 | Clarification requested |
| WITHDRAWN | withdrawOnboardingRequest | DOME-18/AC1, AC2 | Withdrawn |
| APPROVED | recordOnboardingDecision | DOME-11/AC1, AC7 | Approved |
| REJECTED | recordOnboardingDecision | DOME-11/AC2, AC9 | Rejected |
| CONNECTED | putPublicationConnection; failed deactivation | DOME-12/AC1, AC12; DOME-14/AC3, AC19 | Connected |
| DEACTIVATING | deactivateOnboarding | DOME-14/AC1, AC2 (from APPROVED: no AC, 20b F-007) | Deactivating |
| DEACTIVATED | end of deactivation | DOME-14/AC1, AC2, AC16 | Deactivated |

### Offering record state (CDM = API; no screen)

| Value | Set by | ACs |
|---|---|---|
| PUBLISHING | publishOffering | DOME-15/AC1, AC10 to AC12, AC17 to AC19 |
| PUBLISHED | DOME accepts | DOME-15/AC1, AC24; DOME-16/AC1, AC4 |
| ALIGNING | alignOffering | DOME-16/AC1, AC5, AC8 |
| FAILED | DOME rejects or retries spent | DOME-15/AC4, AC8, AC25 to AC28, AC33; DOME-16/AC9 to AC12; DOME-17/AC7, AC10, AC12, AC13, AC15 |
| WITHDRAWING | withdrawOffering, deactivation | DOME-17/AC1, AC5, AC6, AC9 |
| WITHDRAWN | DOME offering retired, or none found | DOME-14/AC2, AC9, AC15; DOME-17/AC1, AC5, AC11 |

DOME side: a withdrawn offering has lifecycleStatus `retired` (A6). Whether search shows it is open (20b F-003).

### Profile change

| CDM and API value | Set by | ACs | UI |
|---|---|---|---|
| PENDING | patchOnboardingProfile | DOME-13/AC1 | Pending change |
| CONFIRMED | recordProfileDecision | DOME-13/AC7 | DOME confirmed the change |
| REFUSED | recordProfileDecision | DOME-13/AC6 | DOME refused the change |

### Other sets

| Set | Values | CDM | API | UI |
|---|---|---|---|---|
| Onboarding decision | APPROVED, REJECTED, CLARIFICATION_REQUESTED | same | same | Approved, Rejected, Clarification requested |
| DOME schema type | DOME_SEARCH, DOME_PUBLICATION | same | same | none |
| Result origin | DOME | DomeOffering.origin | DomeOfferingSummary.origin | From DOME |
| Search scope | DATA_SPACE, DOME | missing | adapter delta | Also search the DOME Marketplace |
| DOME part status | OK, DEGRADED, ERROR | missing | adapter delta | degraded and error notices |
