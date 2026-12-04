# Off-boarding a participant: wireframes (step 5)

Low-fidelity wireframes: layout and text only, grey boxes, no styling. Every text on a screen comes from [../texts.json](../texts.json), filled with fictional example data (the ids are those of the step 2 OpenAPI examples). Yellow dashed boxes are the designer's notes, not part of the screen. Text marks such as `[ok]`, `[x]`, `[?]` and `[-]` stand for icons that always come with their text (P3).

Each wireframe is an SVG with a PNG rendered from it. They are drawn by [wireframes.py](wireframes.py): `python wireframes.py --png` (Playwright needed for the PNG). Change a text in texts.json and run it again to update every wireframe.

| File | Screen and state | Criteria |
|---|---|---|
| [S1-list-operator](S1-list-operator.svg) ([png](S1-list-operator.png)) | S1 participant list, role IATTR_M, every status, no filter | OFFB-18 AC1, AC6, AC7; OFFB-20 AC1, AC3, AC5, AC8, AC9 |
| [S1-list-filtered](S1-list-filtered.svg) ([png](S1-list-filtered.png)) | S1 filtered on Offboarded, Clear filter shown | OFFB-20 AC4, AC6, AC7 |
| [S1-list-readonly](S1-list-readonly.svg) ([png](S1-list-readonly.png)) | S1 for a read-only role (NOTARY): status column and filter, no off-boarding actions | OFFB-18 AC6; OFFB-20 AC1 (U13) |
| [S1-list-empty](S1-list-empty.svg) ([png](S1-list-empty.png)) | S1 empty state for a filter without matches | OFFB-20 |
| [S2-detail-active](S2-detail-active.svg) ([png](S2-detail-active.png)) | S2 detail, ACTIVE: Off-board next to Revoke and Suspend, Status and Status since | OFFB-18 AC2; OFFB-20 AC2 |
| [S2-detail-offboarding](S2-detail-offboarding.svg) ([png](S2-detail-offboarding.png)) | S2 detail, OFFBOARDING: Repeat off-boarding, status not final, Suspend disabled | OFFB-18 AC7; OFFB-20 AC5, AC8 |
| [S2-detail-offboarded](S2-detail-offboarded.svg) ([png](S2-detail-offboarded.png)) | S2 detail, OFFBOARDED: no off-boarding action, status final, Revoke and Suspend disabled | OFFB-18 AC6; OFFB-20 AC9 |
| [S2-detail-forced-pending](S2-detail-forced-pending.svg) ([png](S2-detail-forced-pending.png)) | S2 detail, ACTIVE with a pending forced request: waiting note, Review forced off-boarding | OFFB-27 AC3 |
| [D1-confirm](D1-confirm.svg) ([png](D1-confirm.png)) | D1.1 confirmation | OFFB-18 AC3, AC4, AC5 |
| [D1-confirm-repeat](D1-confirm-repeat.svg) ([png](D1-confirm-repeat.png)) | D1.2 repeat confirmation | OFFB-19 AC6 |
| [D1-running](D1-running.svg) ([png](D1-running.png)) | D1.3 running | OFFB-18 AC8 |
| [D1-result-completed](D1-result-completed.svg) ([png](D1-result-completed.png)) | D1.4 completed, both checks passed, e-mail queued | OFFB-19 AC1 |
| [D1-result-completed-repeat](D1-result-completed-repeat.svg) ([png](D1-result-completed-repeat.png)) | D1.4 completed after a repeat (checks not run again), no contact address | OFFB-19 AC1, AC6, AC12; C12 |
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

24 wireframes: the 18 of step 5 and six added after the validation decisions (S2-detail-forced-pending, D1-result-forced, D2-request, D2-request-sent, D2-review, D2-review-own); D1-result-stopped-not-possible and D1-result-interrupted were changed. States without their own wireframe use a drawn layout with another text: the list loading and error states (S1-list-empty layout), the other error texts of D1.7, 401, an unknown answer and no answer included (D1-error-in-use layout), D2.5 cancelled (D2-request-sent layout) and the D2 errors (D1-error-in-use layout).
