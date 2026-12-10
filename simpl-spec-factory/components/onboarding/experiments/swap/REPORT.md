# Swap test and migration: Onboarding run 6 in place of upstream (10 December 2026)

Written from the result files in `results/`. The agent that ran the test was stopped before it wrote its own report.

## In short

- The run 6 backend ran in place of upstream onboarding-be 3.0.4 on the full Simpl-Open R4.1 stack (`~/wt-offb/simpl-demo/real-stack/full`, override `onboarding-swap.yml`, `swap.sh`), with the real Tier 1 gateway, Identity Provider, Security Attributes Provider, Keycloak, EJBCA and mail.
- Upstream screens (onboarding-fe 3.0.5), full onboarding with Playwright: 16 of 16 on upstream, 16 of 16 on the build (`results/swap2/smoke-phase2.out`).
- API onboarding with credential flow (`agents-init.sh`), consumer and provider: passed on the build (`results/swap2/agents-init-*.out`).
- Phase 1 smoke: the gateway checks pass. 10 checks marked `[direct]` failed on the build; they call the backend without the gateway, where the build behaves as decision E2 says (`results/swap2/smoke-b.out`). Not analysed further.
- One build change was needed (`build-change/swap-change-1.diff`): the 3.0.5 screens send no `contactEmail` (came after 3.0.4); the build now falls back to the applicant's e-mail from the token. Made only in the `-swap` copy.
- Restore: upstream 3.0.4 back, all smokes green again (`results/restore/`).

## Migration (`migration/`, `results/migration-*.md|out`)

- 172 of 172 requests, 173 documents, 4 comments, 2 templates, 1 MIME type, 5 statuses, 4 participant types, all with the same ids.
- Equal field by field: comments, MIME types, statuses, participant types. Differences in requests and documents are fields the build does not return (for example timestamps of the nested document template); see `results/migration-compare.md`.
- Not carried over: event_log (332 rows), shedlock, databasechangelog (no place in the build's schema).
- 9 of 9 checks on the migrated data pass (`results/migration-after-checks.out`).
