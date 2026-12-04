# Inventory review: onboarding (step 12b)

Review of `inventory.json` and `inventory.md` against the frozen inputs in `../specs/`. Reviewed 2026-12-02. This step extracts and links. It does not judge the specs.

Choices made where the brief left room:

- An issue counts as a **parser error** when the script misread the source (a keyword it missed, a sub-item it split off, a path it misread). It counts as **real** when the source itself has that property, even when the script also got the criterion boundaries wrong. Such boundary errors are listed separately, under "Not in the issue list".
- A path like `POST v2/onboardingRequests` or `DELETE v1/onboardingRequests/{id}` counts as **named** for the matching operation. A legacy path such as `POST /onboarding-request/{id}/approve`, which no API file has, counts as **inferred**, and the reason quotes the legacy path.
- UI criteria link to an operation only when the UI action maps clearly to one backend operation. Otherwise they link only to requirements.
- The 10 spot-check stories were drawn with `random.seed(1202)` from the 132 story keys.
- Struck criteria (SIMPL-5123/AC2) get no links.

## Extraction issues

348 issues: **49 parser errors**, **299 real**.

Summary by pattern:

| Pattern | Count | Verdict | What to change |
|---|---|---|---|
| `##`/`###` nested sub-items turned into separate ACs (SIMPL-2815 AC2-AC9, AC11-AC19; SIMPL-3910 AC2-AC9, AC11-AC26) | 41 | parser | Treat `##`, `###` and deeper items as part of the parent `#` item: append them to the parent AC text (or to its last clause) and do not number them. |
| Item starting with `When` (plain or bold-wrapped `**When`) not recognised (SIMPL-2815/AC20, AC21; SIMPL-3910/AC27, AC28; SIMPL-6620/AC1) | 5 | parser | Strip `**`, `*`, `_` and `{*}` markup before keyword detection, and accept a keyword at the start of an item, not only after `Given`. The "no Then" property would then remain, and is real. |
| `, then:` followed by `##` sub-items (SIMPL-5152/AC6) | 1 | parser | Recognise lower-case `then` after a comma, followed by a colon, and take the sub-items as the Then content. |
| Path inside italic markup, `_POST /onboardingProcedureTemplates_` and `PUT _/onboardingProcedureTemplates/\{onboardingProcedureTemplateID}_` (SIMPL-20519) | 2 | parser | Strip `_` and `\` before path matching, then read the method in front. Link only POST and PUT, not all operations on the path. |
| "no Then clause" | 156 | 155 real, 1 parser (SIMPL-5152/AC6, above) | The source has no Then keyword. The outcome often stays inside the When or Given text ("there should be", "I should see"). Nothing to change. |
| "no When clause" | 67 | real | The source has no When keyword. Nothing to change. |
| "heading without Given/When/Then clauses" on plain list items | 72 | 46 parser (the 41 sub-items and 5 When items above), 26 real | For the real ones, the property is true. The label says "heading", but every one of the 72 is a `#` or `-` list item (`form` = "list item, no Given/When/Then"). Rename the issue to "list item without Given/When/Then". |
| Path with a server base path (`/v1/...`, `/v2/...`, `/tier1/v2/...`) matched after stripping it | 17 | real | The match is correct. Keep it as information, not as an issue. |
| Legacy or misspelled path that is in no API file (`/onboarding-request...`, `/mime-type...`, `/onboarding-template...`, `/onboardingTemplates...`, `GET /onboardingRequest/{onboardingRequestsId}`, `GET /tier1/onboardingRequests/{id}`, `PATCH .../expirationTimeframe`, `PUT /onboardingTemplates/participantTypeId`) | 29 | real | The story really names these paths. Nothing to change. |
| POST on `/onboardingProcedureTemplates/{onboardingProcedureTemplateId}`, which the API file defines only with GET, PUT and DELETE | 1 | real | Nothing to change. |
| Struck criterion SIMPL-5123/AC2 left out of the live count | 1 | real | Correct handling. |
| Story without ACs (SIMPL-257) | 1 | real | Nothing to change. |
| BP 3A.5 and 3A.6 without detailed requirements | 2 | real | The source says "None published at the time of capture". |

Full list:

| Issue | Verdict | What to change (parser) or why (real) |
|---|---|---|
| SIMPL-246/AC1: heading without Given/When/Then clauses | real | Source item is a plain sentence with no Given/When/Then keyword. |
| SIMPL-246/AC2: heading without Given/When/Then clauses | real | Source item is a plain sentence with no Given/When/Then keyword. |
| SIMPL-246/AC3: heading without Given/When/Then clauses | real | Source item is a plain sentence with no Given/When/Then keyword. |
| SIMPL-255/AC1: heading without Given/When/Then clauses | real | Source numbered item genuinely has no Given/When/Then keyword. |
| SIMPL-255/AC2: heading without Given/When/Then clauses | real | Source numbered item genuinely has no Given/When/Then keyword. |
| SIMPL-255/AC3: heading without Given/When/Then clauses | real | Source numbered item genuinely has no Given/When/Then keyword. |
| SIMPL-256/AC1: heading without Given/When/Then clauses | real | Source is a plain '-' bullet with no Given/When/Then keyword. The issue wording says 'heading' but the AC has no heading; the property itself (no clauses) is true. |
| SIMPL-256/AC2: heading without Given/When/Then clauses | real | Same as AC1: plain bullet, no keyword in source. |
| SIMPL-257: no acceptance criteria found | real | Source has only a one-sentence description (verify registration via standard Keycloak and create a request); no user story, no Acceptance Criteria section, no list. |
| SIMPL-259/AC1: no Then clause | real | Source has no Then keyword (', I should be redirected'). |
| SIMPL-259/AC2: no Then clause | real | Source has no Then keyword (', I should not be authenticated'). |
| SIMPL-260/AC1: no Then clause | real | Source has Given and when, outcome written as 'I should be redirected', no Then keyword. |
| SIMPL-260/AC2: no Then clause | real | Source has Given and when, no Then keyword. |
| SIMPL-260/AC3: no Then clause | real | Source has Given and when, no Then keyword. |
| SIMPL-261/AC1: no Then clause | real | Source item has Given and when, outcome phrased as 'I should see', no Then keyword. |
| SIMPL-261/AC2: no Then clause | real | Outcome phrased as 'should be successfully submitted', no Then keyword. |
| SIMPL-261/AC3: no Then clause | real | Outcome phrased as 'I should be redirected', no Then keyword. |
| SIMPL-261/AC4: no Then clause | real | No Then keyword in source item 4. |
| SIMPL-261/AC4: no When clause | real | Source item 4 has only 'Given ... I should see', no when. |
| SIMPL-263/AC1: no Then clause | real | Source item 1 is 'Given ..., when ..., I should see ...' with no Then keyword. |
| SIMPL-263/AC2: no Then clause | real | No Then keyword in source item 2. |
| SIMPL-263/AC2: no When clause | real | Source item 2 is a single Given sentence with 'should be clearly displayed', no When keyword. |
| SIMPL-263/AC3: no Then clause | real | Source item 3 uses 'I should be able to view', no Then keyword. |
| SIMPL-264/AC1: no Then clause | real | Source has no Then keyword (', I should see'). |
| SIMPL-264/AC2: no Then clause | real | Source has no Then keyword (', the status ... should be updated'). |
| SIMPL-264/AC3: no Then clause | real | Source has no Then keyword (', I should be able to view'). |
| SIMPL-266/AC1: no Then clause | real | Source has Given and when, no Then keyword. |
| SIMPL-266/AC2: no Then clause | real | Source has Given and when, no Then keyword. |
| SIMPL-266/AC3: no Then clause | real | Source has Given and when, no Then keyword. |
| SIMPL-271/AC1: no Then clause | real | Outcome phrased as 'I should be redirected', no Then keyword. |
| SIMPL-271/AC2: no Then clause | real | Outcome phrased as 'I should be authenticated', no Then keyword. |
| SIMPL-271/AC3: no Then clause | real | Outcome phrased as 'I should be denied access', no Then keyword. |
| SIMPL-272/AC1: no Then clause | real | Given/when/'I should be redirected', no Then keyword. |
| SIMPL-272/AC2: no Then clause | real | Given/when/'I should be authenticated', no Then keyword. |
| SIMPL-272/AC3: no Then clause | real | Given/when/'I should be granted access', no Then keyword. |
| SIMPL-273/AC1: no Then clause | real | Source has no Then keyword (', I should see a table'). |
| SIMPL-273/AC2: no Then clause | real | Source has no Then keyword (', the table should display'). |
| SIMPL-274/AC1: no Then clause | real | Source has Given and when, no Then keyword. |
| SIMPL-274/AC2: no Then clause | real | Source has Given and when, no Then keyword. |
| SIMPL-274/AC3: no Then clause | real | Source has Given and when, no Then keyword. |
| SIMPL-275/AC1: no Then clause | real | Outcome phrased with 'I should see', no Then keyword. |
| SIMPL-275/AC2: no Then clause | real | Outcome phrased with 'should be sorted', no Then keyword. |
| SIMPL-275/AC3: no Then clause | real | Outcome phrased with 'should be sorted', no Then keyword. |
| SIMPL-275/AC4: no Then clause | real | Outcome phrased with 'should be maintained', no Then keyword. |
| SIMPL-276/AC1: no Then clause | real | Given/when/'there should be a filter section', no Then keyword. |
| SIMPL-276/AC2: no Then clause | real | Given/when/'should display only', no Then keyword. |
| SIMPL-276/AC3: no Then clause | real | Given/when/'should display only', no Then keyword. |
| SIMPL-276/AC4: no Then clause | real | Given/when/'should display only', no Then keyword. |
| SIMPL-277/AC1: no Then clause | real | Source has no Then keyword (', each row ... should be interactive'). |
| SIMPL-277/AC2: no Then clause | real | Source has no Then keyword (', the system should navigate'). |
| SIMPL-277/AC2: no When clause | real | Source is Given followed directly by the outcome; no When keyword. |
| SIMPL-277/AC3: no Then clause | real | Source has no Then keyword (', I should be able to see'). |
| SIMPL-277/AC3: no When clause | real | Source is Given followed directly by the outcome; no When keyword. |
| SIMPL-278/AC1: no Then clause | real | Source has Given and when, outcome 'there should be two buttons', no Then keyword. |
| SIMPL-278/AC2: no Then clause | real | Source has Given and when, no Then keyword. |
| SIMPL-278/AC3: no Then clause | real | True of every source line in this AC. The AC itself merges two source criteria (see extraction notes). |
| SIMPL-278/AC4: no Then clause | real | True of every source line in this AC. The AC itself merges two source criteria (see extraction notes). |
| SIMPL-278/AC4: no When clause | real | True of every source line in this AC. The AC itself merges two source criteria (see extraction notes). |
| SIMPL-1148/AC1: no When clause | real | Source item 1 is 'Given ..., then ...' with no when. |
| SIMPL-1148/AC3: no When clause | real | Source item 3 is 'Given ..., then ...' with no when. |
| SIMPL-1152/AC2: no When clause | real | Source item 2 is 'Given that the user unselects ..., then ...', no When keyword. |
| SIMPL-1152/AC3: no When clause | real | Source item 3 is 'Given ... and clicks on Approve, then ...', the action sits inside Given, no When keyword. |
| SIMPL-2815/AC1: heading without Given/When/Then clauses | real | Source item 1 has no Given/When/Then keyword (but it loses its '##' field list, see extra). |
| SIMPL-2815/AC2: heading without Given/When/Then clauses | parser | '## Email;' is a sub-item of item 1; script should fold it into AC1 instead of creating an AC. |
| SIMPL-2815/AC3: heading without Given/When/Then clauses | parser | '## Organization name;' is a sub-item of item 1; fold into AC1. |
| SIMPL-2815/AC4: heading without Given/When/Then clauses | parser | '## Participant type;' is a sub-item of item 1; fold into AC1. |
| SIMPL-2815/AC5: heading without Given/When/Then clauses | parser | '## Surname;' is a sub-item of item 1; fold into AC1. |
| SIMPL-2815/AC6: heading without Given/When/Then clauses | parser | '## Name;' is a sub-item of item 1; fold into AC1. |
| SIMPL-2815/AC7: heading without Given/When/Then clauses | parser | '## Username;' is a sub-item of item 1; fold into AC1. |
| SIMPL-2815/AC8: heading without Given/When/Then clauses | parser | '## Password;' is a sub-item of item 1; fold into AC1. |
| SIMPL-2815/AC9: heading without Given/When/Then clauses | parser | '## Password confirmation.' is a sub-item of item 1; fold into AC1. |
| SIMPL-2815/AC10: heading without Given/When/Then clauses | real | Source item 2 has no Given/When/Then keyword (but it loses its '##' constraint list, see extra). |
| SIMPL-2815/AC11: heading without Given/When/Then clauses | parser | '## Email - must be a valid email format' is a sub-item of item 2; fold into AC10. |
| SIMPL-2815/AC12: heading without Given/When/Then clauses | parser | '## Organization name - ...' is a sub-item of item 2; fold into AC10. |
| SIMPL-2815/AC13: heading without Given/When/Then clauses | parser | '## Participant type - ...' is a sub-item of item 2; fold into AC10. |
| SIMPL-2815/AC14: heading without Given/When/Then clauses | parser | '## Surname - ...' is a sub-item of item 2; fold into AC10. |
| SIMPL-2815/AC15: heading without Given/When/Then clauses | parser | '## Name - ...' is a sub-item of item 2; fold into AC10. |
| SIMPL-2815/AC16: heading without Given/When/Then clauses | parser | '## Username - ...' is a sub-item of item 2; fold into AC10. |
| SIMPL-2815/AC17: heading without Given/When/Then clauses | parser | '## Password - must match the password confirmation' is a sub-item of item 2; fold into AC10. |
| SIMPL-2815/AC18: heading without Given/When/Then clauses | parser | '## Password rules: ...' is a sub-item of item 2; fold into AC10. |
| SIMPL-2815/AC19: heading without Given/When/Then clauses | parser | '## Password confirmation - must match the password.' is a sub-item of item 2; fold into AC10. |
| SIMPL-2815/AC20: heading without Given/When/Then clauses | parser | Source item starts with 'When an applicant ... submits the registration form'; script should recognise a When keyword at the start of an item (no Then keyword, so 'no Then clause' would be the real issue). |
| SIMPL-2815/AC21: heading without Given/When/Then clauses | parser | Source item starts with 'When an applicant ... submits a form'; script should recognise a leading When keyword (no Then keyword in source). |
| SIMPL-2815/AC22: heading without Given/When/Then clauses | real | Source item is a plain sentence with no Given/When/Then keyword. |
| SIMPL-3910/AC1: heading without Given/When/Then clauses | real | Top-level item 1 genuinely has no Given/When/Then keyword (its ## sub-items should be folded into it). |
| SIMPL-3910/AC2: heading without Given/When/Then clauses | parser | ## sub-item (field 'Email') of item 1; fold into AC1 instead of a separate AC. |
| SIMPL-3910/AC3: heading without Given/When/Then clauses | parser | ## sub-item of item 1; fold into AC1. |
| SIMPL-3910/AC4: heading without Given/When/Then clauses | parser | ## sub-item of item 1; fold into AC1. |
| SIMPL-3910/AC5: heading without Given/When/Then clauses | parser | ## sub-item of item 1; fold into AC1. |
| SIMPL-3910/AC6: heading without Given/When/Then clauses | parser | ## sub-item of item 1; fold into AC1. |
| SIMPL-3910/AC7: heading without Given/When/Then clauses | parser | ## sub-item of item 1; fold into AC1. |
| SIMPL-3910/AC8: heading without Given/When/Then clauses | parser | ## sub-item of item 1; fold into AC1. |
| SIMPL-3910/AC9: heading without Given/When/Then clauses | parser | ## sub-item of item 1; fold into AC1. |
| SIMPL-3910/AC10: heading without Given/When/Then clauses | real | Top-level item 2 genuinely has no Given/When/Then keyword (its ## and ### sub-items should be folded into it). |
| SIMPL-3910/AC11: heading without Given/When/Then clauses | parser | ## sub-item (field validation) of item 2; fold into AC10. |
| SIMPL-3910/AC12: heading without Given/When/Then clauses | parser | ## sub-item of item 2; fold into AC10. |
| SIMPL-3910/AC13: heading without Given/When/Then clauses | parser | ## sub-item of item 2; fold into AC10. |
| SIMPL-3910/AC14: heading without Given/When/Then clauses | parser | ## sub-item of item 2; fold into AC10. |
| SIMPL-3910/AC15: heading without Given/When/Then clauses | parser | ## sub-item of item 2; fold into AC10. |
| SIMPL-3910/AC16: heading without Given/When/Then clauses | parser | ## sub-item of item 2; fold into AC10. |
| SIMPL-3910/AC17: heading without Given/When/Then clauses | parser | ## sub-item of item 2; fold into AC10. |
| SIMPL-3910/AC18: heading without Given/When/Then clauses | parser | ## sub-item 'Password rules:' of item 2; fold into AC10 together with its ### children. |
| SIMPL-3910/AC19: heading without Given/When/Then clauses | parser | ### password rule under item 2; fold into AC10. |
| SIMPL-3910/AC20: heading without Given/When/Then clauses | parser | ### password rule under item 2; fold into AC10. |
| SIMPL-3910/AC21: heading without Given/When/Then clauses | parser | ### password rule under item 2; fold into AC10. |
| SIMPL-3910/AC22: heading without Given/When/Then clauses | parser | ### password rule under item 2; fold into AC10. |
| SIMPL-3910/AC23: heading without Given/When/Then clauses | parser | ### password rule under item 2; fold into AC10. |
| SIMPL-3910/AC24: heading without Given/When/Then clauses | parser | ### password rule under item 2; fold into AC10. |
| SIMPL-3910/AC25: heading without Given/When/Then clauses | parser | ### password rule under item 2; fold into AC10. |
| SIMPL-3910/AC26: heading without Given/When/Then clauses | parser | ## sub-item 'Password confirmation' of item 2; fold into AC10. |
| SIMPL-3910/AC27: heading without Given/When/Then clauses | parser | Item starts with bold-wrapped '**When an applicant ...'; strip ** and record a When clause. Source has no Then keyword, so 'no Then clause' would remain. |
| SIMPL-3910/AC28: heading without Given/When/Then clauses | parser | Item starts with bold-wrapped '**When an applicant ...'; record a When clause. No Then keyword in source. |
| SIMPL-3910/AC29: heading without Given/When/Then clauses | real | Top-level item genuinely has no Given/When/Then keyword. |
| SIMPL-3910/AC30: heading without Given/When/Then clauses | real | Top-level item ('Until every fields ...') genuinely has no Given/When/Then keyword. |
| SIMPL-4637/AC1: no Then clause | real | Source item 1 uses 'I should see ... the following information:' with no Then keyword (its ## sub-items are a separate extraction problem, see extra). |
| SIMPL-4637/AC2: no Then clause | real | No Then keyword in source item 2. |
| SIMPL-4637/AC2: no When clause | real | Source item 2 is 'Given ..., if ..., I should see', no when. |
| SIMPL-4637/AC3: no Then clause | real | No Then keyword in source item 3. |
| SIMPL-4637/AC3: no When clause | real | Source item 3 is 'Given ..., if ..., I should see', no when. |
| SIMPL-4637/AC4: no Then clause | real | No Then keyword in source item 4. |
| SIMPL-4637/AC4: no When clause | real | Source item 4 is 'Given ..., I should see', no when. |
| SIMPL-4637/AC5: no Then clause | real | Source item 5 has Given and when, outcome 'I should see', no Then keyword. |
| SIMPL-4649/AC1: no Then clause | real | Given/when/'I should see a form', no Then keyword. |
| SIMPL-4649/AC2: no Then clause | real | No Then keyword in source item 2. |
| SIMPL-4649/AC2: no When clause | real | Single Given sentence with 'I should be able to enter', no When keyword. |
| SIMPL-4649/AC3: no Then clause | real | Given/when/'the system does not permit', no Then keyword. |
| SIMPL-4649/AC4: no Then clause | real | Given/when/'I should see an update', no Then keyword. |
| SIMPL-4650/AC1: no Then clause | real | Source has no Then keyword (', I should see a section'). |
| SIMPL-4650/AC1: no When clause | real | Source is one long Given with the outcome after a comma; no When keyword. |
| SIMPL-4650/AC2: no Then clause | real | Source has no Then keyword. |
| SIMPL-4650/AC2: no When clause | real | Given followed directly by outcome; no When keyword. |
| SIMPL-4650/AC3: no Then clause | real | Source has no Then keyword. |
| SIMPL-4650/AC3: no When clause | real | Given followed directly by outcome; no When keyword. |
| SIMPL-4650/AC4: no Then clause | real | Source has no Then keyword. |
| SIMPL-4650/AC4: no When clause | real | Given followed directly by outcome; no When keyword. |
| SIMPL-4650/AC5: no Then clause | real | Source has no Then keyword. |
| SIMPL-4650/AC5: no When clause | real | Given followed directly by outcome; no When keyword. |
| SIMPL-4650/AC6: no Then clause | real | Source has no Then keyword. |
| SIMPL-4650/AC6: no When clause | real | Given followed directly by outcome; no When keyword. |
| SIMPL-4652/AC1: no Then clause | real | No Then keyword in source. |
| SIMPL-4652/AC1: no When clause | real | Source criterion is 'Given ..., I should see ...' with no When keyword. |
| SIMPL-4652/AC2: no Then clause | real | No Then keyword in source. |
| SIMPL-4652/AC2: no When clause | real | No When keyword in source. |
| SIMPL-4652/AC3: no Then clause | real | No Then keyword in source. |
| SIMPL-4652/AC3: no When clause | real | No When keyword in source. |
| SIMPL-4652/AC4: no Then clause | real | No Then keyword in source. |
| SIMPL-4652/AC4: no When clause | real | No When keyword in source. |
| SIMPL-4653/AC1: no Then clause | real | No Then keyword in source item 1. |
| SIMPL-4653/AC1: no When clause | real | Source item 1 is a single 'Given ..., I should see' sentence. |
| SIMPL-4653/AC2: no Then clause | real | No Then keyword in source item 2. |
| SIMPL-4653/AC2: no When clause | real | Source item 2 is a single 'Given ..., I should be able' sentence. |
| SIMPL-4653/AC3: no Then clause | real | No Then keyword in source item 3. |
| SIMPL-4653/AC3: no When clause | real | Source item 3 is a single 'Given ..., the system should' sentence. |
| SIMPL-4655/AC1: no Then clause | real | No Then keyword in source item 1. |
| SIMPL-4655/AC1: no When clause | real | All five source items are single Given sentences with 'I should ...', no When keyword. |
| SIMPL-4655/AC2: no Then clause | real | No Then keyword in source item 2. |
| SIMPL-4655/AC2: no When clause | real | Single Given sentence, no When keyword. |
| SIMPL-4655/AC3: no Then clause | real | No Then keyword in source item 3. |
| SIMPL-4655/AC3: no When clause | real | Single Given sentence, no When keyword. |
| SIMPL-4655/AC4: no Then clause | real | No Then keyword in source item 4. |
| SIMPL-4655/AC4: no When clause | real | Single Given sentence, no When keyword. |
| SIMPL-4655/AC5: no Then clause | real | No Then keyword in source item 5. |
| SIMPL-4655/AC5: no When clause | real | Single Given sentence, no When keyword. |
| SIMPL-4690/AC1: no Then clause | real | Source has no Then keyword (', I should see a comment box'). |
| SIMPL-4690/AC2: no Then clause | real | Source has no Then keyword. |
| SIMPL-4690/AC2: no When clause | real | Given followed directly by outcome; no When keyword. |
| SIMPL-4690/AC3: no Then clause | real | Source has no Then keyword. |
| SIMPL-4690/AC3: no When clause | real | Given followed directly by outcome; no When keyword. |
| SIMPL-4690/AC4: no Then clause | real | Source has no Then keyword. |
| SIMPL-4690/AC4: no When clause | real | Given followed directly by outcome; no When keyword. |
| SIMPL-4690/AC5: no Then clause | real | Source has no Then keyword. |
| SIMPL-4690/AC5: no When clause | real | Given followed directly by outcome; no When keyword. |
| SIMPL-4697/AC1: no Then clause | real | No Then keyword in source. |
| SIMPL-4697/AC1: no When clause | real | Source criterion is 'Given ..., I should see ...' with no When keyword. |
| SIMPL-4697/AC2: no Then clause | real | No Then keyword in source. |
| SIMPL-4697/AC2: no When clause | real | No When keyword in source ('clicking the Reject button' is a participle). |
| SIMPL-4697/AC3: no Then clause | real | No Then keyword in source. |
| SIMPL-4697/AC3: no When clause | real | No When keyword in source. |
| SIMPL-4697/AC4: no Then clause | real | No Then keyword in source. |
| SIMPL-4697/AC4: no When clause | real | No When keyword in source. |
| SIMPL-4697/AC5: no Then clause | real | No Then keyword in source. |
| SIMPL-4697/AC5: no When clause | real | No When keyword in source. |
| SIMPL-4699/AC1: no Then clause | real | No Then keyword in source item 1. |
| SIMPL-4699/AC1: no When clause | real | Source item 1 is a single 'Given ..., I should see' sentence. |
| SIMPL-4699/AC2: no Then clause | real | No Then keyword in source item 2. |
| SIMPL-4699/AC2: no When clause | real | Source item 2 is a single 'Given ..., I should see' sentence. |
| SIMPL-4699/AC3: no Then clause | real | No Then keyword in source item 3. |
| SIMPL-4699/AC3: no When clause | real | Source item 3 is a single 'Given ..., ... should also display' sentence. |
| SIMPL-4746/AC1: no Then clause | real | Given/when/'the page should have', no Then keyword. |
| SIMPL-4746/AC2: no Then clause | real | Given/when/when/'should be displayed', no Then keyword (two When clauses captured faithfully). |
| SIMPL-4746/AC3: no Then clause | real | Given/when/'should provide an editing interface', no Then keyword. |
| SIMPL-4746/AC4: no Then clause | real | Given/when/'should provide a creation interface', no Then keyword. |
| SIMPL-4746/AC5: no Then clause | real | No Then keyword in source item 5. |
| SIMPL-4746/AC5: no When clause | real | Single Given sentence with 'each tab should display', no When keyword. |
| SIMPL-4747/AC1: no Then clause | real | Source has no Then keyword (', the page should provide'). |
| SIMPL-4747/AC2: no Then clause | real | Source has no Then keyword. |
| SIMPL-4747/AC3: no Then clause | real | Source has no Then keyword. |
| SIMPL-4747/AC4: no Then clause | real | Source has no Then keyword. |
| SIMPL-4747/AC5: no Then clause | real | Source has no Then keyword. |
| SIMPL-4747/AC6: no Then clause | real | Source has no Then keyword. |
| SIMPL-4747/AC7: no Then clause | real | Source has no Then keyword. |
| SIMPL-5115: names DELETE /mime-type/{id}, which is in no API entry file | real | Legacy path; current operation is DELETE /mimeTypes/{mimeTypeId} (deleteMimeType). |
| SIMPL-5115: names GET /mime-type, which is in no API entry file | real | Legacy path; current operation is GET /mimeTypes (getAllMimeTypes). |
| SIMPL-5115: names GET /mime-type/{id}, which is in no API entry file | real | Legacy path; current operation is GET /mimeTypes/{mimeTypeId} (getMimeType). |
| SIMPL-5115: names POST /mime-type, which is in no API entry file | real | Legacy path; current operation is POST /mimeTypes (createMimeType). |
| SIMPL-5115: names PUT /mime-type/{id}, which is in no API entry file | real | Legacy path; current operation is PUT /mimeTypes/{mimeTypeId} (updateMimeType). |
| SIMPL-5123: names POST /onboarding-request, which is in no API entry file | real | Legacy path; current equivalent is POST /onboardingRequests (tier1 v2, createOnboardingRequest). |
| SIMPL-5123/AC2: struck through in Jira, left out of the live count | real | Source item 2 is wrapped in -...- strikethrough in full; correctly marked struck. |
| SIMPL-5152: names PATCH /onboarding-request/{id}/comment, which is in no API entry file | real | Legacy path really named in the source; by meaning it maps to POST /onboardingRequests/{onboardingRequestId}/comments (method differs: PATCH vs POST). |
| SIMPL-5152/AC6: no Then clause | parser | Source has ', then:' followed by four '##' sub-items; script should split on 'then:' and use the sub-items as Then content (they are currently dropped and 'then:' stays in the When text). |
| SIMPL-5190: names POST /onboarding-request/{id}/document, which is in no API entry file | real | Legacy path; current equivalent is POST /onboardingRequests/{onboardingRequestId}/documents (requestAdditionalDocument). |
| SIMPL-5190/AC1: no Then clause | real | Source has Given and when, outcome 'I should receive', no Then keyword. |
| SIMPL-5190/AC2: no Then clause | real | No Then keyword in source. |
| SIMPL-5190/AC3: no Then clause | real | No Then keyword in source. |
| SIMPL-5190/AC4: no Then clause | real | No Then keyword in source. |
| SIMPL-5190/AC5: no Then clause | real | No Then keyword in source. |
| SIMPL-5190/AC6: no Then clause | real | No Then keyword in source. |
| SIMPL-5190/AC7: no Then clause | real | No Then keyword in source (two 'when' parts, outcome 'I should see'). |
| SIMPL-5190/AC8: no Then clause | real | No Then keyword in source. |
| SIMPL-5190/AC9: no Then clause | real | No Then keyword in source. |
| SIMPL-5193: names POST /onboarding-request/{id}/document, which is in no API entry file | real | Legacy path. By path it resembles POST /onboardingRequests/{id}/documents (requestAdditionalDocument, NOTARY only), but the applicant upload with mimeType/content matches PATCH /onboardingRequests/{id}/documents (uploadDocument). |
| SIMPL-5193/AC1: no Then clause | real | No Then keyword in source items 1 or 2. |
| SIMPL-5193/AC1: no When clause | real | Neither source item 1 ('Given ... onboarding request,') nor item 2 ('# I should be able to send a POST ...') has a When keyword. The AC itself merges two source # items, see extra. |
| SIMPL-5193/AC2: no Then clause | real | No Then keyword. |
| SIMPL-5193/AC2: no When clause | real | Source item is a single 'Given that I send ..., I should receive' sentence. |
| SIMPL-5193/AC3: no Then clause | real | No Then keyword. |
| SIMPL-5193/AC3: no When clause | real | Single 'Given ..., I should be able' sentence. |
| SIMPL-5193/AC4: no Then clause | real | No Then keyword. |
| SIMPL-5193/AC4: no When clause | real | Single 'Given ..., I should receive' sentence. |
| SIMPL-5193/AC5: no Then clause | real | No Then keyword. |
| SIMPL-5193/AC5: no When clause | real | Single 'Given ..., I should receive' sentence. |
| SIMPL-5193/AC6: no Then clause | real | No Then keyword. |
| SIMPL-5193/AC6: no When clause | real | Single 'Given ..., I should receive' sentence. |
| SIMPL-5193/AC7: no Then clause | real | No Then keyword. |
| SIMPL-5193/AC7: no When clause | real | Single 'Given ..., I should receive' sentence. |
| SIMPL-5193/AC8: no Then clause | real | Source has Given and when, outcome 'I should see', no Then keyword. |
| SIMPL-5193/AC9: no Then clause | real | No Then keyword. |
| SIMPL-5193/AC9: no When clause | real | Single 'Given ..., I should be able' sentence. |
| SIMPL-5193/AC10: no Then clause | real | No Then keyword. |
| SIMPL-5193/AC10: no When clause | real | Single 'Given ..., I should receive' sentence. |
| SIMPL-5236: names DELETE /onboarding-request/{id}, which is in no API entry file | real | Legacy path; maps to DELETE /onboardingRequests/{onboardingRequestId}. |
| SIMPL-5236: names GET /onboarding-request, which is in no API entry file | real | Legacy path; maps to GET /onboardingRequests (search). |
| SIMPL-5236: names GET /onboarding-request/{id}, which is in no API entry file | real | Legacy path; maps to GET /onboardingRequests/{onboardingRequestId}. |
| SIMPL-5236: names PATCH /onboarding-request/{id}, which is in no API entry file | real | Legacy path; maps to PATCH /onboardingRequests/{onboardingRequestId}. |
| SIMPL-5236: names POST /onboarding-request, which is in no API entry file | real | Legacy path; maps to POST /onboardingRequests (tier1 v2). |
| SIMPL-5504: names POST /onboarding-request/{id}/approve, which is in no API entry file | real | Legacy path really named in the source; maps by meaning to POST /onboardingRequests/{onboardingRequestId}/approve. |
| SIMPL-5504/AC1: no Then clause | real | Source has no Then keyword (', the response status code is 200 OK'). |
| SIMPL-5504/AC2: no Then clause | real | Source has no Then keyword. |
| SIMPL-5504/AC3: no Then clause | real | Source has no Then keyword. |
| SIMPL-5504/AC4: no Then clause | real | Source has no Then keyword. |
| SIMPL-5504/AC5: no Then clause | real | Source has no Then keyword. |
| SIMPL-5504/AC5: no When clause | real | Source is a Given plus two statements; no When keyword. |
| SIMPL-5505: names POST /onboarding-request/{id}/reject, which is in no API entry file | real | Legacy path; current equivalent is POST /onboardingRequests/{onboardingRequestId}/reject. |
| SIMPL-5505/AC1: no Then clause | real | Source has Given and when, outcome 'the response status code is 200 OK', no Then keyword. |
| SIMPL-5505/AC2: no Then clause | real | No Then keyword in source. |
| SIMPL-5505/AC2: no When clause | real | Source is 'Given ..., the rejection cause must be provided ... If ... missing ...', no When keyword. |
| SIMPL-5505/AC3: no Then clause | real | No Then keyword in source. |
| SIMPL-5505/AC4: no Then clause | real | No Then keyword in source. |
| SIMPL-5505/AC5: no Then clause | real | No Then keyword in source. |
| SIMPL-5505/AC6: no Then clause | real | No Then keyword in source. |
| SIMPL-5505/AC6: no When clause | real | Source is 'Given that the onboarding request is rejected, no further changes ...', no When keyword. |
| SIMPL-5693: names GET /onboarding-request, which is in no API entry file | real | Legacy path; maps to GET /onboardingRequests (search). |
| SIMPL-5693: names PATCH /onboarding-request/{id}, which is in no API entry file | real | Legacy path; maps to PATCH /onboardingRequests/{onboardingRequestId} (updateOnboardingRequest, expiration timeframe). |
| SIMPL-6248/AC1: heading without Given/When/Then clauses | real | Source item is plain prose, no keyword. |
| SIMPL-6248/AC2: heading without Given/When/Then clauses | real | Source item is plain prose, no keyword. |
| SIMPL-6248/AC3: heading without Given/When/Then clauses | real | Source item is plain prose, no keyword. |
| SIMPL-6248/AC4: heading without Given/When/Then clauses | real | Source item is plain prose, no keyword. |
| SIMPL-6248/AC5: heading without Given/When/Then clauses | real | Source item starts with 'If', no Given/When/Then keyword. |
| SIMPL-6270: names POST /onboarding-request/{id}/request-revision, which is in no API entry file | real | Legacy path; current operation is POST /onboardingRequests/{onboardingRequestId}/requestRevision. |
| SIMPL-6270/AC1: no Then clause | real | Outcome follows the when clause after a comma ('the response status code is 200 OK'), no Then keyword. |
| SIMPL-6270/AC2: no Then clause | real | No Then keyword; outcome joined to when by a comma. |
| SIMPL-6270/AC3: no Then clause | real | No Then keyword; outcome joined to when by a comma. |
| SIMPL-6270/AC4: no Then clause | real | No Then keyword; outcome joined to when by a comma. |
| SIMPL-6270/AC5: no Then clause | real | No Then keyword; outcome joined to when by a comma. |
| SIMPL-6273/AC1: heading without Given/When/Then clauses | real | Source item 1 is a plain declarative list item with no GWT keywords. The issue wording 'heading' is misleading: the AC has no heading, it is a list item (form says 'list item, no Given/When/Then'). |
| SIMPL-6273/AC2: heading without Given/When/Then clauses | real | Plain declarative list item, no GWT. Same misleading 'heading' wording. |
| SIMPL-6275: names POST /onboarding-request/{id}/submit, which is in no API entry file | real | Legacy path really named in the source; maps by meaning to POST /onboardingRequests/{onboardingRequestId}/submit. |
| SIMPL-6275/AC1: no Then clause | real | Source has no Then keyword. |
| SIMPL-6275/AC1: no When clause | real | Source is one Given with ', I should be able to send a POST'; no When keyword. |
| SIMPL-6275/AC2: no Then clause | real | Source has no Then keyword (', the response status code is 400'). |
| SIMPL-6275/AC3: no Then clause | real | Source has no Then keyword. |
| SIMPL-6275/AC4: no Then clause | real | Source has no Then keyword. |
| SIMPL-6275/AC4: no When clause | real | Given followed directly by 'any attempt ... should return'; no When keyword. |
| SIMPL-6275/AC5: no Then clause | real | Source has no Then keyword. |
| SIMPL-6275/AC6: no Then clause | real | Source has no Then keyword. |
| SIMPL-6275/AC7: no Then clause | real | Source has no Then keyword. |
| SIMPL-6283/AC1: no Then clause | real | Source has Given and when, outcome 'there should be a button', no Then keyword. |
| SIMPL-6283/AC2: no Then clause | real | No Then keyword in source. |
| SIMPL-6283/AC3: no Then clause | real | No Then keyword in source. |
| SIMPL-6283/AC3: no When clause | real | Source 'Given that I confirm the action ... the system should process', no When keyword. |
| SIMPL-6283/AC4: no Then clause | real | No Then keyword in source. |
| SIMPL-6283/AC4: no When clause | real | No When keyword in source. |
| SIMPL-6283/AC5: no Then clause | real | No Then keyword in source. |
| SIMPL-6283/AC5: no When clause | real | No When keyword in source. |
| SIMPL-6283/AC6: no Then clause | real | No Then keyword in source. |
| SIMPL-6283/AC6: no When clause | real | No When keyword in source. |
| SIMPL-6284/AC1: no Then clause | real | True of both source lines it contains (no Then keyword anywhere in the story), but AC1 is itself a wrong merge of two separate **Given** criteria; the script should emit one AC per **Given** line (see extra). |
| SIMPL-6284/AC2: no Then clause | real | None of the six merged source lines has a Then keyword; the merge itself is a parser error (see extra). |
| SIMPL-6284/AC2: no When clause | real | None of the six source lines merged into AC2 has a When; but AC2 is a wrong merge of six **Given** criteria and should be six ACs (see extra). |
| SIMPL-6364/AC6: no Then clause | real | Source 'WHEN I to call ... and receive a 403 Forbidden' has no Then keyword. |
| SIMPL-6620/AC1: heading without Given/When/Then clauses | parser | Item starts with 'When the state of the onboarding request changes ...'; record a When clause. Source has no Then keyword, so 'no Then clause' would remain. |
| SIMPL-8410: names GET /onboarding-template/{participantType}, which is in no API entry file | real | Legacy path; current equivalent is GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}. |
| SIMPL-8410: names PUT /onboarding-template/{participantType}, which is in no API entry file | real | Legacy path used for both create and update; current equivalents are POST /onboardingProcedureTemplates and PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}. |
| SIMPL-8410/AC1: no Then clause | real | No Then keyword in source. |
| SIMPL-8410/AC1: no When clause | real | Source 'Given ... I want to create ... and be able to ...', no When keyword. |
| SIMPL-8410/AC2: no Then clause | real | No Then keyword in source. |
| SIMPL-8410/AC2: no When clause | real | No When keyword in source. |
| SIMPL-8410/AC3: no Then clause | real | No Then keyword in source. |
| SIMPL-8410/AC3: no When clause | real | No When keyword in source. |
| SIMPL-8887/AC1: no Then clause | real | Source has no Then keyword ('when navigating ... I want to create ... and see'). |
| SIMPL-8887/AC2: no Then clause | real | Source has no Then keyword. |
| SIMPL-8887/AC3: no Then clause | real | Source has no Then keyword. |
| SIMPL-9745: names GET /onboardingTemplates/{participantTypeId}, which is in no API entry file | real | Legacy v0 path; maps to GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId} per note (3). |
| SIMPL-9745: names POST /onboardingProcedureTemplates/{onboardingProcedureTemplateId}, but the OpenAPI has that path with another method | real | Story note (2) says update uses POST on that path; OpenAPI has PUT. |
| SIMPL-9745: names POST /onboardingTemplates/{participantTypeId}, which is in no API entry file | real | Legacy v0 path; maps to POST /onboardingProcedureTemplates per note (1). |
| SIMPL-9745: names PUT /onboardingTemplates/participantTypeId, which is in no API entry file | real | Legacy v0 path (also missing braces in source); maps to PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}. |
| SIMPL-10115/AC1: heading without Given/When/Then clauses | real | Source items are bold-wrapped plain statements, no GWT keywords. Issue wording 'heading' is misleading (these are list items). |
| SIMPL-10115/AC2: heading without Given/When/Then clauses | real | Plain declarative bold list item, no GWT. |
| SIMPL-10115/AC3: heading without Given/When/Then clauses | real | Plain declarative bold list item, no GWT. |
| SIMPL-10115/AC4: heading without Given/When/Then clauses | real | Plain 'If ..., the system logs ...' list item, no GWT. |
| SIMPL-10510/AC6: no Then clause | real | Source 'WHEN I to call ... and receive a 403 Forbidden' has no Then keyword. |
| SIMPL-20516/AC2: no When clause | real | Source item 2 is 'GIVEN ... **And** I click on the item ... **Then** ...'; the action is under And, there is no When keyword. |
| SIMPL-20519: names /onboardingProcedureTemplates/{onboardingProcedureTemplateID}_ without a method; 3 operations have that path, all linked | parser | Source says 'PUT _/onboardingProcedureTemplates/\{onboardingProcedureTemplateID}_'; script should strip italic '_' and '\{' markup before matching, find PUT, and link only PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} (not GET/DELETE). |
| SIMPL-20519: names /onboardingProcedureTemplates_ without a method; 2 operations have that path, all linked | parser | Source says '_POST /onboardingProcedureTemplates_'; script should strip the italic '_' markers, find POST, and link only POST /onboardingProcedureTemplates (not GET). |
| SIMPL-20623/AC5: no Then clause | real | Source item 5 goes GIVEN/And/When/And/And with no Then line ('And after the evaluation, the outcome of the rule is ERROR'). |
| SIMPL-20636: names /v1/user/onboardingData, which matches /user/onboardingData after removing a server base path | real | Source really uses the /v1 prefix; the stripped match to GET /user/onboardingData is correct. |
| SIMPL-21602: names /v2/onboardingRequests, which matches /onboardingRequests after removing a server base path | real | Source writes 'POST v2/onboardingRequests' (no leading slash); match to createOnboardingRequest in onboarding-tier1-v2.yaml is correct, though the full server base is /tier1/v2, not /v2. |
| SIMPL-21608: names /tier1/v2/onboardingRequests, which matches /onboardingRequests after removing a server base path | real | Source says 'POST tier1/v2/onboardingRequests'; match to the tier1 v2 POST /onboardingRequests is correct. |
| SIMPL-21608: names /v1/user/onboardingData, which matches /user/onboardingData after removing a server base path | real | Source says 'GET v1/user/onboardingData'; match to GET /user/onboardingData is correct. |
| SIMPL-22405: names PATCH /onboardingRequests/{onboardingRequestId}/expirationTimeframe, which is in no API entry file | real | Story names it as the previous endpoint being consolidated into PATCH /onboardingRequests/{onboardingRequestId}; absence is expected. |
| SIMPL-22677: names /v2/onboardingRequests, which matches /onboardingRequests after removing a server base path | real | Same as SIMPL-21602; match to createOnboardingRequest is correct. |
| SIMPL-22684: names /tier1/v2/onboardingRequests, which matches /onboardingRequests after removing a server base path | real | Source says 'POST tier1/v2/onboardingRequests'; match is correct. |
| SIMPL-22686: names /v2/onboardingRequests, which matches /onboardingRequests after removing a server base path | real | Source writes 'POST v2/onboardingRequests'; matches createOnboardingRequest, served under /tier1/v2 (source omits tier1). |
| SIMPL-22686: names GET /onboardingRequest/{onboardingRequestsId}, which is in no API entry file | real | Tester note uses singular /onboardingRequest (typo); current equivalent is GET /onboardingRequests/{onboardingRequestId}. |
| SIMPL-22924: names /v2/onboardingRequests, which matches /onboardingRequests after removing a server base path | real | Source writes 'POST v2/onboardingRequests'; this is createOnboardingRequest in onboarding-tier1-v2.yaml (served under /tier1/v2). Match is correct. |
| SIMPL-23307: names /v2/onboardingRequests, which matches /onboardingRequests after removing a server base path | real | Source writes 'POST v2/onboardingRequests'; correct match to createOnboardingRequest (tier1 v2). |
| SIMPL-24271: names /v1/user/onboardingData, which matches /user/onboardingData after removing a server base path | real | Source writes 'GET v1/user/onboardingData'; matches getUserOnboardingData under /v1. |
| SIMPL-24286: names /v2/onboardingRequests, which matches /onboardingRequests after removing a server base path | real | Source writes '(POST v2/onboardingRequests)'; correct match to createOnboardingRequest (tier1 v2). |
| SIMPL-24286: names GET /onboardingTemplates, which is in no API entry file | real | Source literally names GET /onboardingTemplates; the closest current operation is GET /onboardingProcedureTemplates (operationId getOnboardingTemplates). |
| SIMPL-24290: names /v1/onboardingProcedureTemplates, which matches /onboardingProcedureTemplates after removing a server base path | real | Source writes 'GET v1/onboardingProcedureTemplates'; match to getOnboardingTemplates is correct. |
| SIMPL-31018: names /v1/onboardingRequests/{onboardingRequestId}, which matches /onboardingRequests/{} after removing a server base path | real | Source writes 'DELETE v1/onboardingRequests/{onboardingRequestId}'; matches deleteOnboardingRequest under /v1. |
| SIMPL-31459: names /tier1/v2/onboardingRequests, which matches /onboardingRequests after removing a server base path | real | Source says 'POST /tier1/v2/onboardingRequests'; match is correct. |
| SIMPL-31472: names GET /tier1/onboardingRequests/{onboardingRequestId}, which is in no API entry file | real | /tier1 only serves the v2 tier1 operations (POST /onboardingRequests, GET and DELETE /user); GET /onboardingRequests/{onboardingRequestId} is served under /v1. |
| SIMPL-31473: names /v1/onboardingRequests, which matches /onboardingRequests after removing a server base path | real | Source writes 'GET /v1/onboardingRequests'; correct match to search in onboarding-v1.yaml. |
| SIMPL-31514: names /v1/onboardingRequests/{onboardingRequestId}, which matches /onboardingRequests/{} after removing a server base path | real | Source says 'DELETE v1/onboardingRequests/{onboardingRequestId}'; match to DELETE /onboardingRequests/{onboardingRequestId} is correct. |
| SIMPL-31515: names /v1/onboardingRequests/{onboardingRequestId}, which matches /onboardingRequests/{} after removing a server base path | real | Source writes 'DELETE v1/onboardingRequests/{onboardingRequestId}'; matches deleteOnboardingRequest under /v1. |
| bp3a5-applicant-agrees-applicable-monetisation-model.md: no detailed requirements found | real | Source says "None published at the time of capture." Nothing to change. |
| bp3a6-governance-authority-triggers-monetisation-lifecycle.md: no detailed requirements found | real | Source says "None published at the time of capture." Nothing to change. |

### Not in the issue list

Differences found while checking the sources. The script raised no issue for these.

| Story | AC | Kind | Difference |
|---|---|---|---|
| SIMPL-246 | SIMPL-246/AC3 | missing | Footnote '(1) As of 30/06/2025 The T2IAA_M role can access only the pages to manage onboarding procedures ...' referenced by AC3 is not attached to any AC (only its path is captured as a ref). |
| SIMPL-259 | SIMPL-259/AC2 | merged | Source numbered item 3 'An applicant dataspace participant user login is rejected.' is merged into AC2 as OTHER, with the '# ' marker left in; it should be AC3. |
| SIMPL-264 | story | other | Where the source has no Then keyword, the expected outcome stays inside the When (or Given) text, e.g. SIMPL-264, 259, 273, 277, 4650, 4690, 4747, 5504, 6275, 8887; text is intact, only clause boundaries are missing. |
| SIMPL-278 | SIMPL-278/AC3 | merged | Source has 6 **Given** criteria, inventory has 4. AC3 = source criteria 3 (confirm approval) + 4 (Reject prompt). |
| SIMPL-278 | SIMPL-278/AC4 | merged | AC4 = source criteria 5 (confirm rejection) + 6 (feedback after approve or reject). |
| SIMPL-2815 | SIMPL-2815/AC1 | split | Source has 5 criteria, inventory 22: '##' field list of item 1 split into AC2-AC9 and constraint list of item 2 into AC11-AC19; AC1 and AC10 keep only the lead-in sentence ending with ':'. |
| SIMPL-3910 | story | split | Source has 6 numbered items, inventory has 30 ACs. AC2-AC9 belong to AC1 (field list); AC11-AC26 belong to AC10 (field validations, nested password rules). Real criteria: AC1, AC10, AC27, AC28, AC29, AC30. |
| SIMPL-3910 | SIMPL-3910/AC25 | changed | Special-character list lost the literal asterisk: source '(){*}+,' (Jira escape for '*') became '()+,'. |
| SIMPL-4637 | SIMPL-4637/AC1 | missing | The six ## sub-items of source item 1 (participant type; status with values 'in progress', 'approved', 'rejected'; CSR link; Dataspace Authority username; last update date; list of additional documents) are dropped entirely: not split into ACs and not kept in clauses or OTHER. AC1 ends at 'the following information:'. |
| SIMPL-4637 | story | other | user_story 'i want' keeps only 'see the content and the status of my onboarding request.'; the bullet list of information and the paragraph '**Then** I can submit a rich text comment ...' that follow in the I want block are dropped. |
| SIMPL-5152 | SIMPL-5152/AC6 | missing | The four '##' sub-items (timestamp = current timestamp, author = username of sender, content = request body, comment visible newest first) are dropped completely. |
| SIMPL-5193 | SIMPL-5193/AC1 | merged | Source has 11 # items; items 1 ('Given ... onboarding request,') and 2 ('I should be able to send a POST request ...') are merged into AC1, with item 2 kept in OTHER including a literal '# ' prefix. Merging may be semantically right (item 1 ends with a comma), but inventory AC2..AC10 are source items 3..11, so numbering is shifted by one. |
| SIMPL-5693 | story | other | Story ACs 1 to 5 are verbatim copies of SIMPL-5236 AC2, AC5, AC6, AC7, AC8; none mentions the expiration timeframe. Also user_story 'i want' dropped the source sentence 'This action is performed via the CRUD interface realized in the SIMPL-5236' (the ref to SIMPL-5236 is still captured). |
| SIMPL-6283 | SIMPL-6283/AC2 | changed | Bold markers kept around "Request Revision" (*"Request Revision"*) in AC2 and AC3 Given clauses. |
| SIMPL-6284 | SIMPL-6284/AC1 | merged | Source has 8 separate **Given** lines (one criterion each). AC1 merges lines 1 ('... there should be a button Submit') and 2 ('Given the presence of the Submit button, when I click ...'). |
| SIMPL-6284 | SIMPL-6284/AC2 | merged | AC2 merges source lines 3 to 8 (six criteria: confirm and status change; feedback; disabled Submit without mandatory documents; expiration date shown; disabled Submit when not IN PROGRESS; disabled comment/document sections). Should be six ACs. |
| SIMPL-7923 | SIMPL-7923/AC1 | changed | Then text keeps stray markup: 'a message is displayed * *saying that "No rules have been created". **'. |
| SIMPL-7923 | SIMPL-7923/AC2 | changed | Then text keeps trailing '**'. |
| SIMPL-7923 | SIMPL-7923/AC8 | changed | Then text keeps trailing '{}' markup. |
| SIMPL-7923 | story | other | user_story has no 'so that': the source 'So that' line is not bold and was not recognised; text 'I can define the parameters supporting the automatic validation ...' is lost. |
| SIMPL-7928 | SIMPL-7928/AC5 | other | Story-level line 'See the linked [API DEFINITION] task ...' attached to AC5 as OTHER. |
| SIMPL-7929 | SIMPL-7929/AC1 | changed | Leftover markup: Given of AC1 and AC3 reads 'with the* _Tier2 ...'; Then of AC4, AC5 and AC6 ends with a stray '*'. |
| SIMPL-7929 | SIMPL-7929/AC6 | other | Trailing story note 'See the linked [API DEFINITION] task ...' attached to AC6 as OTHER; it applies to all ACs. |
| SIMPL-8227 | SIMPL-8227/AC2 | changed | Bold markup residue: Then text ends with stray '*' ('...to the template*'). |
| SIMPL-8227 | SIMPL-8227/AC3 | changed | Bold markup residue in Given ('navigating to the* *Identity Attributes tab* *of an onboarding template') and Then (trailing '*'). |
| SIMPL-8227 | SIMPL-8227/AC4 | changed | Bold markup residue in Given, When ('select one or more attributes and* I *click the add button*') and Then (trailing '*'). |
| SIMPL-8227 | SIMPL-8227/AC5 | changed | Bold markup residue in Given ('the* *Identity Attributes tab* *of', 'list*  *of', trailing '*') and Then (trailing '*'). |
| SIMPL-8228 | SIMPL-8228/AC1 | changed | Closing '**' bold markup left at the end of the Then text in AC1, AC2, AC3, AC4, AC6 and AC7. |
| SIMPL-8499 | SIMPL-8499/AC3 | changed | When keeps '()' and '{}{}' markup ('with all the required parameters ()(including at least two child rules){}{}'); Then keeps '{}{}'. |
| SIMPL-8499 | SIMPL-8499/AC6 | changed | Then keeps trailing '{}' markup. |
| SIMPL-8499 | SIMPL-8499/AC7 | other | OTHER holds the trailing story note 'APIs for onboarding validation rules are defined in SIMPL-10756', which follows the list after a blank line and is not part of AC7. |
| SIMPL-9745 | SIMPL-9745/AC1 | changed | Then of AC1 and AC2 ends with stray '*' ('(1)*', '(2)*'). |
| SIMPL-9745 | SIMPL-9745/AC3 | other | OpenAPI link and 'Notes after API refactoring' with footnotes (1), (2), (3) attached to AC3 as OTHER; footnotes (1) and (2) belong to AC1 and AC2. |
| SIMPL-10115 | SIMPL-10115/AC1 | changed | Bold markup residue inside text: 'onboarding requests that are* *in the REJECTED state and where* *no state changes'. Words intact. |
| SIMPL-13256 | SIMPL-13256/AC1 | changed | Then keeps '{_}' italic markup around the example message (same in AC2). |
| SIMPL-15909 | SIMPL-15909/AC1 | missing | The '-' bullet list after Then (Email, Password, Password confirmation, First Name, Last Name) is dropped; Then ends with 'I should see input fields for:'. |
| SIMPL-15909 | SIMPL-15909/AC2 | missing | The '-' constraint list after Then (email length <= 255, password 10 to 64 chars, upper/lower/special, not containing username, not equal to email, confirmation, name lengths <= 64) is dropped; Then ends with 'must satisfy these constraints:'. |
| SIMPL-18603 | SIMPL-18603/AC1 | missing | The eight '##' field sub-items (incl. participant type combo box values) are dropped entirely (not split as in SIMPL-2815); Then ends with 'I should see input fields for:'. |
| SIMPL-18603 | SIMPL-18603/AC2 | missing | All '##', '###' and '####' sub-items (length limits, password rules incl. 4-character substring rule and special character set, and '#### Password confirmation: required, must match the password') are dropped. |
| SIMPL-19832 | SIMPL-19832/AC2 | other | Both mail content proposals (IN REVIEW and AUTOMATICALLY APPROVED) plus '---' are attached to AC2 as OTHER; the IN REVIEW one belongs to AC1, and the 'Mail content proposal (...)' headings are lost, so the mapping is not visible. |
| SIMPL-19833 | SIMPL-19833/AC6 | other | Both mail content proposals (for AC1-AC5 and for AC6) attached to AC6 as OTHER. |
| SIMPL-20250 | SIMPL-20250/AC9 | other | Footnote (1), referenced by AC1-AC4 and AC8, is attached only to AC9. In AC4 the '+...+' underline markup (meaning 'new for the eIDAS rule') is kept raw in OTHER lines. |
| SIMPL-20251 | SIMPL-20251/AC1 | changed | Request body field list (personType ... active) placed in OTHER after the Then/And clauses; in source it continues the clause 'And the request body contains ...' before Then. |
| SIMPL-20251 | SIMPL-20251/AC7 | other | Footnote (1) attached to AC7 as OTHER; it is referenced by AC1, AC6 and AC7. |
| SIMPL-20516 | SIMPL-20516/AC2 | changed | Then is cut at 'I see a document template creation form that contains'; the four continuation lines listing the form fields (Document Name, Document Description, Mandatory toggle, Document Type) are part of that Then but were put in OTHER. |
| SIMPL-20516 | SIMPL-20516/AC5 | other | OTHER holds footnote '(1) By default, this feature is disabled ...', which annotates AC1, AC4 and AC5 (story level), not AC5 only. |
| SIMPL-20517 | SIMPL-20517/AC1 | merged | Footnote '(1) At the moment, only UPLOAD ... and EIDAS_REMOTE_FETCH ... are allowed as document types ...' was attached to AC1 as OTHER. It is the footnote to the user story 'So that ... (1)', not part of the criterion. |
| SIMPL-20519 | SIMPL-20519/AC6 | other | Footnote (1), referenced by all ACs via '^(1)^', is attached only to AC6; '^(1)^', '_..._' and '\{' markup kept in clause text of AC1-AC5. |
| SIMPL-20532 | SIMPL-20532/AC7 | changed | Stray '**' kept at end of And clause ('invalid value **'); footnote ^(1)^ attached to AC7 though referenced by AC1, AC3, AC4. |
| SIMPL-20623 | story | other | Correct behaviour worth keeping: the two numbered 'High Level Examples' before the Acceptance Criteria heading were not taken as ACs. |
| SIMPL-20637 | SIMPL-20637/AC1 | changed | Attribute list (eIDAS URI, friendly name, human readable name, personType, category) in OTHER instead of continuing 'And each item in the list contains'. |
| SIMPL-20637 | SIMPL-20637/AC5 | other | Footnote (1) attached to AC5; referenced by AC1, AC4 and AC5. |
| SIMPL-21602 | SIMPL-21602/AC5 | other | SIMPL-22677 source item 1 declares it deprecates AC5 of SIMPL-21602 (one request per applicant, 409); AC5 is still live in the inventory. |
| SIMPL-21608 | SIMPL-21608/AC7 | other | Footnote (1) (referenced by AC1) and the 'NOTE FOR TESTERS' paragraph are attached to AC7 as OTHER. |
| SIMPL-22405 | SIMPL-22405/AC1 | changed | Field list (expirationTimeframe, expirationTimeframeTimeUnit, credentialId) in OTHER instead of continuing 'And the request contains a JSON body at least one of the fields'; same for credentialId in AC2. |
| SIMPL-22677 | SIMPL-22677/AC2 | split | Source item 1 is '# [DEPRECATES AC5 of SIMPL-21602 and AC3 of SIMPL-22686]\' followed by **Given** lines. The parser labelled this first item AC2 (explicit=false, no heading) and dropped the '[DEPRECATES ...]' text; the second source item got AC1. Labels are swapped against source order: AC2 = source item 1 (201 created), AC1 = source item 2 (409 conflict). |
| SIMPL-22677 | SIMPL-22677/AC2 | changed | Lost text '[DEPRECATES AC5 of SIMPL-21602 and AC3 of SIMPL-22686]'; this deprecation of another story's AC is not recorded anywhere in the AC. |
| SIMPL-22684 | SIMPL-22684/AC9 | split | Source item 1 ('[DEPRECATES AC1, AC2 of SIMPL-21608 ...]' then '**Given**') is inventoried as AC9 (explicit=False) and source items 2-9 become AC1-AC8, so all ids are shifted by one versus the source. The deprecation note text is lost. |
| SIMPL-22684 | SIMPL-22684/AC8 | other | Footnote (1), which belongs to source item 1 (inventory AC9), is attached to AC8 as OTHER. |
| SIMPL-22686 | SIMPL-22686/AC6 | other | Footnote (1) (tester note, GET /onboardingRequest/{onboardingRequestsId}) attached to AC6; it belongs to AC1. |
| SIMPL-22924 | story | other | user_story 'as a' was taken from the description sentence '**As a** result, a user will only have to input ...'; the real role 'user responsible for onboarding an applicant dataspace participant ... willing to create their onboarding request after an eIDAS login' is lost. |
| SIMPL-22924 | SIMPL-22924/AC1 | changed | Each AC starts with a numbered marker line '# [DEPRECATES ACx of SIMPL-21602]' followed by **Given**. AC1's own marker '[DEPRECATES AC1, AC2 of SIMPL-21602]' is lost; AC1 OTHER instead holds AC2's marker '[DEPRECATES AC3 ...]' and AC2 OTHER holds AC3's marker '[DEPRECATES AC4 ...]'. Items not recognised as numbered (explicit=false). |
| SIMPL-22924 | SIMPL-22924/AC3 | other | OTHER holds footnote '(1) They can be deprecated from the API and later on removed.', which annotates AC1 ('fields ... are not considered (1)'), not AC3. |
| SIMPL-23296 | SIMPL-23296/AC1 | split | The lines after 'And the response contains\' (my first name, my last name, my email, my roles, the authentication provider (EIDAS or SIMPL_AUTH) ...) are the continuation of that And clause but were put into OTHER; they should be appended to the And clause. |
| SIMPL-24176 | SIMPL-24176/AC1 | merged | Story-level trailing paragraph '**OpenAPI definition update:** [link]' was attached to AC1 as OTHER; it is not part of the criterion (also keeps raw '**' markup). |
| SIMPL-24262 | SIMPL-24262/AC1 | missing | '[DEPRECATES AC3 of SIMPL-11766]' line before the criterion is lost (only kept as story ref). The two When clauses are faithful to the source. |
| SIMPL-24263 | SIMPL-24263/AC1 | split | Numbered items that start with '[DEPRECATES ...]' are not recognised as items (explicit=False). AC1 lost its heading '[DEPRECATES AC2 OF SIMPL-11767]' and holds the next item's heading '# [DEPRECATES AC4 OF SIMPL-11767]' as OTHER. |
| SIMPL-24263 | story | missing | Third numbered item '[DOCUMENTATION] The OpenAPI endpoint documentation and error codes ... updated' is not its own AC; it sits as OTHER in AC2. |
| SIMPL-24263 | SIMPL-24263/AC2 | changed | Stray '**' at end of the Given and first And clause in AC1 and AC2. |
| SIMPL-24268 | story | other | UI paths 'onboarding/administration' and 'onboarding/administration/{onboardingRequestId}' (no leading slash) were not captured in refs.paths, unlike other UI paths such as /onboarding/application/create-onboarding-request in SIMPL-31308. |
| SIMPL-24269 | SIMPL-24269/AC2 | split | Source item 1 ('[DEPRECATES the "temporary credentials" part of AC2 of SIMPL-10115]' then '**Given**') is inventoried as AC2 (explicit=False) and source item 2 as AC1, so ids are swapped versus the source; deprecation note text lost. |
| SIMPL-24269 | SIMPL-24269/AC1 | other | Footnote defining 'pending' (marked * in both criteria) is attached only to AC1. |
| SIMPL-31476 | story | other | UI path 'onboarding/onboarding-requests/{onboardingRequestId}' (no leading slash) was not captured in refs.paths. |
| SIMPL-31516 | SIMPL-31516/AC4 | other | OTHER holds footnote '(1) Note: after the upgrade of the new logging library ...', which annotates all four ACs. |
| SIMPL-32181 | story | other | Correct behaviour worth keeping: the three numbered 'Given that' context items in the description (before Acceptance Criteria) were not taken as ACs. |

Patterns worth a fix in the script:

- **Nested sub-items.** Sometimes they become their own ACs (SIMPL-2815, SIMPL-3910). Sometimes they are dropped (SIMPL-4637/AC1, SIMPL-5152/AC6, SIMPL-15909/AC1 and AC2, SIMPL-18603/AC1 and AC2). Keep them with their parent in both cases.
- **Numbered items that start with `[DEPRECATES ...]`** and continue on the next line with `**Given**`. The item text is lost or moves to the wrong AC, and the AC numbers shift (SIMPL-22684, SIMPL-22677, SIMPL-24269, SIMPL-24263, SIMPL-22924, SIMPL-24262). Keep the bracket text with its own item and number from the `#` markers.
- **Several `**Given**` lines in one story without Then** get merged (SIMPL-278, SIMPL-6284, SIMPL-5193 items 1 and 2, SIMPL-259 item 3). When a story has no `#` numbering, each line starting with Given is a new criterion.
- **Footnotes and trailing story notes** go to the OTHER of the last AC (SIMPL-9745, 19832, 19833, 20250, 20251, 20516, 20517, 20519, 20532, 20637, 21608, 22684, 22686, 22924, 24176, 31516, 7928, 7929, 8499). Keep them as story-level notes, and link each `(n)` marker to its note.
- **Continuation lines** after a clause ending in "contains" or ":" go to OTHER, not to the clause (SIMPL-20251, 20516, 20637, 22405, 23296).
- **Markup residue** stays in clause text: `**`, `*`, `{}`, `{_}`, `()`, `^(1)^`, `+...+` (SIMPL-6283, 7923, 7929, 8227, 8228, 8499, 9745, 10115, 13256, 20519, 20532, 24263). Literal characters are lost: `{*}` was dropped instead of kept as `*` in SIMPL-3910/AC25.
- **User story fields.** A non-bold "So that" is not read (SIMPL-7923). A description sentence "**As a** result" was read as the role (SIMPL-22924). The "I want" field is cut short (SIMPL-4637, SIMPL-5693).
- **UI paths without a leading slash** are not collected in refs (SIMPL-24268, SIMPL-31476).

Facts noticed along the way (not parser errors): SIMPL-22677 says it deprecates SIMPL-21602/AC5, and SIMPL-21602/AC5 is live in the inventory. The ACs of SIMPL-5693 are word-for-word the same as SIMPL-5236 AC2, AC5, AC6, AC7 and AC8.

## Spot check

Ten stories, drawn at random. For each one I compared the criteria in `inventory.json` with the source, clause by clause.

| Story | Result |
|---|---|
| SIMPL-18329 | OK. 1 AC, with Given, When, And and Then as in the source. |
| SIMPL-31016 | OK. 1 AC, with Given, And, When and Then as in the source. |
| SIMPL-22924 | Clauses OK, but the bracket lines have moved. AC1 has lost its own marker "[DEPRECATES AC1, AC2 of SIMPL-21602]". Its OTHER holds AC2's marker ("[DEPRECATES AC3 ...]"), and AC2's OTHER holds AC3's marker. Footnote "(1) They can be deprecated ..." sits in AC3, but it belongs to AC1. The ACs are marked derived, though the source numbers them with `#`. |
| SIMPL-7924 | OK. 4 ACs, each with Given, When and Then as in the source. |
| SIMPL-276 | OK. 4 ACs with Given and When. The source has no Then, so the 4 issues are real. |
| SIMPL-23304 | OK. 4 ACs, each with Given, (And,) When and Then as in the source. |
| SIMPL-18235 | OK. 5 ACs, each with Given, When, And and Then as in the source. |
| SIMPL-12206 | OK. 3 ACs, each with Given, When and Then as in the source. |
| SIMPL-20517 | Clauses OK. The user story footnote "(1) At the moment, only UPLOAD ... and EIDAS_REMOTE_FETCH ..." is attached to AC1 as OTHER, but it is not part of the criterion. |
| SIMPL-256 | Text OK. 2 ACs as in the source. The issues call them "heading without Given/When/Then", but they are `-` list items. |

Result: 8 of 10 stories match the source word for word. Two (SIMPL-22924 and SIMPL-20517) have text attached to the wrong AC. In no story was a criterion missing, split wrongly or merged, and no clause had changed words.


## Coverage from the links

`links.json` holds 520 links: 195 named, 325 inferred. Of these, 367 point to operations and 153 to requirements.

### Criteria with no operation and no requirement (211 of 608 live)

- SIMPL-246: AC1, AC2, AC3
- SIMPL-255: AC1, AC2, AC3
- SIMPL-259: AC1, AC2
- SIMPL-260: AC1, AC2
- SIMPL-271: AC1, AC2, AC3
- SIMPL-272: AC1, AC2, AC3
- SIMPL-274: AC1
- SIMPL-275: AC1
- SIMPL-276: AC1
- SIMPL-1148: AC2, AC3
- SIMPL-2815: AC1, AC2, AC3, AC4, AC5, AC6, AC7, AC8, AC9, AC10, AC11, AC12, AC13, AC14, AC15, AC16, AC17, AC18, AC19, AC21, AC22
- SIMPL-3910: AC2, AC3, AC4, AC5, AC6, AC7, AC8, AC9, AC10, AC11, AC12, AC13, AC14, AC15, AC16, AC17, AC18, AC19, AC20, AC21, AC22, AC23, AC24, AC25, AC26, AC28, AC30
- SIMPL-4649: AC2, AC4
- SIMPL-4650: AC2, AC3
- SIMPL-4653: AC1
- SIMPL-4655: AC1, AC2, AC4, AC5
- SIMPL-4690: AC1, AC2, AC4, AC5
- SIMPL-4699: AC3
- SIMPL-4746: AC5
- SIMPL-4747: AC1, AC2, AC3, AC4, AC7
- SIMPL-5236: AC7, AC8
- SIMPL-5504: AC5
- SIMPL-5505: AC6
- SIMPL-5693: AC4, AC5
- SIMPL-5698: AC1, AC2, AC3, AC4, AC5
- SIMPL-6248: AC1, AC4, AC5
- SIMPL-6273: AC2
- SIMPL-6283: AC2, AC4, AC5
- SIMPL-7923: AC1, AC3, AC4, AC5, AC7
- SIMPL-8226: AC2, AC3
- SIMPL-8227: AC2, AC3
- SIMPL-8500: AC2, AC3, AC4, AC5, AC6, AC7, AC8, AC9, AC10, AC11, AC12
- SIMPL-8887: AC1, AC2, AC3
- SIMPL-9746: AC1, AC2
- SIMPL-10115: AC1, AC2, AC3, AC4
- SIMPL-10511: AC3, AC4, AC5, AC7
- SIMPL-12206: AC1, AC3
- SIMPL-13256: AC2, AC3
- SIMPL-13257: AC2
- SIMPL-15909: AC1, AC2, AC3
- SIMPL-18234: AC1, AC3, AC5
- SIMPL-18603: AC1, AC2, AC4, AC5
- SIMPL-18671: AC1, AC2, AC3, AC4
- SIMPL-18911: AC1
- SIMPL-20243: AC1, AC2
- SIMPL-20250: AC1, AC2, AC3, AC5, AC6, AC8, AC9
- SIMPL-20251: AC7
- SIMPL-20516: AC1, AC2, AC3, AC4, AC5
- SIMPL-20517: AC1
- SIMPL-20519: AC6
- SIMPL-20637: AC5
- SIMPL-21608: AC1, AC2, AC4, AC5
- SIMPL-22676: AC1, AC4, AC5
- SIMPL-22684: AC9, AC1, AC2, AC3, AC4, AC5, AC6, AC8
- SIMPL-23302: AC1
- SIMPL-23304: AC2, AC3, AC4
- SIMPL-24269: AC2, AC1
- SIMPL-24286: AC1
- SIMPL-31018: AC1, AC2, AC3, AC5
- SIMPL-31019: AC1, AC2, AC3, AC4, AC6
- SIMPL-32181: AC2, AC3

### Operations with no criterion (7 of 46)

- `onboarding-be:GET /info/version`
- `onboarding-be:GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}`
- `onboarding-be:PATCH /onboardingStatus/{onboardingStatusId}`
- `onboarding-be:GET /participantTypes`
- `onboarding-be:GET /onboardingStatus`
- `onboarding-be:DELETE /onboardingRequests/{onboardingRequestId}/documents/{documentId}`
- `onboarding-be:GET /mimeTypes/supported`

### Requirements with no criterion (14 of 28)

- BP03A.02: Monetisation model agreement
- BP03A.04: Trigger monetisation lifecycle
- BP03A.06: Agent deployment
- BP03A.07: Generate public/private keypair
- BP03A.08: Create & sign security credentials
- BP03A.10: Store & install security credentials
- BP03A.11: Notification of successful onboarding
- BP3A.4.1: Credential creation
- BP3A.4.2: Create credential request
- BP3A.4.3: Credentials installation and review - services
- BP3A.4.4: Credential request - tracking by participant
- BP3A.4.5: Credentials installation and review - status and information
- BP3A.4.6: Credential request - notification of completion
- BP3A.4.7: Credentials installation and review - identity attributes check

## Vocabulary

The ids are story keys. They show where a term appears; the lists are not exhaustive for the very common terms.

### Actors and roles

| Term | Where |
|---|---|
| dataspace governance authority user (also "Dataspace Governance Authority", "Governance Authority", "GA", "governance authority user", "governance authority representative") | most UI and API stories, e.g. SIMPL-246, 278, 5114, 5504, 6270, 18234, 18329, 19832, 8887, 9745 |
| NOTARY role (also "Notary", "notary") | SIMPL-264, 271 to 278, 1148, 4649, 5152, 5236, 5504, 5505, 6270, 6283, 6362, 8226, 10611, 13256, 13257, 19832, 24267, 24268, 31016, 31019, 31472, 31514, 32181 |
| Tier 2 authorization operator (also "Tier2 authorization operator", "Tier 2 authorisation operator") | SIMPL-1152, 4649, 4650, 4655, 5152, 5236, 5693, 6362, 31016, 31514 |
| T2IAA_M role | SIMPL-246, 255, 4746, 4747, 5114, 5115, 5691, 6364, 7923, 7928, 8227, 8410, 8499, 8500, 8887, 9745, 9746, 10510, 10511, 18234, 18235, 18911, 20250, 20251, 20516, 20517, 20519, 20532, 20637, 24176, 24262, 24263 |
| Tier 2 authorization manager (also "Tier 2 Authorisation Manager") | SIMPL-5114, 5115, 7923, 7928, 8410, 9745, 10511, 18235, 24176, 24290 |
| dataspace governance user without the T2IAA_M role | SIMPL-6364, 10510 |
| approving authority user | SIMPL-264, 266 |
| APPLICANT role (also "Applicant", "applicant user") | SIMPL-4637, 4650, 4690, 5698, 6273, 6275, 6284, 7924, 10820, 10821, 18329, 19809, 20249, 20636, 21602, 21608, 22684, 22686, 22924, 23296, 23304, 24290, 31308, 31459, 31476, 31515 |
| user responsible for onboarding an applicant dataspace participant | SIMPL-261, 4637, 5123, 6275, 6284, 7924, 10821, 22924, 23296, 23304, 24267, 24290 |
| applicant dataspace participant user (also "applicant dataspace participant", "applicant participant", "dataspace participant user") | SIMPL-256, 257, 259, 260, 1152, 2815, 3910, 4649, 4655, 15909, 18603 |
| Governance Authority user with the Applicant (APPLICANT) role | SIMPL-20596, 31308, 31476 |
| participant | SIMPL-7928, 8228, 18671, 20250, 31514 |
| Natural Person, Legal Person, representative (eIDAS) | SIMPL-20250, 20636, 21602 |
| IT system administrator | SIMPL-20250, 20251, 20516, 20519, 20637, 21608 |
| requester, reviewers | SIMPL-274 (requester), SIMPL-13257 (reviewers) |
| background service (also "background job", "onboarding request evaluation engine", "rule evaluator") | SIMPL-6248, 10115, 10820, 12206, 20623, 24269, 32181 |
| eIDAS service provider | SIMPL-20243 |
| business log actor USER or SYSTEM | SIMPL-32181 |

### Statuses

| Term | Where |
|---|---|
| Onboarding request: IN PROGRESS (also "in progress") | SIMPL-263, 273, 274, 276, 4637, 6248, 6270, 6275, 6283, 6284, 6620, 7924, 10611, 10820, 10821, 13256, 13257, 19833, 20243, 31018, 31019, 31515 |
| Onboarding request: EVALUATING | SIMPL-6362, 7924, 8226, 10820, 12206, 31018, 31019, 31515 |
| Onboarding request: IN REVIEW (API text also IN_REVIEW) | SIMPL-6270, 6275, 6283, 6284, 6362, 6620, 8226, 8228, 10611, 10820, 10821, 12206, 13256, 13257, 19832, 31018, 31019, 31515 |
| Onboarding request: APPROVED (also "approved", "accepted", "automatically approved") | SIMPL-264, 273, 274, 276, 278, 4637, 5504, 6275, 6620, 10611, 19832, 19833, 31514 |
| Onboarding request: REJECTED (also "rejected", "automatically temporary rejected") | SIMPL-266, 273, 274, 278, 4637, 4697, 4699, 5505, 6248, 6620, 10115, 19833, 24269, 31514 |
| Onboarding request: new | SIMPL-5504, 5505 |
| Onboarding request: pending, "not yet approved or rejected" | SIMPL-1148, 4637, 5193, 24269 |
| Onboarding request: expired or deleted due to inactivity | SIMPL-6248, 19833 |
| Rule result: SUCCESS | SIMPL-6362, 8226, 10611, 10820, 20251, 20623 |
| Rule result: ERROR | SIMPL-6362, 8226, 10611, 10820, 12206, 20623 |
| Rule result: FAULT | SIMPL-6362, 8226, 10820 |
| Rule result: REJECTION or REJECTED | SIMPL-10611, 20623 |
| Rule result: IN PROGRESS | SIMPL-8226 |
| Rule flags: enabled (also "active"), required, autoapprove (also "forApproval"); disabled rule | SIMPL-7923, 7924, 8500, 10511, 20250, 20251 |
| State machine events: Evaluation Success, Automatic Approval, Evaluation Error, Temporarily Reject | SIMPL-10611 |
| Event type STATUS CHANGED | SIMPL-6620 |
| Business operations: ONBOARDING_REQUEST_CREATED, ONBOARDING_REQUEST_STATUS_CHANGE, ONBOARDING_REQUEST_DELETED, APPLICANT_ACCOUNT_DELETED | SIMPL-31516, 32181 |
| Identity attribute: selected, not selected | SIMPL-1152 |
| Authentication provider: EIDAS, SIMPL_AUTH | SIMPL-23296 |
| Pending roles request | SIMPL-21602, 22686, 22924 |
| eIDAS feature flag: enabled, disabled | SIMPL-20250, 20519, 21608, 22684, 23304 |

### Data objects

| Term | Where |
|---|---|
| onboarding request | most stories, e.g. SIMPL-261, 5123, 5504, 6273, 22677, 31514 |
| onboarding procedure template (also "onboarding template", "onboarding procedure") | SIMPL-4746, 4747, 5114, 5123, 5691, 6364, 7923, 7924, 7928, 8227, 8410, 8499, 8500, 9745, 10510, 18235, 20251, 20519, 20532, 23307, 24176, 24286, 24290 |
| participant type | SIMPL-273, 277, 1148, 2815, 3910, 4637, 4747, 5123, 7924, 21602, 22686, 22924, 23307, 24290 |
| document, additional document | SIMPL-4637, 4649, 4650, 4652, 4653, 5190, 5193, 6284, 7924, 10820, 13256, 13257 |
| document template, with type UPLOAD, EIDAS_REMOTE_FETCH or EIDAS | SIMPL-4747, 5190, 8410, 8887, 18911, 20249, 20516, 20517, 20519, 20532, 24176 |
| MIME type | SIMPL-4649, 4650, 4747, 5115, 5190, 5193 |
| validation rule: CONTENT CHECK (DOCUMENT_CONTENT_CHECK), PRESENCE CHECK (DOCUMENT_PRESENCE_CHECK), COMPOSITE, eIDAS rule | SIMPL-6362, 6364, 7923, 8499, 8500, 10510, 10511, 10611, 20250, 20251, 20623, 24176, 24262, 24263 |
| rule execution results | SIMPL-10611, 31514, 31515 |
| comment (rich text) | SIMPL-4637, 4655, 4690, 5152, 6283, 6284 |
| rejection cause (also "rejection reason") | SIMPL-266, 4637, 4697, 4699, 5505, 6248 |
| identity attributes | SIMPL-1148, 1152, 7928, 7929, 8227, 8228, 18671 |
| eIDAS document, eIDAS attributes | SIMPL-20243, 20249, 20596, 20623, 20636, 20637, 21599 |
| expiration timeframe, time unit | SIMPL-5691, 5693, 6248, 9745, 9746, 22405 |
| credentialId, temporary credentials, CSR | SIMPL-4637, 5123, 10115, 22405 |
| application instructions | SIMPL-18234, 18235, 18329, 19809 |
| contact email | SIMPL-274, 31016, 31308, 31459, 31472, 31473, 31476 |
| organisation name | SIMPL-2815, 21602, 22676, 22677, 22924, 24267, 24268, 24271 |
| user basic information, user onboarding data | SIMPL-20636, 21608, 23296 |
| applicant account | SIMPL-24269, 31516 |
| event log, business log | SIMPL-6620, 31516, 32181 |
| email notification | SIMPL-19832, 19833 |
| registration form, greetings page | SIMPL-2815, 3910, 15909, 18603, 22684 |
| onboarding administration dashboard (also "administration panel") | SIMPL-246, 255, 271 to 278, 1148 |
| onboarding request summary page, details page, information page | SIMPL-261, 263, 264, 266, 277, 278, 4637, 4652, 4699, 6284, 31016, 31018 |
| Public Dataspace Onboarding Site | SIMPL-255, 256, 259, 260, 261, 4637, 23304 |

### Pairs of words that may mean the same

| Word | Word | Where |
|---|---|---|
| onboarding procedure template | onboarding template | SIMPL-7923, 7924, 8227, 8228, 8410, 8887, 10511, 18234, 20519, 20532, 23307, 24176 |
| onboarding procedure template | onboarding procedure | SIMPL-246, 4746, 4747, 9746, 18911 |
| onboarding procedure template id | onboarding request template ID | SIMPL-23307 |
| NOTARY | Tier 2 authorization operator | SIMPL-1152, 4649, 4650, 5152, 5236, 6270, 8226, 31016, 31019 |
| T2IAA_M | Tier 2 authorization manager | SIMPL-4747, 5114, 5115, 7923, 7928, 10511, 24176 |
| authorization | authorisation | SIMPL-7928, 10511, 19832, 31514 |
| notary, approving authority user | dataspace governance authority user with the NOTARY role | SIMPL-266, 13257, 4655 |
| applicant, APPLICANT | user responsible for onboarding an applicant dataspace participant | SIMPL-4637, 6275, 6284, 7924, 10821, 23296, 24267, 24290 |
| applicant dataspace participant user | dataspace participant user, applicant participant | SIMPL-256, 1152, 4649 |
| applicant | Governance Authority user with the Applicant (APPLICANT) role | SIMPL-20596, 31308, 31476 |
| dataspace governance authority user | governance authority user, governance authority representative, GA | SIMPL-8887, 9745, 18234, 19832 |
| approved, APPROVED | accepted | SIMPL-273, 274, 276 versus SIMPL-278, 4649, 19833 |
| new | IN PROGRESS | SIMPL-5504, 5505 versus SIMPL-6248, 6275, 10821 |
| pending | IN PROGRESS | SIMPL-4637 |
| in progress | IN PROGRESS | SIMPL-263, 276 versus SIMPL-7924, 10820 |
| IN REVIEW | IN_REVIEW | stories versus the evaluateFaultRules description in the API |
| automatically temporary rejected | IN PROGRESS | SIMPL-19833 |
| expires (deleted due to inactivity) | automatically moved to REJECTED | SIMPL-19833 versus SIMPL-6248 |
| ERROR | FAULT | SIMPL-6362 ("ERROR (FAULT) state"), SIMPL-8226, 10820 |
| FAULT | REJECTION, REJECTED (rule result) | SIMPL-8226, 10611, 20623 |
| IN PROGRESS (request status) | IN PROGRESS (rule status) | SIMPL-8226 |
| CONTENT CHECK | DOCUMENT_CONTENT_CHECK | SIMPL-6364 |
| PRESENCE CHECK | DOCUMENT_PRESENCE_CHECK | SIMPL-10510 |
| validation rule | rule, onboarding rule, document validation rule | SIMPL-7923, 8410, 10511, 24262, 24263 |
| autoapprove flag | forApproval | SIMPL-10511 versus SIMPL-20251 |
| enabled flag | active | SIMPL-10511 versus SIMPL-20251 |
| eIDAS document template | document template of type EIDAS, eIDAS Document | SIMPL-20243, 20250, 20516, 20519 |
| eIDAS document | eID identity document | SIMPL-20243, 20249 |
| eIDAS identity attributes | eIDAS attributes | SIMPL-20637 |
| rejection cause | rejection reason | SIMPL-4697, 5505 versus SIMPL-266 |
| requester email | contact email, emailAddress | SIMPL-274 versus SIMPL-31472, 22924 |
| Organization contact email | Organisation contact email | SIMPL-31308 versus SIMPL-31476 |
| organisation name | company name, organization (query parameter) | SIMPL-24267 |
| Name, Surname | First Name, Last Name | SIMPL-2815, 18603 versus SIMPL-15909, 21608, 23302 |
| expiration timeframe | expiration_timeframe, expirationTimeFrame, expirationTimeframe | SIMPL-6248, 9745, 22405 |
| time unit HOURS, DAYS, YEARS | HOUR, DAY, YEAR | SIMPL-9745 versus SIMPL-22405 |
| application instructions | onboarding instructions | SIMPL-18329, 19809 |
| Request review (button label) | request a revision, requestRevision | SIMPL-13256 |
| onboarding request summary page | status summary page, details page, detailed information page, information page | SIMPL-263, 264, 277, 278, 4637, 4652, 6284, 31016 |
| onboarding administration dashboard | administration panel | SIMPL-246, 273 |
| Public Dataspace Onboarding Site | Restricted Dataspace Onboarding Site | SIMPL-259, 260 |
| onboarding procedure form | application submission form, onboarding request creation form or page | SIMPL-260, 3910, 23304, 24271 |
| "Access the onboarding portal" | "Access Onboarding Portal" | SIMPL-22684 versus SIMPL-23302 |
| onboarding status | onboarding request status | SIMPL-7924, 10820 versus SIMPL-4649 |
| account | applicant user | SIMPL-31516 |
| data space | dataspace | throughout, e.g. SIMPL-8228, 31514 |


## Totals

| Item | Count |
|---|---|
| Extraction issues | 348 |
| of which parser errors | 49 |
| of which real | 299 |
| Differences not in the issue list | 75 |
| Links | 520 |
| Links named | 195 |
| Links inferred | 325 |
| Live criteria with at least one link | 397 of 608 |
| Operations with at least one criterion | 39 of 46 |
| Requirements with at least one criterion | 14 of 28 |
