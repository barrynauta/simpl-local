# DEVIATIONS and assumptions

| Id | What | Why |
|---|---|---|
| A-CW1 | ACTIVE_CONTRACTS is FAILED (with the sum of the known counts) when one agent reports something active, even if another agent gave no answer. | The specs say a found activity stops the attempt and a forced off-boarding must never override it; NOT_POSSIBLE would allow a forced request. |
| A-CW2 | getOffboarding and the forced-request operations read participant P at the Identity Provider first, so they answer 503 when it is down. | D5 order and A29: every operation under /participants/{participantId} reads P first. |
| A-CW3 | A pending forced request does not block offboardParticipant. | Not decided; only create and confirm check for a pending request (D132). |
| A-CW4 | createForcedOffboardingRequest needs status ACTIVE (OFFBOARDING answers 409 invalidState). | Operation description: "the participant is ACTIVE". |
| A-CW5 | A forced confirmation whose checks give FAILED records STOPPED and the request becomes CONFIRMED. | Operation description: "Either way the request becomes CONFIRMED". |
| A-CW6 | The HTTP method HEAD is not allowed (405 with Allow), like any method the contract does not declare. | D142. |
| A-CW7 | The stub extension answers 409 to a PATCH REVOKED on a credential that is already REVOKED. | E116 names the Identity Provider contract without the status code; the service never sends it (it skips REVOKED after its read). |
| DEV-1 | Simpl starter auto-configurations excluded: AuthorizationHeaderInterceptor, RestExceptionHandler, HibernateProperties, AuthService. | They forward the inbound token, need Hibernate or a gateway codec bean; this service has no JPA and answers problems itself. |
| DEV-2 | Spring Data JPA is not used; stores are plain JDBC (spring-boot-starter-jdbc). | Insert-only audit tables, explicit SQL for locks and SKIP LOCKED; nothing to map. |
| DEV-3 | simpl-http-client, participant-common and participant-fe-components are not used (see REUSE.md). | Not available for this stack; adapters named after them. |
| DEV-4 | WireMock image is the Ubuntu variant 3.13.2 (multi-arch); the alpine tag has no arm64 build. | Build host is arm64. |
| DEV-5 | Participants subnet default is 198.18.88.0/24 (PARTICIPANTS_SUBNET overrides it). | 198.18.0.0/24 was taken by another network on the host (E118). |
| DEV-6 | Q101 and Q102 were not load-tested in this run. | Time and cost budget of the run; the design limits are in place. |
| DEV-7 | No separate static analyser (Sonar, SpotBugs) ran; Spotless runs at compile. | Not available offline in this build. |
| DEV-8 | backend-short sets OFFBOARDING_JOB_LOCK_AT_MOST_FOR PT20S as well. | lockAtMostFor must not exceed the lock TTL. |

## New spec gaps found

- E116 does not give the Identity Provider answer for a PATCH REVOKED on a REVOKED credential (A-CW7).
- The specs do not say whether a pending forced request blocks an ordinary offboardParticipant (A-CW3).
- The UI writer recorded 17 more gaps in offboarding-fe/UI-NOTES.md.
