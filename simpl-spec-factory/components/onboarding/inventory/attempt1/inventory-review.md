# Inventory review: onboarding (step 12b)

Review of `inventory.json` and `inventory.md` (step 12a, engine cab0c12) against the frozen input set in `../specs/`. This step checks the extraction and adds links and vocabulary. It does not judge the specs.

Choices made where the brief left room:

- A path with a server base path prefix that belongs to the operation's own OpenAPI file (`/v1/...`, `v1/...`, `/tier1/v2/...`, `v2/...`) counts as **named**. A prefix that does not belong to that file (`/tier1/onboardingRequests/{id}`, server `/v1`) counts as **inferred**.
- An older form of a path (`/onboarding-request/{id}/approve`, `/mime-type/{id}`, `/onboarding-template/{participantType}`, `/onboardingTemplates/{participantTypeId}`) counts as **inferred**. The reason says which form the text uses.
- Story notes and footnotes that the parser attached to the last criterion (for example in SIMPL-9745) are not used as a basis for a named link.
- UI criteria that only describe layout, login or navigation get no operation link. UI criteria that read, save or change data are linked by meaning.
- Merged criteria (see below) are linked to every operation their text names.

## Extraction issues

257 issues. **33 are parser errors**, 224 are real properties of the source.

| Issue | Ids | Parser error or real | What to change |
|---|---|---|---|
| No acceptance criteria found (10) | SIMPL-246, SIMPL-255, SIMPL-256, SIMPL-257, SIMPL-2815, SIMPL-3910, SIMPL-6248, SIMPL-6273, SIMPL-6620, SIMPL-10115 | Parser error. Each story has an "Acceptance Criteria" heading followed by plain numbered (`#`) or bulleted (`-`) criteria without Given/When/Then. Some use nested `##` and `###` items (SIMPL-2815, SIMPL-3910) or `*...*` emphasis (SIMPL-10115). | Under an Acceptance Criteria heading, take each top-level `#` or `-` item as one criterion, keep nested items as its content, strip `*` emphasis, and mark the criterion "free text, no Given/When/Then". |
| Unnumbered `**Given**` lines, one scenario per line, merged into one criterion; inline `, when` / `, then` not split (8) | SIMPL-266/AC1 (When, Then), SIMPL-278/AC1 (When, Then), SIMPL-6284/AC1 (When, Then), SIMPL-7923/AC1 (When, Then) | Parser error. Each `**Given**` line ending in `\` is a separate scenario: 3 in SIMPL-266, 6 in SIMPL-278, 8 in SIMPL-6284, 8 in SIMPL-7923. SIMPL-5114/AC1 has the same merge (5 scenarios, 4 inline plus 1 multi-line), though it raised no issue. | Start a new criterion at each line that opens with a bold or plain `Given`. Split inline `when` and `then` (any case, after a comma or space) the same way as in numbered items. |
| Inline lowercase `when` / `then` not split in a bold-Given line (2) | SIMPL-5114/AC2 (When, Then) | Parser error. The text reads "Given ..., when the user attempts ..., then the response status code is 403". | Same fix as the row above. |
| Keyword at the start of a continuation line in lower case (2) | SIMPL-5691/AC7 (When, Then) | Parser error. Source lines read `when the user sends a DELETE ...,\` and `then the response status code is 409 ...`. The parser put them in other text. | Match `given`, `when`, `then`, `and` case-insensitively at the start of a continuation line. |
| Uppercase keywords hidden by Jira emphasis markers (3) | SIMPL-8227/AC3 (When, Then), SIMPL-8227/AC4 (When) | Parser error. The source wraps fragments in `*...*` and `{*}`, so `*WHEN` and `*THEN` were not seen. The same markup made the parser drop the first source item of SIMPL-8227 completely (it starts with `{*}GIVEN`), so parsed AC1 to AC4 are source items 2 to 5. | Strip `*`, `{*}` and `{{*}}` before keyword detection. |
| `then:` followed by a nested list (1) | SIMPL-5152/AC6 (Then) | Parser error. The source ends with "then:" and four `##` items (timestamp, author, content, order). The four items are lost from the inventory. | Treat a trailing `then:` as a Then clause and attach the nested `##` items as its text. |
| Path named without a method (4) | SIMPL-5114 (2), SIMPL-5691 (2) | Parser error. The text gives the method: "sends a GET request to /onboardingProcedureTemplates/\{...}". The parser linked all operations on the path (a superset). | Recognise `<METHOD> request to <path>` and unescape `\{`. |
| Path with a server base path prefix (3) | SIMPL-31459 (`POST /tier1/v2/onboardingRequests`), SIMPL-20636 (`GET /v1/user/onboardingData`), SIMPL-31473 (`GET /v1/onboardingRequests`) | Parser error. Each exists once the prefix of its own OpenAPI server URL is removed. | Strip the `servers[].url` path of each OpenAPI file before matching. |
| No Then keyword; the outcome follows the When clause after a comma (86) | SIMPL-259/AC1, AC2; SIMPL-260/AC1 to AC3; SIMPL-261/AC1 to AC3; SIMPL-263/AC1, AC3; SIMPL-264/AC1 to AC3; SIMPL-271/AC1 to AC3; SIMPL-272/AC1 to AC3; SIMPL-273/AC1, AC2; SIMPL-274/AC1 to AC3; SIMPL-275/AC1 to AC4; SIMPL-276/AC1 to AC4; SIMPL-277/AC1; SIMPL-4637/AC1, AC5; SIMPL-4649/AC1, AC3, AC4; SIMPL-4690/AC1; SIMPL-4746/AC1 to AC4; SIMPL-4747/AC1 to AC7; SIMPL-5190/AC1 to AC9; SIMPL-5193/AC8; SIMPL-5504/AC1 to AC4; SIMPL-5505/AC1, AC3 to AC5; SIMPL-6270/AC1 to AC5; SIMPL-6275/AC2, AC3, AC5 to AC7; SIMPL-6283/AC1, AC2; SIMPL-6364/AC6; SIMPL-8887/AC1 to AC3; SIMPL-10510/AC6; SIMPL-20623/AC5 | Real. The source has no Then keyword ("when I ..., I should see ..."). SIMPL-20623/AC5 differs: its outcome sits in an `And` after the When. In SIMPL-259/AC2 the next numbered source item ("An applicant dataspace participant user login is rejected.") was folded in as other text. | Optional: also record the implicit outcome, splitting at "I should", "the system should", "the response status code is", so later steps can read the outcome separately. Keep the issue flag. |
| No When and no Then keyword (120, on 60 criteria) | SIMPL-261/AC4; SIMPL-263/AC2; SIMPL-277/AC2, AC3; SIMPL-4637/AC2 to AC4; SIMPL-4649/AC2; SIMPL-4650/AC1 to AC6; SIMPL-4652/AC1 to AC4; SIMPL-4653/AC1 to AC3; SIMPL-4655/AC1 to AC5; SIMPL-4690/AC2 to AC5; SIMPL-4697/AC1 to AC5; SIMPL-4699/AC1 to AC3; SIMPL-4746/AC5; SIMPL-5193/AC1 to AC7, AC9, AC10; SIMPL-5504/AC5; SIMPL-5505/AC2, AC6; SIMPL-6275/AC1, AC4; SIMPL-6283/AC3 to AC6; SIMPL-8410/AC1 to AC3 | Real. The source is "Given ..., I should ..." or "Given ..., the system should ...". In SIMPL-5193 the scenario of AC1 is split over two numbered source items; the parser kept the second as other text, so the AC numbers after AC1 are one lower than in the Jira rendering. | None beyond the optional implicit-outcome split above. |
| Given and Then without When (5) | SIMPL-1148/AC1, AC3; SIMPL-1152/AC2, AC3; SIMPL-20516/AC2 | Real. The source has "Given ..., then ...". In SIMPL-20516/AC2 the action is an `And` under Given, and the four lines of the Then list went to other text. | Optional: attach unkeyed lines that follow a Then to that Then. |
| Struck through (1) | SIMPL-5123/AC2 | Real. The source wraps the item in `-...-`. | None. |
| No detailed requirements (2) | BP 3A.5, BP 3A.6 | Real. Both pages say "None published at the time of capture." | None. |
| Path not in any API entry file (8) | SIMPL-8410 (`GET` and `PUT /onboarding-template/{participantType}`); SIMPL-9745 (`PUT /onboardingTemplates/participantTypeId`, `GET` and `POST /onboardingTemplates/{participantTypeId}`); SIMPL-22405 (`PATCH .../expirationTimeframe`); SIMPL-22686 (`GET /onboardingRequest/{onboardingRequestsId}`); SIMPL-24286 (`GET /onboardingTemplates`) | Real. Older or different path forms. SIMPL-22686 names its path in a tester note. | None. |
| Path not in any API entry file, prefix of another server (1) | SIMPL-31472 (`GET /tier1/onboardingRequests/{onboardingRequestId}`) | Real. `/tier1` is not the base path of `onboarding-v1.yaml` (`/v1`), which has this path. | Optional: report "matches after prefix removal" as a near match. |
| Method differs from the OpenAPI (1) | SIMPL-9745 (`POST /onboardingProcedureTemplates/{onboardingProcedureTemplateId}`) | Real. A story note says update uses POST; the OpenAPI has PUT. | None. |

### Parser findings that raised no issue

- **Story titles.** 7 titles in `inventory.json` are a list item or heading from the body, not the Jira summary: SIMPL-256 ("Acceptance Criteria"), SIMPL-2815, SIMPL-3910, SIMPL-18603 (password lines), SIMPL-4637, SIMPL-5152 (a criterion line), SIMPL-19832 ("Mail content proposal ..."). The title is on line 1 of each file. Fix: take the title from line 1 only.
- **User story fields.** 124 of 132 stories have `user_story` empty or `{"i want": "to"}`. The source puts "**I want** to" on one line and the text on the next. Fix: read the paragraph after each of As a / I want / So that.
- **Method and path without a leading slash.** `POST v2/onboardingRequests` (SIMPL-21602, SIMPL-21608, SIMPL-22677, SIMPL-22684, SIMPL-22686, SIMPL-22924, SIMPL-23307, SIMPL-24286), `DELETE v1/onboardingRequests/{onboardingRequestId}` (SIMPL-31018, SIMPL-31514, SIMPL-31515), `GET v1/onboardingProcedureTemplates` (SIMPL-24290), `GET v1/user/onboardingData` (SIMPL-21608, SIMPL-24271) are not in `refs`. Fix: allow a path after a method without the leading slash.
- **Older paths after "METHOD request to".** SIMPL-5115, SIMPL-5123, SIMPL-5152, SIMPL-5190, SIMPL-5193, SIMPL-5236, SIMPL-5504, SIMPL-5505, SIMPL-5693, SIMPL-6270, SIMPL-6275 have the path in `refs.paths` but no `method_paths` and no issue. Fix: same as the "path named without a method" row.
- **Trailing underscore.** SIMPL-20519 paths are stored as `/onboardingProcedureTemplates_` (italic markers). Fix: strip `_` around paths.
- **Merged scenario in other text.** SIMPL-7929/AC1 holds a full second scenario ("{*}GIVEN ... WHEN ... PUT ... THEN ...") as other text. Same emphasis-marker fix.
- **Deprecation markers and footnotes.** In SIMPL-22924 each `# [DEPRECATES ...]` marker is attached to the criterion before it, and the first one is lost. SIMPL-22677 and SIMPL-22684 get derived labels out of source order (SIMPL-22684/AC9 is the first scenario). Story footnotes land in the last criterion: SIMPL-9745/AC3, SIMPL-20517/AC1, SIMPL-22686/AC6, SIMPL-22924/AC3. Fix: attach a marker line to the scenario that follows it, and keep text after a blank line at the end as story notes.

## Spot check

10 stories drawn at random (seed 1202), compared clause by clause.

| Story | Result |
|---|---|
| SIMPL-18329 | OK |
| SIMPL-31016 | OK |
| SIMPL-22924 | Split wrongly. The `[DEPRECATES ...]` marker lines are shifted: AC1 carries the marker of AC2, AC2 the marker of AC3, and the AC1 marker ("DEPRECATES AC1, AC2 of SIMPL-21602") is missing. The footnote "(1) They can be deprecated ..." sits in AC3. Clause words are unchanged. |
| SIMPL-7924 | OK |
| SIMPL-276 | OK. Words unchanged. The outcome stays inside the When clause, as in the source (no Then keyword). |
| SIMPL-23304 | OK |
| SIMPL-18235 | OK |
| SIMPL-12206 | OK |
| SIMPL-20517 | OK. The story footnote is kept as other text of AC1. |
| SIMPL-256 | Missing. Both bulleted criteria are absent ("views a summary of the onboarding procedure", "views a button to register"). The title is stored as "Acceptance Criteria". |

8 of 10 OK, 1 split wrongly, 1 missing.

## Coverage from the links

Of 517 live criteria, 416 link to at least one operation and 281 to at least one requirement. The 10 stories without parsed criteria are not in these lists.

**Criteria with no operation and no requirement (65):**
SIMPL-259/AC1, SIMPL-259/AC2, SIMPL-260/AC1, SIMPL-260/AC2, SIMPL-271/AC1, SIMPL-271/AC2, SIMPL-271/AC3, SIMPL-272/AC1, SIMPL-272/AC2, SIMPL-272/AC3, SIMPL-13257/AC1, SIMPL-15909/AC1, SIMPL-15909/AC2, SIMPL-15909/AC3, SIMPL-18603/AC1, SIMPL-18603/AC2, SIMPL-18603/AC3, SIMPL-18603/AC4, SIMPL-18603/AC5, SIMPL-18671/AC1, SIMPL-18671/AC2, SIMPL-18671/AC3, SIMPL-18671/AC4, SIMPL-20243/AC1, SIMPL-20243/AC2, SIMPL-20250/AC8, SIMPL-20250/AC9, SIMPL-20251/AC7, SIMPL-20516/AC1, SIMPL-20516/AC2, SIMPL-20516/AC3, SIMPL-20516/AC4, SIMPL-20516/AC5, SIMPL-20517/AC1, SIMPL-20519/AC6, SIMPL-20637/AC5, SIMPL-21608/AC1, SIMPL-21608/AC2, SIMPL-21608/AC4, SIMPL-21608/AC5, SIMPL-22676/AC4, SIMPL-22684/AC1, SIMPL-22684/AC2, SIMPL-22684/AC3, SIMPL-22684/AC4, SIMPL-22684/AC5, SIMPL-22684/AC6, SIMPL-22684/AC8, SIMPL-22684/AC9, SIMPL-23302/AC1, SIMPL-23304/AC1, SIMPL-23304/AC2, SIMPL-23304/AC3, SIMPL-23304/AC4, SIMPL-24269/AC1, SIMPL-24269/AC2, SIMPL-31018/AC1, SIMPL-31018/AC2, SIMPL-31018/AC3, SIMPL-31018/AC5, SIMPL-31019/AC1, SIMPL-31019/AC2, SIMPL-31019/AC3, SIMPL-31019/AC4, SIMPL-31019/AC6

**Operations with no criterion (6 of 46):**
`GET /info/version`, `GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}`, `PATCH /onboardingStatus/{onboardingStatusId}`, `GET /onboardingStatus`, `GET /participantTypes`, `DELETE /onboardingRequests/{onboardingRequestId}/documents/{documentId}`

**Requirements with no criterion (14 of 28):**
BP03A.02, BP03A.04, BP03A.06, BP03A.07, BP03A.08, BP03A.10, BP03A.11, BP3A.4.1, BP3A.4.2, BP3A.4.3, BP3A.4.4, BP3A.4.5, BP3A.4.6, BP3A.4.7

**Criteria per operation and requirement** (links, of which named, stories):

| Target | Links | Named | Stories |
|---|---|---|---|
| POST /onboardingRequests | 42 | 27 | 19 |
| GET /onboardingRequests/{onboardingRequestId} | 41 | 7 | 25 |
| PUT .../validationRules/{validationRuleId} | 28 | 16 | 8 |
| GET /onboardingRequests | 26 | 3 | 11 |
| POST /onboardingProcedureTemplates | 25 | 12 | 11 |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | 24 | 14 | 13 |
| POST .../validationRules | 23 | 10 | 8 |
| POST .../submit | 22 | 9 | 7 |
| DELETE /onboardingRequests/{onboardingRequestId} | 22 | 15 | 7 |
| POST .../comments | 20 | 0 | 7 |
| PATCH /onboardingRequests/{onboardingRequestId} | 20 | 14 | 3 |
| GET .../validationRules | 15 | 8 | 7 |
| POST .../documents (request additional document) | 15 | 0 | 5 |
| PATCH .../documents (upload document) | 15 | 0 | 4 |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | 14 | 4 | 9 |
| POST .../reject | 12 | 0 | 3 |
| GET /onboardingProcedureTemplates | 11 | 5 | 6 |
| GET .../documents/{documentId}/eidasAttributes | 11 | 8 | 3 |
| POST .../requestRevision | 10 | 0 | 2 |
| GET and PUT /onboardingRequests/{onboardingRequestId}/identityAttributes | 10 and 10 | 2 and 4 | 3 and 3 |
| POST .../approve | 9 | 0 | 4 |
| PUT and GET .../onboardingProcedureTemplates/{id}/identityAttributes | 8 and 5 | 4 and 1 | 2 and 2 |
| GET /user/onboardingData | 8 | 8 | 3 |
| POST .../documents/{documentId}/eidasAttributes | 7 | 5 | 2 |
| PUT .../validationRules (list) | 6 | 6 | 5 |
| DELETE /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | 5 | 5 | 2 |
| GET /eidasAttributes | 5 | 4 | 2 |
| GET /user | 4 | 4 | 2 |
| GET .../documents/{documentId} | 4 | 0 | 2 |
| POST .../evaluateFaultRules | 3 | 2 | 2 |
| DELETE /user, DELETE .../validationRules/{validationRuleId} | 2 each | 0 and 1 | 1 and 2 |
| /mimeTypes operations (5), /mimeTypes/supported | 2 each, 1 | 0 | 1 |
| BP3A.2.4 | 82 | 0 | 17 |
| BP03A.01 | 60 | 0 | 15 |
| BP03A.03 | 57 | 0 | 12 |
| BP3A.1.1 | 46 | 0 | 17 |
| BP3A.3.1 | 25 | 0 | 6 |
| BP3A.2.1 | 24 | 0 | 11 |
| BP3A.2.2 | 20 | 0 | 5 |
| BP03A.05 | 18 | 0 | 4 |
| BP3A.2.5 | 12 | 0 | 3 |
| BP3A.2.6 | 10 | 0 | 3 |
| BP3A.2.3 | 9 | 0 | 4 |
| BP3A.1.2 | 4 | 0 | 3 |
| BP03A.09, BP03A.12 | 1 each | 0 | 1 each |

No criterion names a BP step or requirement id, so all requirement links are inferred. The full link list, including the criteria per operation and per requirement, is in `links.json`.

## Vocabulary

Ids are story keys, BP pages (BP03A README, 3A.1 to 3A.6, the dynamic views) and "OpenAPI" (the three entry files). Where a term appears in many stories, the first ten are listed with the count of the rest.

### Actors and roles

| Term | Where |
|---|---|
| Applicant / APPLICANT (role) | 54 stories, e.g. SIMPL-257, SIMPL-259, SIMPL-4650, SIMPL-6275 (+50 more); BP03A, 3A.5, both dynamic views, OpenAPI |
| user responsible for onboarding (an applicant dataspace participant) | 45 stories: SIMPL-261, SIMPL-263, SIMPL-264, SIMPL-266, SIMPL-3910, SIMPL-4637, SIMPL-4650, SIMPL-4653, SIMPL-4690, SIMPL-4699 (+35 more) |
| applicant dataspace participant (user) | 55 stories: SIMPL-256, SIMPL-257, SIMPL-259, SIMPL-260, SIMPL-261, SIMPL-263, SIMPL-264, SIMPL-266, SIMPL-1148, SIMPL-2815 (+45 more) |
| applicant participant | SIMPL-1148, SIMPL-1152, SIMPL-5504, SIMPL-5698; BP03A dynamic view |
| requester | SIMPL-273, SIMPL-274, SIMPL-276, SIMPL-277 |
| Participant | SIMPL-273, SIMPL-274, SIMPL-1148, SIMPL-2815, SIMPL-3910, SIMPL-4637, SIMPL-18603, SIMPL-18671, SIMPL-22676; all BP pages; OpenAPI |
| Governance Authority / dataspace governance authority user / GA | 68 stories, e.g. SIMPL-246, SIMPL-255, SIMPL-271 to SIMPL-278 (+58 more); GA in SIMPL-18234, SIMPL-18235, SIMPL-18329, SIMPL-19809; BP03A, 3A.1, 3A.6, both dynamic views |
| NOTARY (role) / notary | 60 stories, e.g. SIMPL-264, SIMPL-266, SIMPL-271 to SIMPL-278 (+50 more); lower case in SIMPL-13256, SIMPL-13257; OpenAPI |
| Tier 2 authorization operator | 30 stories: SIMPL-1148, SIMPL-1152, SIMPL-4637, SIMPL-4649, SIMPL-4650, SIMPL-4652, SIMPL-4655, SIMPL-4697, SIMPL-5152, SIMPL-5190 (+20 more) |
| approving authority user | SIMPL-264, SIMPL-266 |
| T2IAA_M / Tier 2 authorization (authorisation) manager | 32 stories: SIMPL-246, SIMPL-255, SIMPL-4746, SIMPL-4747, SIMPL-5114, SIMPL-5115, SIMPL-5691, SIMPL-6364, SIMPL-7923, SIMPL-7928 (+22 more); OpenAPI |
| IATTR_M / Tier 2 identity attributes manager | SIMPL-18671 |
| IT system administrator | SIMPL-20250, SIMPL-20251, SIMPL-20516, SIMPL-20519, SIMPL-20637 |
| Natural Person / Legal Person / representative | SIMPL-20636, SIMPL-21602 (both); Legal Person also SIMPL-22924; SIMPL-20250 |
| background service / background job | SIMPL-6248, SIMPL-10115, SIMPL-10611, SIMPL-12206, SIMPL-20623, SIMPL-24269 |
| onboarding request evaluation engine | SIMPL-32181 |
| participant types: Consumer, Data Provider, Application Provider, Infrastructure Provider | SIMPL-2815, SIMPL-3910, SIMPL-18603; BP03A, 3A.1, 3A.3, dynamic view; OpenAPI |

### Statuses and enumerated values

| Term | Where |
|---|---|
| IN PROGRESS | 18 stories: SIMPL-6248, SIMPL-6270, SIMPL-6275, SIMPL-6283, SIMPL-6284, SIMPL-6620, SIMPL-7924, SIMPL-8226, SIMPL-10611, SIMPL-10820 (+8 more); BP03A dynamic view |
| "in progress" (lower case) | SIMPL-263, SIMPL-276, SIMPL-4637 |
| IN REVIEW | 18 stories: SIMPL-6270, SIMPL-6275, SIMPL-6283, SIMPL-6284, SIMPL-6362, SIMPL-6620, SIMPL-8226, SIMPL-8228, SIMPL-10611, SIMPL-10820 (+8 more) |
| EVALUATING | SIMPL-6362, SIMPL-7924, SIMPL-8226, SIMPL-10820, SIMPL-12206, SIMPL-31018, SIMPL-31019, SIMPL-31515; OpenAPI |
| APPROVED / "approved" | SIMPL-6284, SIMPL-6620, SIMPL-10611, SIMPL-19832, SIMPL-19833, SIMPL-31018, SIMPL-31019, SIMPL-31514, SIMPL-31515; "approved" in SIMPL-264, SIMPL-4637; OpenAPI |
| "accepted" | SIMPL-276 (status filter), SIMPL-274 (in progress/accepted/rejected) |
| REJECTED / "rejected" / "Rejected" | SIMPL-6248, SIMPL-6284, SIMPL-6620, SIMPL-10115, SIMPL-19833, SIMPL-20623, SIMPL-24269, SIMPL-31018, SIMPL-31019, SIMPL-31514, SIMPL-31515; "rejected" SIMPL-266, SIMPL-276, SIMPL-4637; "Rejected" SIMPL-4697, SIMPL-4699; OpenAPI |
| status new | SIMPL-5504, SIMPL-5505 |
| temporary rejected | SIMPL-19833 |
| expires / expiration | SIMPL-5691, SIMPL-19833 |
| rule outcomes SUCCESS, REJECTED, ERROR, FAULT | SUCCESS: SIMPL-6362, SIMPL-8226, SIMPL-10820, SIMPL-20251, SIMPL-20623; ERROR: SIMPL-6248, SIMPL-6362, SIMPL-8226, SIMPL-10115, SIMPL-10611, SIMPL-10820, SIMPL-20623; FAULT: SIMPL-6362, SIMPL-8226, SIMPL-10820; OpenAPI |
| rule types DOCUMENT_CONTENT_CHECK, DOCUMENT_PRESENCE_CHECK, COMPOSITE, EIDAS | SIMPL-6364, SIMPL-7923; SIMPL-10510, SIMPL-10511; SIMPL-8499, SIMPL-8500; SIMPL-20250, SIMPL-20251, SIMPL-20623; OpenAPI |
| rule flags enabled, required, auto approve | SIMPL-7923, SIMPL-7924, SIMPL-8500, SIMPL-10511, SIMPL-10611, SIMPL-20250, SIMPL-20251; OpenAPI |
| eIDAS rule conditions IS PRESENT, CONTAINS | SIMPL-20250, SIMPL-20623 |
| document types UPLOAD, EIDAS_REMOTE_FETCH | SIMPL-20517, SIMPL-20532; OpenAPI |
| event type STATUS CHANGED | SIMPL-6620 |
| authentication provider EIDAS, SIMPL_AUTH | SIMPL-23296; OpenAPI |

### Main data objects

| Term | Where |
|---|---|
| onboarding request | 103 stories, e.g. SIMPL-257, SIMPL-261, SIMPL-263 (+100 more); BP03A, 3A.1, 3A.2, 3A.6, dynamic views; OpenAPI |
| onboarding procedure template | 41 stories: SIMPL-4746, SIMPL-4747, SIMPL-5114, SIMPL-5115, SIMPL-5123, SIMPL-5691, SIMPL-5698, SIMPL-6364, SIMPL-7923, SIMPL-7928 (+31 more); OpenAPI |
| onboarding template | 17 stories: SIMPL-7923, SIMPL-7924, SIMPL-7929, SIMPL-8227, SIMPL-8228, SIMPL-8410, SIMPL-8500, SIMPL-8887, SIMPL-10511, SIMPL-18234 (+7 more); OpenAPI |
| onboarding procedure | SIMPL-246, SIMPL-256, SIMPL-260, SIMPL-4649, SIMPL-4746, SIMPL-4747, SIMPL-5123, SIMPL-5698, SIMPL-9745, SIMPL-9746 (+4 more); BP03A |
| onboarding request template | SIMPL-8887, SIMPL-23307 |
| document template | 18 stories: SIMPL-5190, SIMPL-5691, SIMPL-7923, SIMPL-8410, SIMPL-8500, SIMPL-8887, SIMPL-10511, SIMPL-18911, SIMPL-20243, SIMPL-20249 (+8 more); OpenAPI |
| document, additional document, document request | additional document: SIMPL-4637, SIMPL-4649, SIMPL-5190, SIMPL-13256, SIMPL-13257; document request: SIMPL-5190, SIMPL-13256, SIMPL-13257 |
| validation rule, rule execution | validation rule: 21 stories, e.g. SIMPL-5691, SIMPL-6362, SIMPL-6364 (+18 more); rule execution: SIMPL-6362, SIMPL-8226, SIMPL-10611, SIMPL-31514, SIMPL-31515; OpenAPI |
| identity attribute | 17 stories: SIMPL-1148, SIMPL-1152, SIMPL-5691, SIMPL-7928, SIMPL-7929, SIMPL-8227, SIMPL-8228, SIMPL-18671, SIMPL-20243, SIMPL-20249 (+7 more); BP03A, 3A.3, 3A.4; OpenAPI |
| security identity attribute | SIMPL-7928, SIMPL-7929, SIMPL-8227, SIMPL-8228 |
| eIDAS attribute | SIMPL-20250, SIMPL-20251, SIMPL-20516, SIMPL-20519, SIMPL-20596, SIMPL-20636, SIMPL-20637, SIMPL-21599, SIMPL-22924; OpenAPI |
| eIDAS document / eID identity document | eIDAS document: 12 stories, SIMPL-20243 to SIMPL-21599; eID identity document: SIMPL-20249 |
| participant type | 37 stories, e.g. SIMPL-273, SIMPL-274, SIMPL-277 (+34 more); 3A.3, 3A.5; OpenAPI |
| MIME type | SIMPL-4649, SIMPL-4650, SIMPL-4747, SIMPL-5115, SIMPL-5190, SIMPL-5193; OpenAPI. RFC 6838 in SIMPL-4649, SIMPL-5190, SIMPL-5193; RFC 2046 in SIMPL-4747 |
| comment | SIMPL-4637, SIMPL-4650, SIMPL-4652, SIMPL-4655, SIMPL-4690, SIMPL-5152, SIMPL-6275, SIMPL-6283, SIMPL-6284, SIMPL-10115 (+3 more); OpenAPI |
| rejection cause / rejection reason | cause: SIMPL-4697, SIMPL-4699, SIMPL-5505, SIMPL-6248; OpenAPI. reason: SIMPL-266 |
| application instructions / onboarding instructions | application: SIMPL-18234, SIMPL-18235, SIMPL-18329, SIMPL-19809; OpenAPI. onboarding: SIMPL-18329, SIMPL-19809 |
| expiration timeframe, time unit | SIMPL-5691, SIMPL-5693, SIMPL-6248, SIMPL-6270, SIMPL-9745, SIMPL-9746, SIMPL-22405; time unit SIMPL-9745, SIMPL-9746, SIMPL-22405; OpenAPI |
| credentialId | SIMPL-22405; OpenAPI |
| contact email / requester email | contact: SIMPL-31016, SIMPL-31308, SIMPL-31459, SIMPL-31472, SIMPL-31473, SIMPL-31476; OpenAPI. requester: SIMPL-273, SIMPL-274, SIMPL-276, SIMPL-277 |
| organisation (organization) name / Legal Name | 19 stories, e.g. SIMPL-2815, SIMPL-3910, SIMPL-18603, SIMPL-21602 (+15 more); Legal Name SIMPL-20636 |
| user onboarding data | SIMPL-20636, SIMPL-21608, SIMPL-24271; OpenAPI |
| business log / event log | business log: SIMPL-31516, SIMPL-32181. event log: SIMPL-6620, SIMPL-32181 |
| temporary credentials / login credentials | temporary: SIMPL-5123, SIMPL-10115, SIMPL-24269; dynamic views. login: SIMPL-259, SIMPL-260, SIMPL-271, SIMPL-272, SIMPL-2815, SIMPL-3910, SIMPL-18603 |
| security credentials, certificate, CSR, key pair | security credentials and key pair: BP03A, 3A.4, dynamic views; certificate: SIMPL-4637, SIMPL-22405, BP03A, 3A.4; CSR: SIMPL-4637, TCV dynamic view |
| applicant account / Keycloak account | SIMPL-22924, SIMPL-24269, SIMPL-31516, SIMPL-32181 |
| monetisation model | BP03A, 3A.5, 3A.6 only |

### Word pairs that may mean the same

Listed, not decided.

| Words | Where |
|---|---|
| onboarding procedure template / onboarding template / onboarding procedure / onboarding request template | see data objects; "onboarding request template ID" in SIMPL-23307 |
| Applicant / user responsible for onboarding / applicant dataspace participant (user) / applicant participant / requester | see actors |
| Applicant / Participant (BP03A uses Participant for the onboarded state and in the trigger) | BP03A; SIMPL-1148, SIMPL-4637 |
| NOTARY / Tier 2 authorization operator / notary / approving authority user / Governance Authority | see actors |
| T2IAA_M / Tier 2 authorization manager / Tier 2 Authorisation Manager | see actors |
| "accepted" / APPROVED / "approved" | SIMPL-274, SIMPL-276 vs SIMPL-264, SIMPL-4637, SIMPL-6284 |
| status new / IN PROGRESS | SIMPL-5504, SIMPL-5505 vs SIMPL-6275, SIMPL-6284 |
| ERROR / FAULT (rule outcome) | SIMPL-6362 ("ERROR (FAULT) state"), SIMPL-8226, SIMPL-10820 |
| temporary rejected / IN PROGRESS after a rejection | SIMPL-19833 vs SIMPL-10820 |
| rejection cause / rejection reason | SIMPL-4697, SIMPL-4699, SIMPL-5505 vs SIMPL-266 |
| application instructions / onboarding instructions | SIMPL-18234, SIMPL-18235 vs SIMPL-18329, SIMPL-19809 |
| additional document / document request / requested document | SIMPL-4649, SIMPL-5190, SIMPL-13256, SIMPL-13257 |
| identity attribute / security identity attribute | SIMPL-7928, SIMPL-7929, SIMPL-8227, SIMPL-8228 (titles) vs their bodies |
| eIDAS document / eID identity document | SIMPL-20249 |
| contact email / requester email / email address | SIMPL-31459 vs SIMPL-273 to SIMPL-277 vs SIMPL-20636, SIMPL-21602 |
| organisation name / organization name / Legal Name | SIMPL-20636, SIMPL-21602, SIMPL-31308 |
| onboarding request summary page / onboarding request status summary page / application status summary page / onboarding request details page | SIMPL-261, SIMPL-263, SIMPL-4637, SIMPL-22676, SIMPL-31476 |
| onboarding request information page / detailed information page / onboarding request details page (Governance Authority side) | SIMPL-277, SIMPL-278, SIMPL-4652, SIMPL-31016, SIMPL-31019 |
| onboarding administration dashboard / administration panel / administration area | SIMPL-246, SIMPL-255, SIMPL-271, SIMPL-272 |
| Public Dataspace Onboarding Site / public onboarding page / Onboarding home page / onboarding portal | SIMPL-259 to SIMPL-4699, SIMPL-21608, SIMPL-22676, SIMPL-22684, SIMPL-23304 |
| business log / event log | SIMPL-6620, SIMPL-31516, SIMPL-32181 |
| credentials (download link) / security credentials / certificate | SIMPL-4637 vs BP03A.08 to BP03A.10 |
| onboarding application (the software) / application (the request) | SIMPL-12206, SIMPL-22924, SIMPL-23296 vs BP03A.01, BP03A.06 |
| MIME type per RFC 6838 / per RFC 2046 | SIMPL-4649, SIMPL-5190, SIMPL-5193 vs SIMPL-4747 |

## Totals

| Item | Count |
|---|---|
| Links | 864 |
| Named | 198 (all to operations) |
| Inferred | 666 (297 to operations, 369 to requirements) |
| Extraction issues: parser errors | 33 |
| Extraction issues: real | 224 |
| Spot check | 8 OK, 1 split wrongly, 1 missing |
