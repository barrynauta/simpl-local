# Decisions on the validation of steps 1 to 5

Taken by Barry on 4 Dec 2026, walking through the 11 decisions at the end of `VERIFIED.md`. Each entry names the option chosen and what follows for the fix. These settle the blockers B1 to B3 and the majors that needed a decision; the fixes themselves still have to be carried into steps 1 to 5.

| # | Finding | Decision | What follows |
|---|---|---|---|
| 1 | B1 Tier 1 accounts cannot be found | **(b) with (c) as backfill.** Onboarding records the Tier 1 user ids it creates, linked to the participant; Off-boarding disables exactly those. For participants onboarded before this change, a one-time backfill by the existing `email` filter with the applicantEmail. Never match by organisation name. | Change in Onboarding (record user ids). Rewrite I13 as changed, AD-05, §9, OFFB-10 and its criteria. Record the disabled user ids in the attempt, not only the count. |
| 2 | B2 Operator token lacks T1UAR_M | **(b)** A narrow service scope on Users and Roles (for example `user:disable`); the Off-boarding service calls with its own token and passes the operator id for the record. | Change in Users and Roles (new scope on updateUserById and the lookup). Operators keep IATTR_M only. |
| 3 | B3 Contract check with no agent to ask | **(c)** NOT_POSSIBLE (fail closed), plus a recorded forced off-boarding path with **four eyes** (a second operator confirms), mandatory reason, outcome FORCED. | New outcome FORCED, four-eyes flow in steps 2 to 5; no new role. Covers dormant participants, pre-migration credentials and the partial case. |
| 4 | M7 Unbounded window during an interrupted Offboarding | **(a)** Suspend all Valid credentials right after the Offboarding mark, in one step. | New step in §4.1; reactivation already refused in Offboarding. |
| 5 | M8 Suspended agents and mTLS | **Confirm first** with the IAA owners (or a test against a suspended certificate) that a suspended certificate passes mTLS; keep C4 if so. **If not:** order becomes mark, contract check, suspend, revoke (not the forced path). That leaves a short window between check and suspend, small and bounded, recorded as accepted. | Question to the IAA owners before step 6. Add a criterion for a suspended agent. |
| 6 | M13 E-mail contract | **(a)** Plain published EmailNotification (to = applicantEmail, subject and message rendered, attempt id in the body); record the deviation from API-65. | Add `02-architecture/asyncapi/offboarding-v1.yaml`; deviation noted in AD-13. |
| 7 | M17 Error format on changed IdP operations | **(a)** D4 only for the new answers (409, the C15 and C16 400s); existing codes keep the published form. Rename the new schema so it does not clash with the published `Problem`. | Criteria for existing codes check the status only (OFFB-13 AC8 to AC12). The Simpl-wide problem-type gap stays a guideline issue, not an IdP cleanup here. |
| 8 | M18 After one revocation fails | **(b)** Try every credential; if any failed, skip the account step and OFFBOARDED; result INTERRUPTED with exact counts. | Failure branch in §4.1; exact counts in OFFB-9 AC1 and OFFB-10 AC3. |
| 9 | M9 Catalogue count fails open | **(b)** 0 only when the IdP confirms A18 (never held a credential); otherwise NOT_POSSIBLE. Confirm with the catalogue owners whether to count by issuer or by the participant id claim in the description; use the claim if confirmed. | Rewrite the catalogue OpenAPI lines 44 to 45 and C21; question to the catalogue owners. |
| 10 | M12 Source of participantRoles | **(a)** Identity attributes from the Security Attributes Provider, with a mapping table (for example DATA_PROVIDER to PROVIDER); an unknown attribute runs both checks. | Mapping table in I3 and the schema; rewrite OFFB-13 AC7 and OFFB-6 AC5 with named types. |
| 11 | M11 Governance authority attribute on Tier 2 | **Confirm first** with the IAA owners whether the ephemeral proof carries it; **then (a)** a built-in, non-assignable identity attribute for the governance authority. | Question to the IAA owners before step 6 (together with decision 5). Non-assignable is essential: otherwise anyone who hands out attributes can read all contracts. |

## Open before step 6

- IAA owners: decision 5 (suspended certificate and mTLS) and decision 11 (authority attribute in the proof).
- Catalogue owners: decision 9 (issuer or participant id claim).
- Components touched outside Off-boarding: Onboarding (decision 1), Users and Roles (decision 2), Identity Provider and Security Attributes Provider (decisions 10, 11).
