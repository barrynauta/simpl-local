# Input specs: Onboarding

Frozen input set for the Onboarding run, collected **2026-12-02** with `collect_specs.py` (engine cab0c12). The factory works from these files only. Do not refresh them in place: a new copy is a new, dated input set. Run journal: `../RUN-JOURNAL.md`.

## What is here

| Folder | Content | Source |
|---|---|---|
| `stories/` | 132 user stories, one file each, converted on the local model (Mistral Small 3.2 through Ollama), so the story text did not leave the machine; at that time (Nov 2026) the stories were not public. They are now published on code.europa.eu under simpl-open/foundations/requirements, and a new input set takes them from there (collect_stories.py --from-requirements). 2 fell back to the plain conversion (SIMPL-5114, SIMPL-7923). Kinds: {'UI': 71, 'API': 56, 'other': 5}. | Jira SIMPL: every non-cancelled Story in the onboarding epics, without the three agent-credential epics (journal O5) |
| `api/onboarding-be/` | `onboarding-v1.yaml` (42 operations), `onboarding-tier1-v2.yaml` (3), `applicationinfo-v1.yaml` (1) | code.europa.eu `simpl/simpl-open/governance/participant-management/onboarding/onboarding/onboarding-be`, commit `6b7b9d1` (2026-11-26) |
| `consumed-api/documentvalidator/` | **Added 8 Dec 2026 (journal O40), not in the set of 2 Dec; used from run 4. Moved 9 Dec from `api/` to `consumed-api/`: Onboarding calls it, it does not serve it.** `documentvalidator-v1.yaml`: the external validation service that content check rules call (D22) | code.europa.eu `simpl/simpl-open/security/access-control-and-trust/supporting-security-services/common/iaa-common`, `simpl-api-iaa/src/main/resources/static/openapi/`, commit `7a4b390f` (2026-11-17) |
| `functional/bp03a-onboarding-participant-providers/` | BP03A: README, 3A.1 to 3A.6, dynamic view, TCV dynamic view, 8 figures | code.europa.eu `simpl/simpl-open/foundations/business-processes`, commit `027b831` (2026-11-30) |
| `functional/confluence-onboarding-request-state-machine/` | **Added 8 Dec 2026 (journal O35), not in the set of 2 Dec; used from run 4.** Page text, transition tables per diagram page (V2 current, V1 old, draft v3), rule evaluation and composite rule logic, the four pictures and the draw.io source | Confluence page 'Onboarding Request State Machine', id 25329978, version 55 (2026-03-12) |
| data model | `cdm/onboarding-be-6b7b9d1.md` in the project folder | onboarding-be at the API commit (journal O4) |

## Not included, on purpose

- **Upstream source code and tests** (onboarding-be, onboarding-fe). Spec-only generation; they may be used afterwards as a check, never as input.
- **The 11 cancelled stories** of the onboarding epics, and the **19 stories of the agent-credential epics** SIMPL-2257, SIMPL-32450, SIMPL-32443 (other components; checked only as hand-overs in step 22b). Full candidate list: `../story-candidates.md`.
- **Review comments**, links and authors of the stories.
- **The obsolete trees** `development/iaa/onboarding` and `development/iaa/fe-onboarding`.

## Story index

| Key | Kind | Status | Summary |
|---|---|---|---|
| [SIMPL-246](stories/SIMPL-246.md) | UI | Ready for DG Acceptance | [UI] Onboarding administration dashboard - access granted |
| [SIMPL-255](stories/SIMPL-255.md) | UI | Ready for DG Acceptance | [UI] Onboarding administration dashboard - access denied |
| [SIMPL-256](stories/SIMPL-256.md) | UI | Ready for DG Acceptance | [UI] Dataspace participant user view ressources/documentation |
| [SIMPL-257](stories/SIMPL-257.md) | UI | Ready for DG Acceptance | [UI] Applicant dataspace participant user requests for onboarding credentials |
| [SIMPL-259](stories/SIMPL-259.md) | UI | Ready for DG Acceptance | [UI] Applicant dataspace participant user access Public Dataspace Onboarding Site - access denied |
| [SIMPL-260](stories/SIMPL-260.md) | UI | Ready for DG Acceptance | [UI] Applicant dataspace participant user access Public Dataspace Onboarding Site - access granted |
| [SIMPL-261](stories/SIMPL-261.md) | UI | Ready for DG Acceptance | [UI] User Responsible for Onboarding Completes the Onboarding Request Form |
| [SIMPL-263](stories/SIMPL-263.md) | UI | Ready for DG Acceptance | [UI] Applicant dataspace participant user view "in progress" onboarding request |
| [SIMPL-264](stories/SIMPL-264.md) | UI | DevTeam PBI is ready for Implementation check | [UI] Applicant dataspace participant user view "approved" onboarding request |
| [SIMPL-266](stories/SIMPL-266.md) | UI | Ready for DG Acceptance | [UI] Applicant dataspace participant user view "rejected" onboarding request |
| [SIMPL-271](stories/SIMPL-271.md) | UI | Ready for DG Acceptance | [UI] Onboarding administration dashboard for users without NOTARY role – access denied |
| [SIMPL-272](stories/SIMPL-272.md) | UI | Ready for DG Acceptance | [UI] Onboarding administration dashboard for users with NOTARY role – access granted |
| [SIMPL-273](stories/SIMPL-273.md) | UI | Ready for DG Acceptance | [UI] Onboarding administration dashboard for NOTARY role – no requests |
| [SIMPL-274](stories/SIMPL-274.md) | UI | Ready for DG Acceptance | [UI] Onboarding administration dashboard for NOTARY role – requests are present |
| [SIMPL-275](stories/SIMPL-275.md) | UI | Ready for DG Acceptance | [UI] Onboarding administration dashboard for NOTARY role – requests ordering |
| [SIMPL-276](stories/SIMPL-276.md) | UI | Ready for DG Acceptance | [UI] Onboarding administration dashboard for NOTARY role – requests filtering |
| [SIMPL-277](stories/SIMPL-277.md) | UI | Ready for DG Acceptance | [UI] Onboarding administration dashboard for NOTARY role – requests detail |
| [SIMPL-278](stories/SIMPL-278.md) | UI | Ready for DG Acceptance | [UI] Onboarding administration dashboard for NOTARY role – requests approval and rejection |
| [SIMPL-1148](stories/SIMPL-1148.md) | UI | Ready for DG Acceptance | [UI] Onboarding administration dashboard for NOTARY role - viewing Identity Attributes for applicant partipant |
| [SIMPL-1152](stories/SIMPL-1152.md) | UI | Ready for DG Acceptance | [UI] Onboarding administration dashboard for NOTARY role - selecting Identity Attributes for applicant partipant |
| [SIMPL-2815](stories/SIMPL-2815.md) | UI | Ready for DG Acceptance | [UI] Improvement on Applicant dataspace participant user requests for onboarding credentials |
| [SIMPL-3910](stories/SIMPL-3910.md) | UI | Ready for DG Acceptance | [UI] [Improvement] Applicant dataspace participant user requests for onboarding credentials |
| [SIMPL-4637](stories/SIMPL-4637.md) | UI | Ready for DG Acceptance | [UI] Onboarding request summary page |
| [SIMPL-4649](stories/SIMPL-4649.md) | UI | Ready for DG Acceptance | [UI] Dataspace Governace Authority request more documents for an onboarding request |
| [SIMPL-4650](stories/SIMPL-4650.md) | UI | Ready for DG Acceptance | [UI] Applicant dataspace participant fill the request of more documents |
| [SIMPL-4652](stories/SIMPL-4652.md) | UI | Ready for DG Acceptance | [UI] Dataspace Governace Authority view all the documents attached to an onboarding request |
| [SIMPL-4653](stories/SIMPL-4653.md) | UI | Ready for DG Acceptance | [UI] Applicant dataspace participant view all the documents attached to an onboarding request |
| [SIMPL-4655](stories/SIMPL-4655.md) | UI | Ready for DG Acceptance | [UI] Dataspace Governace Authority write comments into an onboarding request |
| [SIMPL-4690](stories/SIMPL-4690.md) | UI | Ready for DG Acceptance | [UI] Applicant dataspace participant write comments into an onboarding request |
| [SIMPL-4697](stories/SIMPL-4697.md) | UI | Ready for DG Acceptance | [UI] Dataspace Governace Authority write a rejection cause in a rejected onboarding request |
| [SIMPL-4699](stories/SIMPL-4699.md) | UI | Ready for DG Acceptance | [UI] Applicant dataspace participant see rejection cause in the reject onboarding request |
| [SIMPL-4746](stories/SIMPL-4746.md) | UI | Ready for DG Acceptance | [UI] Dataspace Governance Authority onboarding procedure templates summary page |
| [SIMPL-4747](stories/SIMPL-4747.md) | UI | Ready for DG Acceptance | [UI] Dataspace Governance Authority creates an onboarding procedure template for a given partipant type |
| [SIMPL-5114](stories/SIMPL-5114.md) | API | Ready for DG Acceptance | [API] Management API for Onboarding procedure template |
| [SIMPL-5115](stories/SIMPL-5115.md) | API | Ready for DG Acceptance | [API] Management API for mime types |
| [SIMPL-5123](stories/SIMPL-5123.md) | API | Ready for DG Acceptance | [API] Creating an onboarding request |
| [SIMPL-5152](stories/SIMPL-5152.md) | API | Ready for DG Acceptance | [API] Adding a comment to an onboarding request |
| [SIMPL-5190](stories/SIMPL-5190.md) | API | Ready for DG Acceptance | [API] Dataspace Governance Authority requests additional documents for an onboarding request |
| [SIMPL-5193](stories/SIMPL-5193.md) | API | Ready for DG Acceptance | [API] Applicant dataspace participant adds document |
| [SIMPL-5236](stories/SIMPL-5236.md) | API | DevTeam PBI is ready for Implementation check | [API] Management API for Onboarding Request |
| [SIMPL-5504](stories/SIMPL-5504.md) | API | Ready for DG Acceptance | [API] Dataspace Governance Authority approves an onboarding request |
| [SIMPL-5505](stories/SIMPL-5505.md) | API | Ready for DG Acceptance | [API] Dataspace Governance Authority rejects an onboarding request |
| [SIMPL-5691](stories/SIMPL-5691.md) | API | DevTeam PBI is ready for Implementation check | [API] Dataspace Governance Authority sets an expiration timeframe for an Onboarding procedure template |
| [SIMPL-5693](stories/SIMPL-5693.md) | API | DevTeam PBI is ready for Implementation check | [API] Dataspace Governance Authority sets an expiration timeframe for an Onboarding requests |
| [SIMPL-5698](stories/SIMPL-5698.md) | UI | Ready for DG Acceptance | [UI] Applicant dataspace participant creates and submits an onboarding request |
| [SIMPL-6248](stories/SIMPL-6248.md) | API | DevTeam PBI is ready for Implementation check | [API] Automatic rejection of stale onboarding requests |
| [SIMPL-6270](stories/SIMPL-6270.md) | API | Ready for DG Acceptance | [API] Governance Authority requests a revision of the onboarding request to the Applicant |
| [SIMPL-6273](stories/SIMPL-6273.md) | API | Ready for DG Acceptance | [API] Manage the Onboarding Request states as a state machine |
| [SIMPL-6275](stories/SIMPL-6275.md) | API | Ready for DG Acceptance | [API] Applicant submits onboarding request for review |
| [SIMPL-6283](stories/SIMPL-6283.md) | UI | Ready for DG Acceptance | [UI] Governance Authority asks for a revision of the onboarding request to the Applicant |
| [SIMPL-6284](stories/SIMPL-6284.md) | UI | Ready for DG Acceptance | [UI] Applicant submits onboarding request for review |
| [SIMPL-6362](stories/SIMPL-6362.md) | API | Ready for DG Acceptance | [API] Governance Authority executes validation rules manually in case of Error |
| [SIMPL-6364](stories/SIMPL-6364.md) | API | Ready for DG Acceptance | [API] Governance Authority manages content check validation rules on onboarding procedure template |
| [SIMPL-6620](stories/SIMPL-6620.md) | API | Ready for DG Acceptance | [API] Event Log for status changes |
| [SIMPL-7923](stories/SIMPL-7923.md) | UI | Ready for DG Acceptance | [UI] Governance Authority manages content check validation rules on onboarding procedure template |
| [SIMPL-7924](stories/SIMPL-7924.md) | API | Ready for DG Acceptance | [API] Applicant submits onboarding request with validation rules for review |
| [SIMPL-7928](stories/SIMPL-7928.md) | API | Ready for DG Acceptance | [API] Governance Authority selects Security Identity Attributes for an Onboarding Procedure Template |
| [SIMPL-7929](stories/SIMPL-7929.md) | API | Ready for DG Acceptance | [API] Governance Authority selects Security Identity Attributes before the approval of an Onboarding Request |
| [SIMPL-8226](stories/SIMPL-8226.md) | UI | Ready for DG Acceptance | [UI] Governance Authority executes validation rules manually in case of Error |
| [SIMPL-8227](stories/SIMPL-8227.md) | UI | Ready for DG Acceptance | [UI] Governance Authority selects Security Identity Attributes for an Onboarding Procedure Template |
| [SIMPL-8228](stories/SIMPL-8228.md) | UI | Ready for DG Acceptance | [UI] Governance Authority selects Security Identity Attributes before the approval of an Onboarding Request |
| [SIMPL-8410](stories/SIMPL-8410.md) | API | Ready for DG Acceptance | [API] Add the "name" attribute to document templates |
| [SIMPL-8499](stories/SIMPL-8499.md) | API | Ready for DG Acceptance | [API] Governance Authority manages composite validation rules on onboarding procedure template |
| [SIMPL-8500](stories/SIMPL-8500.md) | UI | Ready for DG Acceptance | [UI] Governance Authority manages composite validation rules on onboarding procedure template |
| [SIMPL-8887](stories/SIMPL-8887.md) | UI | Ready for DG Acceptance | [UI] Add the "name" attribute to document templates |
| [SIMPL-9745](stories/SIMPL-9745.md) | API | Ready for DG Acceptance | [API] IMPROVEMENT Governance Authority selects time unit while configuring onboarding procedure expiration timeframe |
| [SIMPL-9746](stories/SIMPL-9746.md) | UI | Ready for DG Acceptance | [UI] IMPROVEMENT Governance Authority selects time unit while configuring onboarding procedure expiration timeframe |
| [SIMPL-10115](stories/SIMPL-10115.md) | API | Ready for DG Acceptance | [API] Background service deleting rejected onboarding requests |
| [SIMPL-10510](stories/SIMPL-10510.md) | API | Ready for DG Acceptance | [API] Governance Authority manages presence check validation rules on onboarding procedure template |
| [SIMPL-10511](stories/SIMPL-10511.md) | UI | Ready for DG Acceptance | [UI] Governance Authority manages presence check validation rules on onboarding procedure template |
| [SIMPL-10611](stories/SIMPL-10611.md) | API | Ready for DG Acceptance | [API] Evaluate rule execution results to determine and update the onboarding request status |
| [SIMPL-10820](stories/SIMPL-10820.md) | API | Ready for DG Acceptance | [API] Applicant re-submits onboarding request with validation rules for review |
| [SIMPL-10821](stories/SIMPL-10821.md) | API | Ready for DG Acceptance | [API] Applicant submits onboarding request without validation rules for review |
| [SIMPL-12206](stories/SIMPL-12206.md) | API | Ready for DG Acceptance | [API] Background service aborting rule evaluation of onboarding request stuck in the EVALUATING state |
| [SIMPL-13256](stories/SIMPL-13256.md) | UI | Ready for DG Acceptance | [UI] [IMPROVEMENT] Ensure notary understands finalization step to request applicant revision of an onboarding request |
| [SIMPL-13257](stories/SIMPL-13257.md) | UI | Ready for DG Acceptance | [UI] [IMPROVEMENT] Ensure applicant understands new documents can be uploaded after notary revision request |
| [SIMPL-15909](stories/SIMPL-15909.md) | UI | DevTeam PBI is ready for Implementation check | [UI][IMPROVEMENT] Applicant dataspace participant user registration field validation refinement |
| [SIMPL-18234](stories/SIMPL-18234.md) | UI | Ready for DG Acceptance | [UI] [IMPROVEMENT] Governance Authority fills application instructions on an onboarding procedure template |
| [SIMPL-18235](stories/SIMPL-18235.md) | API | Ready for DG Acceptance | [API] [IMPROVEMENT] Governance Authority fills application instructions on an onboarding procedure template |
| [SIMPL-18329](stories/SIMPL-18329.md) | UI | Ready for DG Acceptance | [UI] [IMPROVEMENT] Applicant reads application instructions on an onboarding request |
| [SIMPL-18603](stories/SIMPL-18603.md) | UI | DevTeam PBI is ready for Implementation check | [UI][IMPROVEMENT] Applicant dataspace participant user registration flow without greetings page |
| [SIMPL-18671](stories/SIMPL-18671.md) | UI | Ready for DG Acceptance | [UI] [IMPROVEMENT] Participant detail page - Assign attributes |
| [SIMPL-18911](stories/SIMPL-18911.md) | UI | Ready for DG Acceptance | [UI][IMPROVEMENT] Prevent the deletion of a document template linked to an onboarding validation rule |
| [SIMPL-19809](stories/SIMPL-19809.md) | API | Ready for DG Acceptance | [API] [IMPROVEMENT] Applicant reads application instructions on an onboarding request |
| [SIMPL-19832](stories/SIMPL-19832.md) | other | Ready for DG Acceptance | Governance Authority warned when onboarding request status changes |
| [SIMPL-19833](stories/SIMPL-19833.md) | other | Ready for DG Acceptance | Applicant warned when onboarding request status changes |
| [SIMPL-20243](stories/SIMPL-20243.md) | UI | DevTeam PBI is ready for Implementation check | [UI] Applicant uploads and reads eIDAS document on their onboarding procedure |
| [SIMPL-20249](stories/SIMPL-20249.md) | API | Ready for DG Acceptance | [API] Applicant uploads eIDAS document on onboarding procedure template |
| [SIMPL-20250](stories/SIMPL-20250.md) | UI | Ready for DG Acceptance | [UI] Governance Authority creates and updates eIDAS rules on onboarding procedure templates |
| [SIMPL-20251](stories/SIMPL-20251.md) | API | Ready for DG Acceptance | [API] Governance Authority manages eIDAS rules on onboarding procedure templates |
| [SIMPL-20516](stories/SIMPL-20516.md) | UI | Ready for DG Acceptance | [UI] Governance Authority Manages eIDAS document on onboarding procedure templates |
| [SIMPL-20517](stories/SIMPL-20517.md) | UI | Ready for DG Acceptance | [UI][IMPROVEMENT] Governance Authority Manages document template types on onboarding procedure templates |
| [SIMPL-20519](stories/SIMPL-20519.md) | API | Ready for DG Acceptance | [API] Governance Authority Manages eIDAS document on onboarding procedure templates |
| [SIMPL-20532](stories/SIMPL-20532.md) | API | Ready for DG Acceptance | [API][IMPROVEMENT] Governance Authority Manages different document template types on onboarding procedure templates |
| [SIMPL-20596](stories/SIMPL-20596.md) | API | Ready for DG Acceptance | [API] Governance Authority Users reads eIDAS attributes from the uploaded eIDAS document |
| [SIMPL-20623](stories/SIMPL-20623.md) | API | DevTeam PBI is ready for Implementation check | [API] Background service evaluates eIDAS rules |
| [SIMPL-20636](stories/SIMPL-20636.md) | API | Ready for DG Acceptance | [API] Applicant logged in with eIDAS retrieves application info to prefill onboarding creation form |
| [SIMPL-20637](stories/SIMPL-20637.md) | API | Ready for DG Acceptance | [API] Governance Authority retrieves the list of eIDAS attributes |
| [SIMPL-21599](stories/SIMPL-21599.md) | UI | Ready for DG Acceptance | [UI] Governance Authority views eIDAS attributes from the uploaded eIDAS document |
| [SIMPL-21602](stories/SIMPL-21602.md) | API | DevTeam PBI is ready for Implementation check | [API] Applicant authenticated with eIDAS creates onboarding request |
| [SIMPL-21608](stories/SIMPL-21608.md) | UI | Ready for DG Acceptance | [UI] Applicant creates or resumes onboarding process after eIDAS login |
| [SIMPL-22405](stories/SIMPL-22405.md) | API | DevTeam PBI is ready for Implementation check | [API][IMPROVEMENT] Dataspace Governance Authority updates onboarding expirationTimeframe and credentialId |
| [SIMPL-22676](stories/SIMPL-22676.md) | UI | DevTeam PBI is ready for Implementation check | [UI][IMPROVEMENT] Applicant to manage multiple onboarding requests |
| [SIMPL-22677](stories/SIMPL-22677.md) | API | Ready for DG Acceptance | [API][IMPROVEMENT] Applicant to manage multiple onboarding requests |
| [SIMPL-22684](stories/SIMPL-22684.md) | UI | Ready for DG Acceptance | [UI] Applicant creates or resume onboarding process after Keycloak registration |
| [SIMPL-22686](stories/SIMPL-22686.md) | API | Ready for DG Acceptance | [API] Applicant registered with Keycloak creates an onboarding request |
| [SIMPL-22924](stories/SIMPL-22924.md) | API | Ready for DG Acceptance | [API][IMPROVEMENT] Applicant authenticated with eIDAS creates onboarding request without prefill checks |
| [SIMPL-23296](stories/SIMPL-23296.md) | API | Ready for DG Acceptance | [API] Authenticated applicant user retrieves their basic user information |
| [SIMPL-23302](stories/SIMPL-23302.md) | UI | Ready for DG Acceptance | [UI] Remove applicant user information input fields in the onboarding creation form |
| [SIMPL-23304](stories/SIMPL-23304.md) | UI | DevTeam PBI is ready for Implementation check | [UI] Deprecate the legacy onboarding request creation page |
| [SIMPL-23307](stories/SIMPL-23307.md) | API | DevTeam PBI is ready for Implementation check | [API][IMPROVEMENT] Create onboarding request by referencing the onboarding template |
| [SIMPL-24176](stories/SIMPL-24176.md) | API | Ready for DG Acceptance | [API][IMPROVEMENT] Prevent the deletion of a document template linked to an onboarding validation rule |
| [SIMPL-24262](stories/SIMPL-24262.md) | UI | Ready for DG Acceptance | [UI][IMPROVEMENT] Allow the deletion of a validation rule even if used in an existing onboarding request |
| [SIMPL-24263](stories/SIMPL-24263.md) | API | Ready for DG Acceptance | [API][IMPROVEMENT] Allow the deletion of a validation rule even if used in an existing onboarding request |
| [SIMPL-24267](stories/SIMPL-24267.md) | API | DevTeam PBI is ready for Implementation check | [API] [IMPROVEMENT] Enable the search by organisation name in the list of onboarding requests |
| [SIMPL-24268](stories/SIMPL-24268.md) | UI | DevTeam PBI is ready for Implementation check | [UI][IMPROVEMENT] Notary sees the organisation name in the onboarding request list and details page |
| [SIMPL-24269](stories/SIMPL-24269.md) | other | Ready for DG Acceptance | [IMPROVEMENT] Delete Applicant account only after final request rejection |
| [SIMPL-24271](stories/SIMPL-24271.md) | UI | Ready for DG Acceptance | [UI][IMPROVEMENT] Avoid to prefill organisation name on onboarding creation page |
| [SIMPL-24286](stories/SIMPL-24286.md) | UI | DevTeam PBI is ready for Implementation check | [UI][IMPROVEMENT] Create onboarding request by referencing the onboarding template id |
| [SIMPL-24290](stories/SIMPL-24290.md) | API | Ready for DG Acceptance | [API][IMPROVEMENT] Applicant fetches the list of onboarding procedure templates |
| [SIMPL-31016](stories/SIMPL-31016.md) | UI | DevTeam PBI is ready for Implementation check | [UI][IMPROVEMENT] Governance authority views contact email address of an onboarding request |
| [SIMPL-31018](stories/SIMPL-31018.md) | UI | DevTeam PBI is ready for Implementation check | [UI] Applicant deletes an onboarding request |
| [SIMPL-31019](stories/SIMPL-31019.md) | UI | DevTeam PBI is ready for Implementation check | [UI] Governance authority deletes an onboarding request |
| [SIMPL-31308](stories/SIMPL-31308.md) | UI | DevTeam PBI is ready for Implementation check | [UI][IMPROVEMENT] Applicant provides contact email address during onboarding |
| [SIMPL-31459](stories/SIMPL-31459.md) | API | DevTeam PBI is ready for Implementation check | [API][IMPROVEMENT] Applicant provides organization contact email |
| [SIMPL-31472](stories/SIMPL-31472.md) | API | DevTeam PBI is ready for Implementation check | [API][IMPROVEMENT] Governance authority returns contact email address in onboarding request details |
| [SIMPL-31473](stories/SIMPL-31473.md) | API | DevTeam PBI is ready for Implementation check | [API][IMPROVEMENT] Governance authority returns contact email address in onboarding request list |
| [SIMPL-31476](stories/SIMPL-31476.md) | UI | DevTeam PBI is ready for Implementation check | [UI] Applicant views contact email address of an onboarding request |
| [SIMPL-31514](stories/SIMPL-31514.md) | API | DevTeam PBI is ready for Implementation check | [API] Governance authority deletes an onboarding request |
| [SIMPL-31515](stories/SIMPL-31515.md) | API | DevTeam PBI is ready for Implementation check | [API] Applicant deletes an onboarding request |
| [SIMPL-31516](stories/SIMPL-31516.md) | other | DevTeam PBI is ready for Implementation check | Governance Authority tracks business actions on onboarding data deletions |
| [SIMPL-32181](stories/SIMPL-32181.md) | other | DevTeam PBI is ready for Implementation check | [IMPROVEMENT] Governance Authority tracks onboarding requests status changes via business logs |

## Additions for run 4 (9 December 2026)

| Folder | Content | Source |
|---|---|---|
| `stories/` | +9 stories (now 141): SIMPL-268, 4636, 5488, 5594, 15726, 17750, 17944, 17945, 22408, the credential feature upstream builds in the Onboarding UI (journal O47). Comparison with the upstream UI: `stories-added-run4/CHECK.md`; decision D78 | Jira, collected 9 Dec 2026 with `collect_stories.py`, local model, 9 of 9 word match 1.000 |
| `api/CORRECTIONS.md` | The contract of run 4: the published OpenAPI plus the story-backed corrections (D65 as settled, O44). The decided copy of runs 2 and 3 is retired to `../superseded/decided-api-run3/` | decisions |
| `consumed-api/identityprovider/` | `identityprovider-tier1-v2.yaml`: participant creation on approval, CSR upload and credentials (D78) | code.europa.eu `.../identity-provider-federation/identity-provider/identity-provider-be`, commit `6b1a2366` |
| `environment/iaa-slice/` | Keycloak with the two upstream realms and the real Tier 1 gateway 3.0.5, for the test environment (E1, E2); tested 9 Dec 2026 | simpl-demo/real-stack/iaa (R4.1) |
| `security/THREAT-MODEL-DRAFT.md` | Threat model draft (journal O48) for the design step to take over | written 9 Dec 2026 |
