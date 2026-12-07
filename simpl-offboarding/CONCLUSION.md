# Off-boarding: what the experiment showed (5 Dec 2026)

A new Simpl-Open business process, off-boarding a participant, written from scratch and taken through every step of the life cycle in two days (4 and 5 December 2026). People approved every step. The life cycle now counts seven steps: user stories and acceptance criteria were merged into one step after this run.

| Life-cycle step | Who wrote | What came out | Person's part |
|---|---|---|---|
| 1 Requirements | People dictated the agreed minimum; AI wrote it down and checked it | 16 requirements, 9 process steps | Approved; 11 validation decisions |
| 2 Architecture | AI, against the Simpl-Open patterns and API guidelines | 25 decisions, 5 OpenAPI files and an AsyncAPI file, ArchiMate views that validate | Approved; questions answered, IAA answers assumed (O1, O2, O6, O7) |
| 3 Stories and criteria | AI drafted both, marked main and corner | 30 stories, 322 criteria (162 main, 160 corner) | Approved; main criteria reviewed as if written by people |
| 4 UX and UI | AI | 156 texts, 24 wireframes, screens, navigation, patterns | Draft accepted with its questions |
| 5 Code | AI (spec factory) | Offboarding backend and UI; neighbours stubbed | Gates only |
| 6 Testing | AI (spec factory), test writer kept apart from the code | 306 scenarios: 275 pass (90%); API 212 passed, 3 failed, 10 not run of 225 | Harness fixes recorded as an addendum |
| 7 Documentation | AI (factory step 80) | README, user, operator and API guides, checked against the build | Review pending |

Before code, an eight-lens validation found 3 blockers and 20 majors in steps 1 to 5; all were decided or fixed before the build. The build then raised 26 more questions (A25 to A41, O8, O9, C29 to C32, U21 to U23), almost all below the business process level.

Recorded agent cost of the build, test and documentation steps: 44.92 USD notional (code 23.90, tests and review 17.97, report 1.13, documentation 1.91), plus the unrecorded UI test writer. The work on steps 1 to 5 and their validation ran in interactive sessions and was not metered per step.

What it shows:
- A process written by AI under people's direction can go from nothing to a tested component with UI and documentation in two days, if people decide at every step.
- Most of the value is before the code: the validation of steps 1 to 5 and the questions the build raises.
- The tests need the same care as the code: one missing field in a test stub cost an hour and made every scenario fail; two timing defects hid a 99% API score behind 45%.
- What stays with people: the decisions, the answers of other owners (IAA, catalogue, contract), and the review of what AI wrote.

After the demo (7 Dec 2026): [ADR-002](02-architecture/adr/ADR-002-offboarding-as-participant-life-cycle.md) (proposed) moves off-boarding into the participant life cycle of the Identity Provider, with an event and the pre-checks by hand as requested in May 2026. That cuts the changes in other components from 13 stories to about 3 in one component. Enforcement then rests on credential verification in every component, a gap that exists today regardless of off-boarding and is not an off-boarding cost.
