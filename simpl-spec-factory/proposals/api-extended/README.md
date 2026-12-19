# Extended API rules (proposal, 19 Dec 2026)

Rules the frozen Simpl API guidelines (`guidelines/rules.md`, collected 17 Nov 2026) leave open, and that every component so far had to decide on its own. Four components decided the order of checks four times, in two contradicting ways; none of the guidelines says what a request without a Content-Type or with an unreadable body gets.

**Status: proposed.** Nothing reads these rules yet. The approver column is empty: Barry decides. On approval they move to the project's `guidelines/` as a dated addition next to the frozen copy (never into it), and step 30 applies them instead of asking the question again. A component that differs needs a decision that names the rule.

The real home is the Simpl API guidelines (foundations/architecture). Once approved, this page is the proposal for the architecture owners, with the component decisions as evidence.

Machine-readable: [api-extended.json](api-extended.json), in the format of `guidelines/rules.json` plus `sources`, `why`, `status` and `approver`.

## The rules

| Id | Level | Rule | Comes from | Approver |
|---|---|---|---|---|
| API-X01 | MUST | **Order of checks.** When a request has several problems, the first in this order is answered: 401 credentials; 403 role or key scope of the operation; 404 unknown path; 405 method not declared (with Allow); 406 Accept; 415 Content-Type; 413 size; 400 validation of path, query, headers and body, unknown fields; 404 the addressed object does not exist; 428 and 412 preconditions; 409 state conflict. Health operations need no credentials. | Off-boarding D153, Vocabulary Manager D51, Schema Manager D55; Contract Manager D28 differs | |
| API-X02 | MUST | **No Content-Type.** A request with a body and no Content-Type, on an operation that accepts JSON, is read as application/json. 415 only for an explicit Content-Type the operation does not accept. | Contract Manager D58 | |
| API-X03 | MUST | **Unreadable request.** A body, query or headers that cannot be parsed (not valid JSON, a JSON value of the wrong type at the root, unreadable parameters) answer 400 in the problem form, naming the part that could not be read. Never 415 for a body of the accepted media type, never 5xx. | Contract Manager D58; Off-boarding D161 (an unreadable request gave 500) | |
| API-X04 | MUST | **No 5xx from client input.** No input a client controls causes a 5xx. A 5xx is only for a fault of the service or a dependency (500, 502, 503, 504). | API-44 made testable; Off-boarding D161; the fuzz step and acceptance check server_errors already measure it | |

Why X01 puts access first: three of four components chose it, OWASP API1 and API2 ask that a caller without access learns nothing about the request or the objects, and it is what Spring Security filters give before dispatch.

## Where components differ

| Component | Decision | Difference | Proposed |
|---|---|---|---|
| Contract Manager | D28 | 405 and 406 before 403, and 400 before 403: a caller without the role learns that the body is invalid. | Align with X01 in the next patch round, or keep D28 as a named deviation. |
| Off-boarding | D120 | "A body whose Content-Type is not application/json answers 415": a missing header may count as "not application/json". | Read D120 as explicit Content-Type only (X02); check the build. |
| Schema Manager | D55 | 415 and 406 named together, no order between them; no 405. | Compatible; X01 fills the gaps. |
| Vocabulary Manager | D51 | No 405 or 406 in the list. | Compatible; X01 fills the gaps. |

## Open points for the approver

1. X01: should 404 for an unknown object come before 400 (some guides do: a body is not worth validating for an object that does not exist)? Proposed: no, 400 first, as all four components chose.
2. X02: Belgif and most frameworks answer 415 for a missing Content-Type. X02 deliberately goes the other way (your D58). Keep it as a Simpl extension?
3. Contract Manager D28: align now (one more patch round with D58 and D59) or record it as a deviation?
