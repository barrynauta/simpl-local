# Onboarding Request State Machine (Confluence)

Source: Confluence page [Onboarding Request State Machine](https://confluence.simplprogramme.eu/display/SIMPL/Onboarding+Request+State+Machine), id 25329978, version 55 of 2026-03-12 (last edited by Enrico Costanzi). Location: SIMPL OPEN / 1000 - Requirements & Specification / 1055 - Roadmap items / R02 Onboarding Extensions / R02 Onboarding Extensions - Implementation.
Fetched 8 Dec 2026 through the Confluence REST API. Added to the input set on 8 Dec 2026, after the frozen set of 2 Dec (journal O35): runs 1 to 3 did not have it.

Five stories link to this page as the state machine to follow: SIMPL-6270, SIMPL-6275, SIMPL-7924, SIMPL-10820, SIMPL-10821.

The page text below is converted from the page. The transition tables are read from the draw.io source (`media/onboarding-request-state-machine.drawio`); the pictures are the ones the page shows. Actors come from the diagram legend: orange = app event (system), blue = NOTARY action, red = APPLICANT action.

## Which diagram is current

The page shows two workflow diagrams: **V2, "planned in IAA Onboarding from v1.2.x"** (current) and V1, marked "OLD VERSION, planned in IAA Onboarding v0.8.x". The draw.io file also holds a page 'v3' that the Confluence page does not show (a draft); it is listed at the end for completeness only.

## Onboarding Request Workflow, V2 (current)

![Workflow V2](media/workflow-v2.png)

| From | Transition | To | Actor (legend colour) |
|---|---|---|---|
| IN PROGRESS | Submit With Rules | EVALUATING | APPLICANT |
| IN PROGRESS | Abort | REJECTED | APPLICANT |
| IN PROGRESS | Timeout | REJECTED | system (app event) |
| IN PROGRESS | Submit Without Rules | IN REVIEW | APPLICANT |
| (start) | Create Onboarding Request | IN PROGRESS | APPLICANT (page text; the arrow has no legend colour) |
| IN REVIEW | Reject | REJECTED | NOTARY |
| IN REVIEW | Approve | APPROVED | NOTARY |
| IN REVIEW | Request Revision | IN PROGRESS | NOTARY |
| IN REVIEW | Re Evaluate Rules | EVALUATING | NOTARY |
| IN PROGRESS | Add Documents | IN PROGRESS | APPLICANT |
| EVALUATING | Evaluation Success | IN REVIEW | system (app event) |
| EVALUATING | Temporarily Reject | IN PROGRESS | system (app event) |
| EVALUATING | Automatically Approve | APPROVED | system (app event) |
| EVALUATING | Evaluation Error | IN REVIEW | system (app event) |

## States

| State | Description |
|---|---|
| IN PROGRESS | The applicant has created the onboarding request and has to provide the documents required by the onboarding procedure. Alternatively, the applicant has already submitted the information but the NOTARY has requested an action to be taken by the APPLICANT in order for the onboarding request to be fulfilled. The APPLICANT has to address the action requested by the notary before the expiration timeframe in order for the NOTARY to review the additional documentation. If the APPLICANT does not provide information before the expiration, the onboarding request will be automatically rejected. |
| EVALUATING | The applicant has submitted the request, the validation rules are being evaluated and according to the outcome (see Rule Evaluation) the state is automatically changed without manual intervention. |
| IN REVIEW | The onboarding request has been submitted by the APPLICANT. The notary has to review the request and decide either to approve, reject or request further information to the APPLICANT. |
| APPROVED | The onboarding request has been approved by the NOTARY and the onboarding process can continue. |
| REJECTED | The onboarding request has been rejected by the NOTARY and the onboarding process can NOT continue. |

## Rule evaluation (page text)

The review process requires the Governance Authority to review the onboarding requests by manually checking the presence and the content the documents uploaded by applicants. To streamline the process and allow and automate some validation operations, the Governance Authority will be able to define validation rules linked to the uploaded documents.

A rule is a configurable validation criterion defined by the Governance Authority to assess the completeness and correctness of onboarding requests based on the uploaded documents. Each rule operates on one uploaded document and is evaluated after an Applicant submits their onboarding request. The evaluation result is recorded and used to guide the manual review process or trigger automatic approvals or rejections.

Rules are evaluated when the onboarding request enters the EVALUATING state. Rule evaluation can have these states or outcomes:

- NOT EXECUTED: the rule has never been evaluated (usually happens when an onboarding request has not been submitted for review)
- IN PROGRESS: the rule is being evaluated; when evaluation completes it will end up in either REJECTED, ERROR or SUCCESS
- REJECTED: the rule has detected that the related document is in an invalid state (for example invalid content or absent document)
- FAULT: the rule could not be evaluated due to a technical error
- SUCCESS: the rule has been evaluated successfully (for example valid content or document is present)

The page uses both ERROR and FAULT for the technical failure.

### Automatic approval and temporary rejection (page text)

- Storing rule evaluation outcomes: when rules are evaluated, the results are persisted and used to determine the next state of the onboarding request.
- Manual review (default behaviour): by default, rule evaluation only provides additional validation insights while keeping the onboarding request in the IN REVIEW state for manual approval.
- Required rule: if a rule marked as required fails due to an invalid or missing document, the onboarding request is temporarily rejected and moves back to IN PROGRESS, allowing the applicant to resolve the issue.
- Auto-approve rule: if a rule flagged as auto-approve passes, the onboarding request is automatically approved, eliminating the need for manual intervention.

## Decision after EVALUATING (diagram)

"The decision process that determines the new state of an onboarding request after the EVALUATING phase is based on the outcomes of all evaluated rules on the submitted documents."

![Rule evaluation logic](media/rule-evaluation-logic.png)

Read top to bottom, first YES wins:

1. Any required rule REJECTED? yes: IN PROGRESS (temporarily reject)
2. Any non-required rule REJECTED? yes: IN REVIEW (evaluation error)
3. Any technical error during rule evaluation? yes: IN REVIEW (evaluation error)
4. Any auto-approval rule? yes: APPROVED (automatically approve); no: IN REVIEW (evaluation success)

## Composite rule evaluation (diagram)

![Composite rule evaluation logic](media/composite-rule-evaluation-logic.png)

Child composite rules are evaluated first (recursively). Then, by evaluation strategy:

- ALL (AND): any child REJECTED: REJECTED; else any child ERROR: ERROR; else SUCCESS.
- AT LEAST ONE (OR): any child SUCCESS: SUCCESS; else any child REJECTED: REJECTED; else ERROR.

## Workflow V1 (old version, for reference)

![Workflow V1, old](media/workflow-v1-old.png)

| From | Transition | To | Actor (legend colour) |
|---|---|---|---|
| IN PROGRESS | Submit | IN REVIEW | APPLICANT |
| IN PROGRESS | Abort | REJECTED | APPLICANT |
| IN PROGRESS | Timeout | REJECTED | system (app event) |
| (start) | Create Onboarding Request | IN PROGRESS | APPLICANT (page text; the arrow has no legend colour) |
| IN REVIEW | Reject | REJECTED | NOTARY |
| IN REVIEW | Approve | APPROVED | NOTARY |
| IN REVIEW | Request Revision | IN PROGRESS | NOTARY |
| IN PROGRESS | Add Documents | IN PROGRESS | APPLICANT |

## Draft page 'v3' in the draw.io file (not shown on Confluence)

| From | Transition | To | Actor (legend colour) |
|---|---|---|---|
| IN PROGRESS | Submit | EVALUATING | APPLICANT |
| IN PROGRESS | Abort | REJECTED | APPLICANT |
| IN PROGRESS | Timeout | REJECTED | system (app event) |
| (start) | Create Onboarding Request | IN PROGRESS | APPLICANT (page text; the arrow has no legend colour) |
| IN REVIEW | Reject | REJECTED | NOTARY |
| IN REVIEW | Approve | APPROVED | NOTARY |
| IN REVIEW | Temporary Reject | IN PROGRESS | NOTARY |
| IN PROGRESS | Add Documents | IN PROGRESS | APPLICANT |
| EVALUATING | Evaluation Complete | IN REVIEW | system (app event) |
| EVALUATING | Temporarily Reject | IN PROGRESS | system (app event) |
