# Off-boarding a participant: wireframes (step 5)

Low-fidelity wireframes: layout and text only, grey boxes, no styling. Every text on a screen comes from [../texts.json](../texts.json), filled with fictional example data. Each result state uses the OpenAPI example of step 2 for the same state (participant, attempt id, counts), and a fresh id where the OpenAPI has no example for it (D1-result-stopped-failed); the user line shows the role of the drawn user (m13). Yellow dashed boxes are the designer's notes, not part of the screen. Text marks such as `[ok]`, `[x]`, `[?]` and `[-]` stand for icons that always come with their text (P3).

Each wireframe is an SVG with a PNG rendered from it. They are drawn by [wireframes.py](wireframes.py): `python wireframes.py --png` (Playwright needed for the PNG). Change a text in texts.json and run it again to update every wireframe.

| File | Screen and state | Criteria |
|---|---|---|
| [SC1-list-operator](SC1-list-operator.svg) ([png](SC1-list-operator.png)) | SC1 participant list, role IATTR_M, every status, no filter; the Offboarding row shows the padlock as Re-activate, disabled (U20) | OFFB-18 AC1, AC6, AC7; OFFB-20 AC1, AC3, AC5, AC8, AC9 |
| [SC1-list-filtered](SC1-list-filtered.svg) ([png](SC1-list-filtered.png)) | SC1 filtered on Offboarded, Clear filter shown | OFFB-20 AC4, AC6, AC7 |
| [SC1-list-readonly](SC1-list-readonly.svg) ([png](SC1-list-readonly.png)) | SC1 for a read-only role (NOTARY, shown in the user line): status column and filter, no off-boarding and no credential actions (m13) | OFFB-18 AC6; OFFB-20 AC1 (U13) |
| [SC1-list-empty](SC1-list-empty.svg) ([png](SC1-list-empty.png)) | SC1 empty state for a filter without matches | OFFB-20 |
| [SC2-detail-active](SC2-detail-active.svg) ([png](SC2-detail-active.png)) | SC2 detail, ACTIVE: Off-board next to Revoke and Suspend, Status and Status since | OFFB-18 AC2; OFFB-20 AC2 |
| [SC2-detail-offboarding](SC2-detail-offboarding.svg) ([png](SC2-detail-offboarding.png)) | SC2 detail, OFFBOARDING: Repeat off-boarding, status not final, Suspend disabled | OFFB-18 AC7; OFFB-20 AC5, AC8 |
| [SC2-detail-offboarded](SC2-detail-offboarded.svg) ([png](SC2-detail-offboarded.png)) | SC2 detail, OFFBOARDED: no off-boarding action, status final, Revoke and Suspend disabled | OFFB-18 AC6; OFFB-20 AC9 |
| [SC2-detail-forced-pending](SC2-detail-forced-pending.svg) ([png](SC2-detail-forced-pending.png)) | SC2 detail, ACTIVE with a pending forced request: waiting note, Review forced off-boarding | OFFB-27 AC3 |
| [D1-confirm](D1-confirm.svg) ([png](D1-confirm.png)) | D1.1 confirmation with the mandatory reason (m28) | OFFB-18 AC3, AC4, AC5, AC9 |
| [D1-confirm-repeat](D1-confirm-repeat.svg) ([png](D1-confirm-repeat.png)) | D1.2 repeat confirmation, reason empty, button disabled (U19) | OFFB-19 AC6; OFFB-18 AC9 |
| [D1-running](D1-running.svg) ([png](D1-running.png)) | D1.3 running | OFFB-18 AC8, AC10, AC11 |
| [D1-result-completed](D1-result-completed.svg) ([png](D1-result-completed.png)) | D1.4 completed, both checks passed, e-mail queued | OFFB-19 AC1 |
| [D1-result-completed-no-address](D1-result-completed-no-address.svg) ([png](D1-result-completed-no-address.png)) | D1.4 completed without a contact address (the OpenAPI example completedNoAddress, Initech Analytics); after a repeat the checks table is replaced by `offb.result.checks.notRun` | OFFB-19 AC1, AC12; C12 |
| [D1-result-stopped-failed](D1-result-stopped-failed.svg) ([png](D1-result-stopped-failed.png)) | D1.5 stopped, both checks failed with their counts | OFFB-19 AC2, AC4 |
| [D1-result-stopped-not-possible](D1-result-stopped-not-possible.svg) ([png](D1-result-stopped-not-possible.png)) | D1.5 stopped, contract check not possible, resource description check not applicable; forced hint and Request forced off-boarding | OFFB-19 AC3, AC7; OFFB-27 AC1 |
| [D1-result-interrupted](D1-result-interrupted.svg) ([png](D1-result-interrupted.png)) | D1.6 interrupted, with Repeat off-boarding and exact counts (one revocation failed) | OFFB-19 AC5, AC6 |
| [D1-result-forced](D1-result-forced.svg) ([png](D1-result-forced.png)) | D1.8 forced: who asked, who confirmed, the reason, the checks | OFFB-27 AC6 |
| [D1-error-in-use](D1-error-in-use.svg) ([png](D1-error-in-use.png)) | D1.7 error, 409 resourceInUse (layout of every error) | OFFB-19 AC9, AC10, AC13 to AC15 |
| [D1-error-invalid-state](D1-error-invalid-state.svg) ([png](D1-error-invalid-state.png)) | D1.7 error, 409 invalidState for an already offboarded participant | OFFB-19 AC8 |
| [D2-request](D2-request.svg) ([png](D2-request.png)) | D2.1 forced off-boarding request, reason filled in | OFFB-27 AC2 |
| [D2-request-sent](D2-request-sent.svg) ([png](D2-request-sent.png)) | D2.2 request sent, waiting for a second operator (layout of D2.5 cancelled) | OFFB-27 AC2 |
| [D2-review](D2-review.svg) ([png](D2-review.png)) | D2.3 review by another operator: Confirm, Cancel request, Close | OFFB-27 AC4 |
| [D2-review-own](D2-review-own.svg) ([png](D2-review-own.png)) | D2.4 review by the requester: no confirm button | OFFB-27 AC5 |
| [E1-email](E1-email.svg) ([png](E1-email.png)) | E1 e-mail to the participant, placeholders filled | OFFB-12 AC1 |

24 wireframes: the 18 of step 5 and six added after the validation decisions (SC2-detail-forced-pending, D1-result-forced, D2-request, D2-request-sent, D2-review, D2-review-own); D1-result-stopped-not-possible and D1-result-interrupted were changed. States without their own wireframe use a drawn layout with another text: the list loading and error states (SC1-list-empty layout), the other error texts of D1.7, 401, an unknown answer and no answer included (D1-error-in-use layout), D2.5 cancelled (D2-request-sent layout) and the D2 errors (D1-error-in-use layout).

Round 2 of the validation (4 Dec 2026): the screen ids S1 and S2 became SC1 and SC2, and so did the file names (m7); D1-result-completed-repeat became D1-result-completed-no-address with the matching OpenAPI example (m13); D1-confirm and D1-confirm-repeat gained the reason field (m28); the list rows follow the padlock rule (U20) and the read-only list shows no credential action (m13). Still 24 wireframes, all drawn again.

Factory run 1 (5 Dec 2026): SC1-list-operator, SC1-list-filtered and SC1-list-readonly gained the pager under the table (U22, one page of example rows, so Previous and Next are disabled); the read-only note names the rule "no IATTR_M" (U23). The two changed accessible names (U21) are not visible in a wireframe. The PNGs of the three were rendered from the SVG with headless Chromium. SC1-list-empty has no pager (U24 open).
