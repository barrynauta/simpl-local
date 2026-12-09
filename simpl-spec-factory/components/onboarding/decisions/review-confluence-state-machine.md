# D7 and D8 compared with the Confluence state machine (8 Dec 2026)

The Confluence page "Onboarding Request State Machine" (v55, 12 Mar 2026) was outside the input set of runs 1 to 3: D7 built the state table from the acceptance criteria. On 8 Dec 2026 the page was added to the specs (`specs/functional/confluence-onboarding-request-state-machine/`, journal O35) and compared with D7 (states and transitions) and D8 (rule evaluation). The current diagram on the page is V2. D7 and D8 stay provisional; the differences below go to the owners.

## Where they agree

- The five states, and APPROVED and REJECTED as final states.
- Create gives IN PROGRESS. Submit goes to EVALUATING when rules apply, else straight to IN REVIEW. Adding documents keeps IN PROGRESS.
- The NOTARY approves, rejects and requests a revision only from IN REVIEW. This settles the first part of the D7 owner question: the diagram has no approve or reject from IN PROGRESS or EVALUATING.
- The expiry (diagram: Timeout, system) moves IN PROGRESS to REJECTED (D12).
- The NOTARY can send a request from IN REVIEW back to EVALUATING (diagram: Re Evaluate Rules; D7: evaluateFaultRules).
- After EVALUATING, the order of checks gives the same result as D8: a rejected required rule sends the request back to IN PROGRESS; a rejected non-required rule or a technical error gives IN REVIEW; otherwise an auto-approval rule approves, else IN REVIEW.

## Where they differ

| # | Topic | Confluence (V2) | Decision (build of runs 1 to 3) | Question for the owners |
|---|---|---|---|---|
| 1 | The applicant stops a request | **Abort** (APPLICANT): IN PROGRESS to REJECTED. The request stays, as REJECTED. | No abort. D13: the applicant **deletes** the request (IN PROGRESS, EVALUATING or IN REVIEW; SIMPL-31515); it is gone. | Abort (keep as REJECTED) or delete (SIMPL-31515), or both? Upstream 3.0.4 has neither: DELETE answers 405. |
| 2 | Composite rule, which outcome wins | REJECTED wins over ERROR, in both strategies. ALL: any REJECTED gives REJECTED, else any ERROR gives ERROR. AT LEAST ONE: no SUCCESS and any REJECTED gives REJECTED, else ERROR. | FAULT wins over REJECTED, in both strategies (D8). | Example: ALL with one REJECTED and one FAULT child. Confluence: REJECTED (the applicant must fix the document). D8: FAULT (retried, request to IN REVIEW). Which one? |
| 3 | Which rules Re Evaluate runs | "Re Evaluate Rules", not more precise. | Only the FAULT executions (D7; the operation is called evaluateFaultRules). | Confirm: only the failed technical ones. |
| 4 | Submit with rules that already passed | Submit With Rules always goes to EVALUATING. | D8: when every execution is SUCCESS and its document did not change, there is nothing to run and the request goes straight to IN REVIEW. | Confirm the shortcut, or always evaluate again. |
| 5 | Automatic approval | An auto-approval rule that passes approves. | D8 and D17 also need every execution SUCCESS (the same, by the order of checks) and **at least one identity attribute** on the request. | Confirm the identity attribute condition. |
| 6 | Evaluation that hangs | Not shown. | D7: a stuck-evaluation job moves EVALUATING to IN REVIEW after the evaluation timeout, open executions become FAULT. Same target as "Evaluation Error". | Confirm (an addition, no conflict). |
| 7 | Words | "Temporarily reject" for EVALUATING to IN PROGRESS. The page also uses both ERROR and FAULT. | D7: "returned for correction", never called a rejection; FAULT only (D8). | Which words in UI and e-mails? |

## Effect on the build

Runs 1 to 3 follow D7 and D8. If the owners choose the Confluence side for 1, 2 or 4, run 4 changes the state machine or the evaluation, and their tests.

## Outcome (8 Dec 2026, journal O37 and O38)

Barry: follow the latest information. The diagrams on the page date from 18 Mar 2025 (attachment dates); the page text from 12 Mar 2026.
- Item 1: no abort. SIMPL-31515 (applicant delete, created 12 Aug 2026) is newer than the diagram. D13 as confirmed.
- Item 2: the diagram wins over SIMPL-8499/8500 (11 Dec 2024): REJECTED over FAULT in composite rules. D8 changed, still provisional for the owners.
- Items 3 and 6: stay (SIMPL-12206 of 9 Apr 2025 asks for the stuck job; the diagram does not contradict re-evaluating only FAULT executions).
- Items 4 and 5 (D8): to the owners.
- Item 7: 'temporarily rejected' (diagram and SIMPL-19833 of 22 Oct 2025).
