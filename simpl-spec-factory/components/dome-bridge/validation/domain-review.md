# Domain review (step 23b): dome-bridge

The domain language of this component is in good shape. State values are the same in the CDM, the API, the criteria and the UI. The open points are a few words with two meanings, a few gaps in the CDM and one unstated rule about retired offerings.

Inputs: CDM is `specs/architecture/CDM.md` (not in the project CDM snapshot, and `sources.yaml` maps no CDM or context CDM). Findings F-nnn are from step 20b (`ac-findings.json`) and are not repeated here. Two of them matter most for the domain language: F-003 (whether a search shows `retired` DOME offerings, a blocker there) and F-007 (deactivation from APPROVED has no criterion).

## Totals

16 findings: 0 blockers, 4 major, 12 minor. Glossary: 31 terms (22 agreed, 9 proposed, 0 open).

| Rule | Major | Minor |
|---|---|---|
| DDD-01 | 0 | 2 (D-010, D-011) |
| DDD-02 | 2 (D-001, D-002) | 2 (D-012, D-013) |
| DDD-03 | 0 | 1 (D-014) |
| DDD-06 | 1 (D-003) | 1 (D-005) |
| DDD-08 | 0 | 1 (D-006) |
| DDD-09 | 0 | 1 (D-008) |
| DDD-12 | 0 (see F-003, F-007) | 0 |
| DDD-13 | 1 (D-004) | 0 |
| DDD-14 | 0 | 1 (D-009) |
| MSV-03 | 0 | 1 (D-015) |
| API-01 | 0 | 1 (D-007) |
| DATA-02 | 0 | 1 (D-016) |

## Five findings with most impact

1. D-001: 'published' means both the state PUBLISHED and 'live in DOME', which includes FAILED records.
2. D-002: 'offering' names both the Bridge record and the DOME object.
3. D-003: the publication connection and the credential secret name are not in the CDM.
4. D-004: the CDM does not mark which concepts are owned elsewhere.
5. D-006: CDM attributes are missing, among them the proposed values of a profile change.

## Blockers

None from this step (step 20b has blockers of its own, among them F-003). The pairs on main paths are either mapped in writing (withdrawn and retired) or fixed in behaviour by the criteria.

## Word pairs from step 12b

| Pair | Verdict |
|---|---|
| offering, offering record | real: D-002 |
| credential, secret | harmless: the credential is the content, the secret is its store entry, the reference is its name. In the glossary |
| withdrawn, retired | harmless: written mapping (A6, DOME-17). Side effect on search: 20b F-003 |
| change, patch, align | minor: D-011 |
| active, connected | minor: D-012 |
| 'withdraw' for request and offering | harmless in the API (two qualified operations); CDM name in D-005 |
| onboarding, onboarding request | harmless: the request is the undecided phase |
| correction, answer to a clarification | minor: D-005, glossary term 'onboarding correction' |
| rejects, refuses | minor: D-010 |
| degraded, domeError, domeUnavailable | harmless: mapping written (ARCHITECTURE 4.2, 4.3) |
| DOME discovery enabled, DOME search scope | harmless: one follows from the other |
| publication request, publishOffering | harmless |

## Rule by rule

| Rule | Verdict | Evidence |
|---|---|---|
| DDD-01 one term per concept | partly | D-010, D-011; main nouns are stable |
| DDD-02 one meaning per term | partly | D-001, D-002, D-012, D-013 |
| DDD-03 glossary | not met | D-014; draft in glossary.md |
| DDD-04 same value sets | met, with one gap | onboarding, offering, profile change, decision and schema type are equal; adapter sets not in CDM (D-007) |
| DDD-05 UI label mapping | met | text keys per state in SCREENS SC3, SC4 |
| DDD-06 exposed object in CDM | partly | D-003, D-005 |
| DDD-07 wrappers add no concept | partly | deactivationFailure and unsupportedCriteria (D-006) |
| DDD-08 attribute names | partly | D-006 |
| DDD-09 one identity name | partly | D-008; aiServiceId is used everywhere else |
| DDD-10 value objects without id | met | only entities carry ids |
| DDD-11 change through the root | met | /onboarding/* and /offerings/{aiServiceId} |
| DDD-12 states once, operations match | partly | requirements and architecture agree; 20b F-003, 20b F-007 |
| DDD-13 external concepts marked | not met | D-004 |
| DDD-14 one translation place | partly | AD-02; D-009 |
| DDD-15 context map | partly | ARCHITECTURE sections 1 and 2 show dependencies and owners of components, not of concepts (D-004) |
| MACH-02 published interfaces only | met | I1 to I10; the adapter and Schema Manager deltas are still proposals (C1, S2) |
| MSV-01 one bounded context | met | the Bridge owns DOME configuration, onboarding and offering records (DOME-R22, R24) |
| MSV-02 own data store | met | DOME-R24, AD-12 |
| MSV-03 events | not met (SHOULD) | D-015 |
| API-01 CDM per API | partly | CDM.md covers the Bridge and schema types; D-007 |
| DATA-01 CDM exists | met | CDM.md |
| DATA-02, DATA-03 LDM and PDM | not met | D-016 |
| DATA-04, 05, 06, 08, 09, 12, 13 | met | business classes, labelled associations with multiplicities, no ids or audit fields |
| DATA-07 value lists | met | state, decision and type attributes list values |
| DATA-10 business types | partly | attributes have no types |
| DATA-11, DATA-15 no technical flags | partly | secretRemovalRequired |
| DATA-14 no API mechanics | met | no request or response classes |
| DATA-16 no duplicates | met | |
| DATA-17 to DATA-25 LDM and PDM content | not applicable | no LDM or PDM (D-016) |
| DATA-26 to DATA-28 change discipline | not applicable | first version |
| DATA-29 versioned together | partly | the API is 1.0.0-draft; CDM.md has no version of its own |

## Entities

| Business object | CDM class | Owner; marked? | Identity and names | States: operations (ACs) |
|---|---|---|---|---|
| DOME environment | DomeEnvironment | deployment; not marked | name; `environment` elsewhere | none |
| Discovery configuration | DiscoveryConfiguration | Bridge; not marked | singleton; `version` | enabled or absent: put (DOME-2, 4), delete (DOME-5) |
| Onboarding | Onboarding | Bridge; not marked | singleton; `version` | 8 states, see glossary (DOME-10 to 14, 18) |
| Onboarding profile | OnboardingProfile | Bridge | value object | changed by confirmed change (DOME-13/AC7) |
| Profile change | ProfileChange | Bridge | value object | PENDING, CONFIRMED, REFUSED (DOME-13) |
| Decision, correction, withdrawal | OnboardingDecision, Correction, Withdrawal | Bridge; decision is DOME's | value objects, no id | recorded or prepared (DOME-11, 18, 19) |
| Publication connection | none (D-003) | Bridge | secret name | set and replaced (DOME-12) |
| Offering record | Offering | Bridge; not marked | aiServiceId; `remainingOfferings` items | 6 states (DOME-14 to 17) |
| DOME offering | DomeOffering | DOME; not marked (D-004) | `id`, `domeOfferingId` (D-008) | retired (DOME-17/AC1); search rule open (20b F-003) |
| AI service | AiService | AI services or catalogue; not marked | aiServiceId | none here |
| DOME schema | DomeSchema | Schema Manager; not marked | type and version | loaded (DOME-2, 12) |

## Boundaries

- DOME: TMF620 terms stay in the adapter (AD-02). Exceptions: quick-search property paths (D-009). `lifecycleStatus retired` appears in criteria only as the DOME side check.
- Catalogue Service: scope and DOME part status are its terms, in its contract delta (D-007).
- Schema Manager: the Bridge uses `DomeSchema` with the same name in both contracts and the CDM.
- AI services: the description is passed as an open object in their terms and mapped with the publication schema (AD-06).
- OpenBao: the API shows only a secret name.
- External classes against context CDMs: not checked, because `sources.yaml` names no context CDM.

## 23a triage

3 hits: 1 real, 2 harmless.

| Hit | Verdict | Reason |
|---|---|---|
| dome-bridge: no CDM | harmless | `specs/architecture/CDM.md` covers the API; it is not mapped in the snapshot, so the script could not compare. Class and attribute gaps were checked by hand (D-003, D-005, D-006) |
| query-mapper-adapter: no CDM | real | Scope and DOME part status are in no CDM (D-007) |
| schema-manager: no CDM | harmless | `DomeSchema` with type, version and fields matches CDM.md |

For the factory set-up: mapping CDM.md under `cdm:` in `sources.yaml` would let 23a compare names.
