# Inventory review: onboarding (step 12b)

Review of `inventory.json` and `inventory.md` (engine cab0c12) against the frozen input set in `../specs/`. This step extracts and links. It does not judge the specs.

Choices made where the brief left room:

- Only `inventory.json`, `inventory.md` and `../specs/` were read. The `attempt1/` and `attempt2/` folders next to the inventory were left unread, so this review is independent of them.
- Extraction issues are grouped by pattern. Every issue in `inventory.json` falls in exactly one row, and each row lists its ids.
- The spot check uses `random.seed(20261202)` over the 131 stories that have criteria.
- Links run from a criterion to an operation or a requirement. The reverse view ("which criteria cover this operation") is the same set of links read the other way; the counts are under Coverage.
- A link is `named` only when the criterion text names the path as the OpenAPI has it (a version prefix such as `v1/`, `v2/` or `tier1/v2/` and a different parameter name are accepted). A legacy path such as `/onboarding-request/{id}/approve` that means the same action is `inferred`, with the old path quoted in the reason.
- Background jobs, Keycloak login screens and pure UI layout criteria get no operation link when the text gives no API action.

## Extraction issues

307 issues in `inventory.json`. **3 are parser errors, 304 are real properties of the spec.**

| Issue | Ids | Parser error or real | What to change |
|---|---|---|---|
| no Then clause (source has `then:` followed by four `##` sub-items) | SIMPL-5152/AC6 | **Parser error** | The four sub-items (timestamp, author, content, order) are dropped, so the Then is empty. Keep nested list items (`##`, `###`, `-`) as part of the parent clause. |
| names `/onboardingProcedureTemplates/{onboardingProcedureTemplateID}_` without a method | SIMPL-20519 | **Parser error** | Source is `PUT _/onboardingProcedureTemplates/\{onboardingProcedureTemplateID}_`. Strip markdown emphasis (`_`, `*`, `\`) before matching. The method PUT is then found and one operation is linked instead of three. |
| names `/onboardingProcedureTemplates_` without a method | SIMPL-20519 | **Parser error** | Source is `_POST /onboardingProcedureTemplates_`. Same fix; links POST only, not GET and POST. |
| heading without Given/When/Then clauses (31) | SIMPL-246/AC1-3, SIMPL-255/AC1-3, SIMPL-256/AC1-2, SIMPL-2815/AC1-5, SIMPL-3910/AC1-6, SIMPL-6248/AC1-5, SIMPL-6273/AC1-2, SIMPL-6620/AC1, SIMPL-10115/AC1-4 | Real | These are plain list items in the source. Optional: word the issue "list item without Given/When/Then"; they are not headings. |
| no Then clause, outcome written inside the When or Given clause (147) | SIMPL-259/AC1-2, 260/AC1-3, 261/AC1-4, 263/AC1-3, 264/AC1-3, 266/AC1-3, 271/AC1-3, 272/AC1-3, 273/AC1-2, 274/AC1-3, 275/AC1-4, 276/AC1-4, 277/AC1-3, 278/AC1-4, 4637/AC1-5, 4649/AC1-2, 4649/AC4, 4650/AC1-6, 4652/AC1-4, 4653/AC1-3, 4655/AC1-5, 4690/AC1-5, 4697/AC1-5, 4699/AC1-3, 4746/AC1-5, 4747/AC1-7, 5190/AC1-9, 5193/AC1-10, 5504/AC1-5, 5505/AC1-6, 6270/AC1-5, 6275/AC1-7, 6283/AC1-5, 6284/AC1-2, 6364/AC6, 8887/AC3, 10510/AC6 (all SIMPL-) | Real | The source has no Then keyword; the outcome follows ", I should", ", the system should" or ", the response status code is". Optional: record that text as an implied outcome. |
| no Then clause, outcome without any keyword (8) | SIMPL-4649/AC3, 6283/AC6, 8410/AC1-3, 8887/AC1-2, 20623/AC5 | Real | 8410 and 8887 use "I want to ... and"; 20623/AC5 uses And where Then is expected. No change. |
| no When clause (67) | SIMPL-261/AC4, 263/AC2, 277/AC2-3, 278/AC4, 1148/AC1, 1148/AC3, 1152/AC2-3, 4637/AC2-4, 4649/AC2, 4650/AC1-6, 4652/AC1-4, 4653/AC1-3, 4655/AC1-5, 4690/AC2-5, 4697/AC1-5, 4699/AC1-3, 4746/AC5, 5193/AC1-7, 5193/AC9-10, 5504/AC5, 5505/AC2, 5505/AC6, 6275/AC1, 6275/AC4, 6283/AC3-6, 6284/AC2, 8410/AC1-3, 20516/AC2 (all SIMPL-) | Real | The source goes from Given straight to the outcome. No change. |
| struck through in Jira, left out of the live count | SIMPL-5123/AC2 | Real | The source wraps the item in `-...-`. Handled correctly. |
| no acceptance criteria found | SIMPL-257 | Real | The story holds one line of description only. |
| no detailed requirements found (2) | 3A.5 file, 3A.6 file | Real | Both say "None published at the time of capture". |
| names `/onboarding-request...` paths, in no API entry file (15) | SIMPL-5123, 5152, 5190, 5193, 5236 (5), 5504, 5505, 5693 (2), 6270, 6275 | Real | Older path names; the API uses `/onboardingRequests`. Links in `links.json` map them by meaning. |
| names `/mime-type` paths, in no API entry file (5) | SIMPL-5115 | Real | The API uses `/mimeTypes`. |
| names `/onboarding-template/{participantType}` (2) | SIMPL-8410 | Real | Older path. |
| names `/onboardingTemplates...` (4) | SIMPL-9745 (3), SIMPL-24286 | Real | Older path; SIMPL-9745 footnotes give the new paths. |
| names POST `/onboardingProcedureTemplates/{id}`, OpenAPI has another method | SIMPL-9745 | Real | Footnote (2) says POST; the OpenAPI has PUT. |
| names PATCH `/onboardingRequests/{onboardingRequestId}/expirationTimeframe` | SIMPL-22405 | Real | The description names the path that the story replaces. |
| names GET `/onboardingRequest/{onboardingRequestsId}` | SIMPL-22686 | Real | Singular form in a tester note. |
| names GET `/tier1/onboardingRequests/{onboardingRequestId}` | SIMPL-31472 | Real | No API file has this path under `/tier1`. |
| names a path that matches after removing a server base path (17) | SIMPL-20636, 21602, 21608 (2), 22677, 22684, 22686, 22924, 23307, 24271, 24286, 24290, 31018, 31459, 31473, 31514, 31515 | Real | Information only; the match is correct in every case checked. |

### Parser findings that are not in the issue list

These change what later steps read, so they are listed here too.

| Finding | Ids | What to change |
|---|---|---|
| Separate scenarios merged into one AC | SIMPL-278 (6 Given paragraphs become 4 ACs: AC3 holds scenarios 3 and 4, AC4 holds 5 and 6); SIMPL-6284 (8 become 2: AC1 holds 1 and 2, AC2 holds 3 to 8) | Start a new AC at every line that opens with Given or `**Given**`. |
| A numbered item without Given is appended to the previous AC, with a literal `#` left in the text | SIMPL-259 (item 3 "An applicant dataspace participant user login is rejected." sits inside AC2); SIMPL-5193 (items 1 and 2 merged into AC1, so the label "AC2 (numbered item 2)" is source item 3, and so on to AC10) | Keep the source numbering. If items are merged, say so in the AC and drop the `#`. |
| Nested list items dropped | SIMPL-4637/AC1 (six `##` items), SIMPL-5152/AC6 (four), SIMPL-15909/AC1-2 (`-` items), SIMPL-18603/AC1-2 (`##` to `####` items) | Keep them, as the parser already does for SIMPL-2815/AC2 and SIMPL-3910/AC2. |
| `# [DEPRECATES ...]` notes attached to the wrong AC, or labels shifted | SIMPL-22924 (AC1 carries the note of AC2, AC2 the note of AC3; the note of AC1 is lost); SIMPL-24263 (same, and the `[DOCUMENTATION]` item is appended to AC2); SIMPL-22677 (first scenario labelled AC2, second AC1); SIMPL-22684 (first scenario labelled AC9, the rest AC1 to AC8); SIMPL-24269 (AC2 listed before AC1) | Treat a `# [DEPRECATES ...]` line and the Given block under it as one numbered item. Store the note as a field of that AC. |
| Footnotes and notes after the last AC appended to it | e.g. SIMPL-7928/AC5, 7929/AC6, 8499/AC7, 9745/AC3, 19832/AC2 (both e-mail templates), 19833/AC6, 20250/AC9, 20251/AC7, 20516/AC5, 20517/AC1, 20519/AC6, 20532/AC7, 20637/AC5, 21608/AC7, 22684/AC8, 22686/AC6, 22924/AC3, 24176/AC1, 24269/AC1, 31516/AC4 | End the last AC at a blank line before a footnote marker or note. Keep notes in their own field. |
| Requirement text capped at 600 characters | BP03A.02, BP03A.03 (cut at "the _App"; the "deficiencies" outcome of the review step is lost) | Do not cap the text. |
| "As a" taken from prose | SIMPL-22924 (`user_story.as a` is "result, a user will only have to input ...", from "**As a** result") | Match the bold `**As A**` heading line, not the phrase in prose. |

Note: the inventory uses ids such as `BP3A.1.1`; the source writes `3A.1.1`. The links use the inventory ids.

## Spot check

Ten stories, picked with `random.seed(20261202)`. Each criterion was compared clause by clause with the source.

| Story | Result |
|---|---|
| SIMPL-256 | OK (2 list items) |
| SIMPL-271 | OK (3 criteria; outcome inside When, as in the source) |
| SIMPL-5115 | OK (6 criteria; lower-case "then" split correctly) |
| SIMPL-5693 | OK (5 criteria) |
| SIMPL-8410 | OK (3 criteria, kept whole as one Given each, as in the source) |
| SIMPL-18235 | OK (5 criteria) |
| SIMPL-18603 | **Missing words.** AC1 ends at "I should see input fields for:"; the eight field names are dropped. AC2 ends at "must satisfy these constraints:"; the field constraints and password rules are dropped. AC3 to AC5 OK. |
| SIMPL-20243 | OK (7 criteria) |
| SIMPL-31019 | OK (6 criteria) |
| SIMPL-31516 | **Changed words.** AC1 to AC3 OK. AC4 has the footnote "(1) Note: after the upgrade of the new logging library in SIMPL-33480, all business operations are in lower case format." appended to its last And clause. |

Result: 8 of 10 stories match. No criterion was split wrongly or merged in the sample; the two differences are dropped nested items and an appended footnote.

## Coverage from the links

Totals: 567 live criteria, 46 operations, 28 requirements, 747 links.

### Criteria with no operation and no requirement (111)

SIMPL-246 AC1, AC2, AC3; SIMPL-255 AC1, AC2, AC3; SIMPL-259 AC1, AC2; SIMPL-260 AC1, AC2; SIMPL-261 AC1, AC3; SIMPL-271 AC1, AC2, AC3; SIMPL-272 AC1, AC2, AC3; SIMPL-277 AC1; SIMPL-278 AC1, AC2; SIMPL-2815 AC1, AC2, AC4; SIMPL-3910 AC1, AC2, AC4, AC6; SIMPL-4650 AC3; SIMPL-4655 AC1, AC2; SIMPL-4690 AC1, AC2; SIMPL-4697 AC1, AC2, AC3; SIMPL-5698 AC3; SIMPL-6248 AC1, AC4, AC5; SIMPL-6273 AC2; SIMPL-6283 AC1, AC2, AC5; SIMPL-6284 AC1; SIMPL-6620 AC1; SIMPL-8226 AC2, AC3; SIMPL-9746 AC1; SIMPL-10115 AC1, AC2, AC3, AC4; SIMPL-12206 AC1, AC3; SIMPL-13257 AC1; SIMPL-15909 AC1, AC2; SIMPL-18234 AC1, AC3, AC5; SIMPL-18603 AC1, AC2, AC4, AC5; SIMPL-18671 AC1, AC2, AC3, AC4; SIMPL-20250 AC9; SIMPL-20251 AC7; SIMPL-20516 AC1, AC2, AC3, AC4, AC5; SIMPL-20517 AC1; SIMPL-20519 AC6; SIMPL-20637 AC5; SIMPL-21608 AC2, AC3, AC4, AC5; SIMPL-22676 AC3, AC4; SIMPL-22684 AC1, AC2, AC3, AC4, AC5, AC6, AC8; SIMPL-23302 AC1; SIMPL-23304 AC2, AC3, AC4; SIMPL-24269 AC1, AC2; SIMPL-31018 AC1, AC2, AC3, AC5; SIMPL-31019 AC1, AC2, AC3, AC4, AC6; SIMPL-31308 AC1, AC2; SIMPL-32181 AC2, AC3.

Also: 162 criteria have no operation, and 342 have no requirement.

### Operations with no criterion (6)

- `onboarding-be:GET /info/version`
- `onboarding-be:GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}`
- `onboarding-be:PATCH /onboardingStatus/{onboardingStatusId}`
- `onboarding-be:GET /onboardingStatus`
- `onboarding-be:DELETE /onboardingRequests/{onboardingRequestId}/documents/{documentId}`
- `onboarding-be:GET /mimeTypes/supported`

### Requirements with no criterion (14)

BP03A.02, BP03A.04, BP03A.06, BP03A.07, BP03A.08, BP03A.10, BP03A.11, BP3A.4.1, BP3A.4.2, BP3A.4.3, BP3A.4.4, BP3A.4.5, BP3A.4.6, BP3A.4.7.

### Criteria per operation and requirement

| Target | Criteria | Target | Criteria |
|---|---|---|---|
| GET /onboardingRequests/{onboardingRequestId} | 45 | GET /onboardingProcedureTemplates/{id}/validationRules | 13 |
| POST /onboardingRequests | 39 | PUT .../validationRules/{validationRuleId} | 12 |
| GET /onboardingRequests | 26 | GET /onboardingProcedureTemplates | 12 |
| POST .../submit | 24 | POST .../validationRules | 11 |
| DELETE /onboardingRequests/{onboardingRequestId} | 22 | POST .../requestRevision | 11 |
| PUT /onboardingProcedureTemplates/{id} | 22 | POST .../approve | 11 |
| POST /onboardingProcedureTemplates | 21 | GET .../documents/{documentId}/eidasAttributes | 11 |
| PATCH /onboardingRequests/{onboardingRequestId} | 20 | GET /onboardingProcedureTemplates/{id} | 11 |
| POST .../documents | 17 | PUT .../validationRules | 10 |
| POST .../comments | 16 | POST .../reject | 10 |
| PATCH .../documents | 14 | PUT /onboardingRequests/{id}/identityAttributes | 9 |
| GET /user/onboardingData | 8 | POST .../documents/{documentId}/eidasAttributes | 7 |
| PUT /onboardingProcedureTemplates/{id}/identityAttributes | 6 | GET /onboardingRequests/{id}/identityAttributes | 6 |
| DELETE /onboardingProcedureTemplates/{id} | 5 | GET /eidasAttributes | 5 |
| GET /user | 4 | GET .../documents/{documentId} | 4 |
| POST .../evaluateFaultRules | 3 | GET /mimeTypes | 3 |
| DELETE .../validationRules/{validationRuleId} | 2 | GET, PUT, DELETE /mimeTypes/{mimeTypeId} | 2 each |
| GET /onboardingProcedureTemplates/{id}/identityAttributes | 2 | POST /mimeTypes | 2 |
| DELETE /user | 2 | GET /participantTypes | 1 |
| BP3A.2.4 | 78 | BP03A.01 | 50 |
| BP3A.3.1 | 29 | BP03A.05 | 29 |
| BP3A.2.2 | 23 | BP3A.1.1 | 19 |
| BP03A.03 | 16 | BP3A.1.2 | 15 |
| BP3A.2.1 | 13 | BP3A.2.6 | 8 |
| BP3A.2.5 | 7 | BP3A.2.3 | 5 |
| BP03A.09 | 1 | BP03A.12 | 1 |

## Vocabulary

Ids are story numbers without the `SIMPL-` prefix, or requirement ids. Listed as found; no choice is made between words.

### Actors and roles

| Term | Where |
|---|---|
| Dataspace Governance Authority, Governance Authority (actor) | most stories; BP03A.01, .02, .03, .05, .07, .08, .09. As the "I" of background stories: 6248, 6273, 6620, 10115, 12206, 20623, 24269, 31516, 32181 |
| DS Governance Authority, Dataspace Authority user | 261, 278, 6283; 4637 (source sub-items) |
| NOTARY | 264, 266, 271, 272, 273, 274, 275, 276, 277, 278, 1148, 1152, 4649, 4652, 4655, 4690, 4697, 5152, 5190, 5236, 5504, 5505, 5693, 6248, 6270, 6273, 6275, 6283, 6284, 6362, 6364, 6620, 7928, 7929, 8226, 8227, 8228, 8499, 8500, 10510, 10511, 10611, 10820, 10821, 13256, 19832, 19833, 20251, 20596, 21599, 22405, 24267, 24268, 31016, 31019, 31472, 31473, 31514, 31516 |
| Tier2 / Tier 2 authorization (authorisation) operator | 1148, 1152, 4649, 4650, 4652, 4655, 4697, 5152, 5190, 5236, 5504, 5505, 5693, 6270, 6283, 6362, 7929, 8226, 8228, 10611, 13256, 19832, 21599, 22405, 31016, 31019, 31472, 31473, 31514 |
| T2IAA_M | 246, 255, 4746, 4747, 5114, 5115, 5691, 6364, 7923, 7928, 8227, 8410, 8499, 8500, 8887, 9745, 9746, 10510, 10511, 18234, 18235, 18911, 20250, 20251, 20516, 20517, 20519, 20532, 20637, 24176, 24262, 24263 |
| Tier 2 authorization manager | same stories as T2IAA_M except 246 and 255 |
| IATTR_M, Tier 2 identity attributes manager | 18671 |
| APPLICANT (role) | 4637, 4650, 4653, 4690, 4699, 5698, 6270, 6273, 6275, 6284, 6620, 7924, 10820, 10821, 13256, 18329, 19809, 19833, 20243, 20249, 20596, 20623, 20636, 21602, 21608, 22405, 22676, 22677, 22684, 22686, 22924, 23302, 23304, 23307, 24267, 24286, 24290, 31018, 31308, 31459, 31472, 31473, 31476, 31515, 31516, 32181 |
| user responsible for onboarding (an applicant dataspace participant) | 261, 263, 264, 266, 3910, 4637, 4650, 4653, 4690, 4699, 5123, 5152, 5193, 5236, 5693, 5698, 6275, 6284, 7924, 10820, 10821, 13257, 15909, 18329, 18603, 19809, 19833, 20243, 20249, 20596, 20636, 21602, 21608, 22405, 22676, 22677, 22684, 22686, 23302, 23304, 23307, 24267, 24286, 24290 |
| applicant dataspace participant user | 256, 257, 259, 260, 263, 264, 266, 2815, 3910, 15909, 18603 |
| applicant user | 20636, 21608, 23296, 23302, 23304 |
| user of Dataspace Governance Authority with the Applicant role | 31018, 31308, 31472, 31476, 31515; "Governance Authority user responsible for onboarding ... (APPLICANT)" 20596 |
| dataspace participant user | 256 |
| Applicant, Participant (BP actors) | Applicant: BP03A.01 to .03, .05 to .12; Participant: BP03A.02, BP03A.11 |
| notary (lower case) | 13256, 13257 |
| IT system administrator, IT Administrators | 20250, 20251, 20516, 20519, 20637, 21608 |
| background service, background job | 6248, 10115, 10611, 12206, 20623, 24269 |
| onboarding request evaluation engine, rule evaluator | 32181, 10820 |
| external validation service | 7923 |
| Keycloak | 246, 255, 259, 260, 271, 272, 22677, 22684, 22686, 22924, 23302, 23304 |
| eIDAS (login, identity provider) | 20243, 20249, 20250, 20251, 20516, 20519, 20636, 20637, 21599, 21602, 21608, 22686, 22924 |
| Tier1 authentication provider, authentication provider (EIDAS, SIMPL_AUTH) | 20249, 23296 |

### Statuses

| Of | Term | Where |
|---|---|---|
| onboarding request | "in progress" / IN PROGRESS | 263, 274, 276; 6248, 6270, 6275, 6283, 6284, 7924, 10611, 10820, 10821, 13257, 19833, 20243, 31018, 31019, 31515 |
| onboarding request | IN REVIEW | 6270, 6275, 6283, 6284, 6362, 8226, 8228, 10611, 10820, 10821, 12206, 13256, 13257, 19832, 31018, 31019, 31515 |
| onboarding request | EVALUATING | 6362, 7924, 8226, 10820, 12206, 31018, 31019, 31515 |
| onboarding request | approved / APPROVED | 264, 278, 4637, 5504, 10611, 19832, 19833, 31018, 31019, 31514, 31515, 31516; BP03A.06 |
| onboarding request | accepted | 274, 276 |
| onboarding request | rejected / REJECTED | 266, 274, 276, 278, 4637, 4697, 4699, 5505, 6248, 10115, 19833, 24269, 31018, 31019, 31514, 31515; BP03A.12 |
| onboarding request | new | 5504, 5505 |
| onboarding request | pending | 4637 (source sub-items), 24269 |
| onboarding request | "additional documents are requested" | 4649 |
| onboarding request | expires, "closed due to inactivity", deleted | 19833, 6248 |
| state machine events | Evaluation Success, Automatic Approval, Evaluation Error, Temporarily Reject | 10611 |
| rule execution | SUCCESS | 8226, 10820, 20251, 20623 |
| rule execution | ERROR | 6362, 8226, 10611, 10820, 12206, 20623 |
| rule execution | FAULT; "ERROR (FAULT)" | 6362, 8226, 10820 |
| rule execution | REJECTED, REJECTION | 20623, 10611 |
| rule execution | "IN PROGRESS" (failed rules after retry) | 8226 |
| validation rule | enabled / active, required, autoapprove / auto approval / forApproval, disabled | 7923, 8500, 10511, 20250, 20251, 10611; disabled rule 7924 |
| identity attribute | selected / "not selected"; enabled; disabled from the data space | 1152; 1148; 8228 |
| eIDAS login feature | enabled / disabled (deployment) | 20250, 20251, 20516, 20517, 20519, 20532, 20637, 21608 |
| onboarding procedure template | active | 24286 |

### Data objects

| Term | Where |
|---|---|
| onboarding request | 109 stories; BP03A.01, .03, .04, .12, BP3A.2.1 to BP3A.2.6 |
| onboarding procedure template | 4746, 4747, 5114, 5115, 5123, 5691, 5698, 6364, 7923, 7928, 7929, 8227, 8228, 8410, 8499, 8500, 8887, 9745, 9746, 10510, 10511, 18234, 18235, 18329, 18911, 19809, 20243, 20249, 20250, 20251, 20516, 20517, 20519, 20532, 23307, 24176, 24262, 24263, 24286, 24290 |
| onboarding template | 7923, 7924, 7929, 8227, 8228, 8410, 8500, 8887, 10511, 18234, 20249, 20516, 20519, 20532, 23307, 24176, 24286 |
| onboarding procedure | 256, 260, 4649, 4746, 4747, 5123, 5698, 9745, 9746, 18911, 20243, 21599 |
| participant type (participantType, participantTypeId) | 35 stories, e.g. 273, 274, 2815, 3910, 4746, 4747, 5698, 9745, 21602, 22686, 23307, 24286 |
| document template (with name, description, type) | 5190, 5691, 7923, 8410, 8500, 8887, 10511, 18911, 20243, 20249, 20250, 20251, 20516, 20517, 20519, 20532, 20623, 24176 |
| document, additional document, mandatory / required document | 4637, 4649, 4650, 4652, 4653, 4747, 5190, 5193, 5698, 6275, 6284, 13256, 13257 |
| eIDAS document, eID identity document | 20243, 20249, 20250, 20251, 20516, 20519, 20596, 20623, 21599 |
| document template type (UPLOAD, User Upload, EIDAS, EIDAS_REMOTE_FETCH) | 20517, 20532, 20519 |
| mime type (mimeType) | 4649, 4650, 4747, 5115, 5190, 5193 |
| comment | 4637, 4650, 4652, 4655, 4690, 5152, 6275, 6283, 6284, 10115, 31514, 31515 |
| rejection cause | 4697, 4699, 5505, 6248 |
| rejection reason | 266, 4637 |
| validation rule (CONTENT CHECK, PRESENCE CHECK, COMPOSITE, eIDAS rule; child rule) | 5691, 6362, 6364, 7923, 7924, 8226, 8499, 8500, 10510, 10511, 10820, 10821, 18911, 20250, 20251, 20623, 24176, 24262, 24263 |
| rule execution, rule execution results | 6362, 8226, 10611, 31514, 31515 |
| identity attribute, Security Identity Attributes | 1148, 1152, 7928, 7929, 8227, 8228, 18671; BP03A.05, BP3A.3.1, BP3A.4.7 |
| eIDAS attribute (eIDASAttribute), eIDAS identity attributes | 20243, 20249, 20250, 20251, 20596, 20623, 20636, 20637, 21599, 21608, 22924 |
| expiration timeframe (expirationTimeFrame, expiration_timeframe, expirationTimeframe) | 5691, 5693, 6248, 6270, 9745, 9746, 22405 |
| time unit (timeUnit, expirationTimeframeTimeUnit) | 9745, 9746, 22405 |
| application instructions (applicationInstructions), onboarding instructions | 18234, 18235, 18329, 19809 |
| contact email (contactEmail) | 31016, 31308, 31459, 31472, 31473, 31476 |
| organisation name, organization name, company name | 2815, 3910, 19832, 19833, 20636, 21602, 21608, 22676, 22677, 22684, 22686, 22924, 23302, 24267, 24268, 24271, 31516, 32181 |
| requester email | 273, 274, 276, 277 |
| credentials, CSR, credentialId | 4637, 22405; BP03A.07 to BP03A.10, BP3A.4.1, BP3A.4.2, BP3A.4.4, BP3A.4.6 |
| temporary credentials, login credentials, applicant account | 5123, 10115; 259, 260, 271, 272, 2815, 3910, 18603; 22676, 22684, 24269, 31516, 32181 |
| event log (event of type STATUS CHANGED) | 6620 |
| business log (ONBOARDING_REQUEST_CREATED, _STATUS_CHANGE, _DELETED, APPLICANT_ACCOUNT_DELETED; actor USER, SYSTEM) | 31516, 32181 |
| participant (onboarded, linked to the request) | 31019, 31514, 31516 |
| user onboarding data | 20636, 21608, 24271 |
| monetisation model, Dunning policy | BP03A.02 |

### Word pairs that may mean the same

| Words | Where |
|---|---|
| onboarding procedure template / onboarding template / onboarding procedure | see Data objects; all three in 4746, 4747, 8410, 9745, 9746 |
| onboarding request / application / participation request | stories; BP03A.06 ("If the application is approved"); BP3A.1.1 |
| NOTARY / Tier2 (Tier 2) authorization operator | 1148, 4649, 4697, 5504 and others (both in one story) |
| T2IAA_M / Tier 2 authorization manager | 4746, 5114, 7928 and others |
| APPLICANT / user responsible for onboarding / applicant dataspace participant user / applicant user / Applicant | see Actors |
| Applicant / user of Dataspace Governance Authority with the Applicant role | 31018, 31308, 31472, 31476, 31515, 20596 |
| Dataspace Governance Authority / Governance Authority / DS Governance Authority / Dataspace Authority | 261, 278, 6283, 31516, 32181 and others |
| approved / accepted | 264, 278 / 274, 276 |
| in progress / new / pending | 263, 274 / 5504, 5505 / 4637, 24269 |
| ERROR / FAULT (rule execution) | 6362 ("ERROR (FAULT)"), 8226, 10820 |
| REJECTED / REJECTION (rule outcome) | 20623 / 10611 |
| rejection cause / rejection reason | 4697, 5505 / 266, 4637 |
| application instructions / onboarding instructions | 18234, 18235 / 18329, 19809 |
| contact email / Organization contact email / Organisation contact email | 31308, 31459 / 31308 / 31476 |
| organisation name / organization name / company name | 22677 / 2815, 3910, 23302 / 24267 |
| CONTENT CHECK / DOCUMENT_CONTENT_CHECK / CONTENT | 7923 / 6364 / 8500 |
| PRESENCE CHECK / DOCUMENT_PRESENCE_CHECK / PRESENCE | 10511 / 10510 / 8500 |
| eIDAS rule / ruleType EIDAS | 20250 / 20251 |
| document type UPLOAD / User Upload | 20532 / 20517 |
| document type EIDAS / EIDAS_REMOTE_FETCH / eIDAS | 20519, 20532 / 20517 / 20516 |
| HOURS, DAYS, YEARS / HOUR, DAY, YEAR | 9745, 9746 / 22405 |
| expirationTimeFrame / expiration_timeframe / expirationTimeframe | 9745 / 6248 / 22405 |
| autoapprove / auto approval / forApproval | 7923, 8500, 10511, 20250 / 10611 / 20251 |
| enabled (flag) / active | 7923, 20250 / 20251 |
| Valid From / ValidSince | 20250 / 20251 |
| Applicable To (Natural Person, Legal Person) / personType (NATURAL_PERSON, LEGAL_PERSON) | 20250 / 20251, 20637 |
| IS PRESENT / IS_PRESENT | 20250, 20623 / 20251 |
| identity attributes / Security Identity Attributes / eIDAS identity attributes | 1148, 1152 / 7928, 8227 / 20243, 21599 |
| temporary credentials / login credentials / applicant account / Keycloak profile | 5123, 10115 / 2815, 3910 / 24269, 31516 / 22686 |
| event log / business log | 6620 / 31516, 32181 |
| Request Revision / Request review (button text) / revision request | 6283 / 13256 / 13256, 19833 |
| administration dashboard / administration panel | 271 to 278 / 246, 255 |
| Public Dataspace Onboarding Site / Restricted Dataspace Onboarding Site | 259, 260 (both in one story) |
| onboarding request status summary page / onboarding request summary page / application status summary page / onboarding request details page | 263, 264 / 4637, 4650 / 261 / 22676, 31018 |
| information page / detailed information page / details page (governance authority side) | 4649, 4655 / 277, 278 / 24268, 31016, 31019 |
| eIDAS document / eID identity document / eIDAS data | 20243, 20249 / 20249 / 20243, 21599 |

## Totals

| Links | Count |
|---|---|
| named | 188 |
| inferred | 559 (265 to operations, 294 to requirements) |
| total | 747 (453 to operations, 294 to requirements) |

All requirement links are inferred: no criterion names a BP id.
