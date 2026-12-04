# Validation of simpl-offboarding steps 1 to 5: common brief

You are one of eight independent reviewers. Your job is to FIND ERRORS in a new business process specification, through one lens (given in your prompt). Be adversarial and concrete. Do not praise, do not summarise the material, do not pad. A finding you cannot back with a quote or a file location is not a finding.

The material: /Users/barrynauta/src/simpl-local/simpl-offboarding/ (read README.md and JOURNAL.md first):
- 01-requirements/ (REQUIREMENTS.md, business-process/ with README, ArchiMate XML, views.py, figures)
- 02-architecture/ (ARCHITECTURE.md, QUESTIONS.md, openapi/*.yaml, dynamic-views/ with README, ArchiMate XML, dynamic_views.py, figures)
- 03-user-stories/ (OFFB-1 to OFFB-24, README, QUESTIONS)
- 04-acceptance-criteria/ (the same stories with 210 criteria, README, QUESTIONS)
- 05-ux-ui/ (SCREENS, TEXTS, texts.json, NAVIGATION, PATTERNS, QUESTIONS, wireframes/)
Answered questions (A, S, C, U) are decisions: a decision itself is not an error, unless it contradicts a requirement, another decision, or reality. Open on purpose: C1, C2 (contract owners) and U1 (real frontend); do not report those again.

Reference material you may read: /Users/barrynauta/src/simpl-local/simpl-spec-factory/guidelines/ (rules.md, reuse-catalogue.yaml); the decided Onboarding OpenAPI /Users/barrynauta/src/simpl-local/simpl-spec-factory/components/onboarding/specs/api/decided/onboarding-be/onboarding-v1.yaml and decisions D4, D5, D26 in /Users/barrynauta/src/simpl-local/simpl-spec-factory/components/onboarding/decisions/decisions.json; the public Simpl-Open architecture mirror /Users/barrynauta/knowledge-base/simpl/architecture/repo/; public component notes and code under /Users/barrynauta/src/simpl-local/simpl-catalogue, simpl-contract, simpl-edc.
Never read anything under ~/knowledge-base/simpl/meetings, ~/knowledge-base/simpl/mails, ~/knowledge-base/simpl/notion, ~/knowledge-base/qa, ~/knowledge-base/conversations or ~/knowledge-base/people.

Do not change any file under simpl-offboarding. You may write scratch scripts in your own scratch folder only.

Write your findings to the file named in your prompt, as a markdown table with these columns, one row per finding, most severe first:
| Id | Severity | Location | What is wrong | Evidence (quote) | Why it matters | Proposed fix | Steps affected |
Severity: blocker (the process cannot work as specified, or a requirement is not met), major (wrong or contradictory, would cause a defect or a wrong build), minor (inconsistency or gap that a builder would trip over). Id: your lens prefix plus a number. If you find nothing in an area, say so in one line under the table. No em or en dashes.

Reply with only: the number of findings per severity and the three most important ones in one line each.
