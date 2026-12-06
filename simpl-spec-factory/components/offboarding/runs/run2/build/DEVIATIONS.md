# Deviations and interpretations

## Deviations from the build profile

1. Participants network subnet is 198.18.2.0/24, not 198.18.0.0/24. Another project's Docker network on this
   machine already holds 198.18.0.0/24 and Docker refuses overlapping pools; the build may not touch other
   networks. The range is still outside the private ranges the service refuses. The agents proxy has 198.18.2.10.
2. WireMock image is `wiremock/wiremock:3.13.2` (Ubuntu), not the alpine variant: the alpine tag has no arm64 build.
3. Keycloak is 26.7 and Kafka 4.2.0 (profile: Keycloak 26.2 or later, one KRaft broker): newer lines with far fewer
   Trivy findings. Postgres, Kafka and the agents nginx run as thin derived images (OS upgrade) of the pinned
   upstream digests.
4. Audit retention (m24, `OFFBOARDING_AUDIT_RETENTION`) is configuration only: deleting expired attempt entries
   would need a DELETE grant, which the insert-only rule of the store forbids for the app role. A separate owner
   job is needed; not built.

## Interpretations of open points

- A38 (two 503 cases after a change): the lock is kept, so no second attempt starts before the recovery job has read
  the status back after the lock expired.
- A25: a credential whose status read fails just before its revocation is still revoked (PATCH sent; counted on 200).
  Only a credential read as REVOKED is skipped and not counted.
- A failed tier1Users read ends the attempt INTERRUPTED with failedAccounts 0 (the ids are not known).
- forcedRequest is included in every attempt started by a confirmation, STOPPED ones included.
- 405 is answered before authentication (A31 with D5: 405 first).
- Readiness does not include the database, so the store-down backend reports ready and answers 503 per call.
- A direct call of `/error` answers 404 resourceNotFound.
- The issuer is fixed by `KC_HOSTNAME=http://localhost:8483`; the backend reaches Keycloak inside the stack on
  `keycloak:8180` for keys and tokens.
- UI: the existing Revoke, Suspend, Re-activate and Renew actions are placeholders (the real Identity Provider
  frontend is not part of this build); they show the decided disabled states and reasons (U8) and are shown to
  IATTR_M only. The UI reads participants through nginx from the Identity Provider stub (E109).
- UI: a 400 invalidInput whose detail mentions the reason sends the operator back to the form with
  `offb.confirm.reason.error`; any other 400 shows `offb.error.invalidInput`.
