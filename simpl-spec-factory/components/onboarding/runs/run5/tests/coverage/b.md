# Coverage fragment, area B: templates, document templates, MIME types, rules, eIDAS catalogue

Files: `features/templates_procedure.feature` (67 scenarios after outline expansion),
`features/templates_mime_types.feature` (29), `features/templates_validation_rules.feature` (42),
`features/templates_eidas.feature` (11). Total 149. Steps: `features/steps/b_steps.py`.
Dry run: no undefined steps, no ambiguous steps.

## Live criteria

None of these stories has a retired criterion (D74).

| Criterion | Scenarios |
|---|---|
| SIMPL-5114/AC1 | The manager reads a template by its id |
| SIMPL-5114/AC2 | The manager updates a template and gets 200 with the new details |
| SIMPL-5114/AC3 | The manager deletes a template that no request uses and gets 204 |
| SIMPL-5114/AC4 | The manager creates a template and gets 201 with its details |
| SIMPL-5114/AC5 | The manager lists all templates with their ids |
| SIMPL-5114/AC6 | `<user>`, without the T2IAA_M role, gets 403 on `<method> <path>` (13 rows; status only) |
| SIMPL-5115/AC1 | The manager reads a MIME type by its id |
| SIMPL-5115/AC2 | The manager updates a MIME type and gets 200 with the new details |
| SIMPL-5115/AC3 | The manager deletes a MIME type and gets 204 |
| SIMPL-5115/AC4 | The manager creates a MIME type and gets 201 with its details |
| SIMPL-5115/AC5 | The manager lists the MIME types |
| SIMPL-5115/AC6 | `<user>`, without the T2IAA_M role, gets 403 on `<method> <path>` (12 rows; status only) |
| SIMPL-6364/AC1 to AC5 | The manager lists / creates / updates a content check rule; invalid date refused; type change refused |
| SIMPL-6364/AC6 | `<user>`, without the T2IAA_M role, gets 403 on `<method>` of the rules (10 rows) |
| SIMPL-7928/AC1 | A template created with no identity attributes lists an empty set |
| SIMPL-7928/AC2 | Replacing the identity attributes links only the codes sent |
| SIMPL-7928/AC3 | **not covered**: D73 (codes checked against the Security Attributes Provider at template level) is dropped, so no 400 is decided for an unknown code on a template |
| SIMPL-7928/AC4 | A malformed identity attribute body is refused with a 400 problem (3 rows); ... not JSON ... |
| SIMPL-7928/AC5 | `<user>`, without the T2IAA_M role, cannot replace the identity attributes of a template (3 rows; gateway 403, body not checked) |
| SIMPL-8410/AC1 to AC3 | Document templates are created with a name; the name is updated; reading shows the names |
| SIMPL-8499/AC1 to AC6 | Composite rules: list, create, update, unknown strategy, one child on create and on update, type change |
| SIMPL-8499/AC7 | the shared 403 outline of the rules |
| SIMPL-9745/AC1 to AC3 | Timeframe and unit on create, update and read |
| SIMPL-10510/AC1 to AC5 | Presence check rules: list, create, update, wrong value type, type change |
| SIMPL-10510/AC6 | the shared 403 outline of the rules |
| SIMPL-18235/AC1 to AC5 | Application instructions on create, empty on create, update, empty on update, over 2000 characters |
| SIMPL-20251/AC1 to AC3 | eIDAS rule create with all parameters, update, type change ('The rule type cannot be modified') |
| SIMPL-20251/AC4 | the shared 403 outline of the rules |
| SIMPL-20251/AC5 | A call without a token on the rules answers 401 (3 rows) |
| SIMPL-20251/AC6 | With eIDAS off an eIDAS rule is refused with 403 and not stored |
| SIMPL-20251/AC7 | **not covered**: deployment documentation, not observable through the API |
| SIMPL-20519/AC1 | A template is created with an UPLOAD and an EIDAS document template |
| SIMPL-20519/AC2, AC3 | Two EIDAS document templates on create / on update answer 409 with the quoted message |
| SIMPL-20519/AC4, AC5 | With eIDAS off a new template / an update with an EIDAS document template answers 403 |
| SIMPL-20519/AC6 | **not covered**: deployment documentation |
| SIMPL-20532/AC1 to AC7 | Document template types on create and update (null, invalid, change, new) |
| SIMPL-20637/AC1 to AC4 | eIDAS catalogue fields; 403 for notary1, other1, applicant1; 401 without token; 403 with eIDAS off |
| SIMPL-20637/AC5 | **not covered**: deployment documentation |
| SIMPL-24176/AC1 | Removing a document template that a validation rule uses answers 422 |
| SIMPL-24263/AC1, AC2 | A used rule is deleted (single DELETE and list PUT) and the request keeps its execution snapshot |

Covered: 71 of 75 live criteria. Not covered: SIMPL-7928/AC3 (D73 dropped) and the three deployment
documentation criteria (SIMPL-20251/AC7, SIMPL-20519/AC6, SIMPL-20637/AC5).

## Decisions

| Decision | Where |
|---|---|
| D4 | 400 problems on malformed bodies; PUT of a MIME type without value |
| D5 | unknown template GET 204 (amended), unknown template PUT/DELETE 404, unknown MIME and rule ids 404, MIME type in use 409, document template in use 422 |
| D11 | MIME values are managed values (unsupported value refused) |
| D12 | timeframe 0 and 1000 accepted; 1001, -1, MONTH, SECOND refused |
| D17 | identityAttributes required on template POST, empty list valid; replacing with an empty list |
| D21 | one template per type (409), delete refused while a request uses it (409), null type rules, one EIDAS document template (409), removing an unused document template |
| D24 | eIDAS rule fields, unknown eIDAS attribute 400, validTo not after validSince 400, eIDAS off on POST and PUT of rules and templates, catalogue |
| D26, E2 | gateway 401 and 403 per the route table 3.0.5 |
| D33 | unknown participant type id refused |
| D36 | createMimeType 422 for an unsupported value (CORRECTIONS) |
| D52 | rule list PUT replaces: keep, create, delete; empty list; a used rule is deleted without 409 |
| D57 | application instructions stored as sent, "" kept, absent on PUT clears them, 2000 accepted |
| D63 | duplicate MIME value on create and on update: 409 |
| D68 | eIDAS off tested on EIDAS_OFF_API_URL |
| D73 | dropped: no scenario (SIMPL-7928/AC3 stays uncovered) |

## Unclear or contradictory

- SIMPL-5114/AC6 says every user without T2IAA_M gets 403 on every template call, but route table 3.0.5 gives
  APPLICANT the template list. The list row for applicant1 is left out; the table wins (D26 as amended).
- SIMPL-5115/AC6 says the same for MIME types, but the route table lets the NOTARY read and create them.
  Those rows are left out, and one scenario checks that notary1 reads a MIME type.
- The "error message indicating insufficient permissions" of the 403 criteria is not checked: the gateway
  answers the 403 and its body is not fixed (CORRECTIONS).
- D5 still says a MIME type in use gives 409; only the rule and document template parts were amended. The
  suite follows D5 (409).
- SIMPL-24176/AC1 asks for a message that names the reason; no exact text is decided, so only a non-empty
  detail is checked.
- SIMPL-20519/AC5 says "eIDAS login is enabled" but expects 403 'eIDAS Login feature disabled'; read as the
  disabled case, as D68 lists it.
- UpdateMimeTypeRequest in the published OpenAPI requires a property `label` that MimeType does not define.
  The suite sends `id`, `value` and `description`.
- SIMPL-18235/AC2 and AC4 ("the property is empty") are read with D57 as settled: "" is stored and returned
  as "". If the build omits empty strings, these fail.
- D12 settled says 0 is accepted ("0 to 1000"), the first sentence of D12 still says 0 is refused. The
  suite follows the settled line (0 accepted).
