# Deviations

Where this build differs from the specs, decisions or technology stack, and why.

1. **Participants network subnet.** `PARTICIPANTS_SUBNET=198.18.7.0/24` instead of the default, because the default collided with a network on the build host. Only the test stack is affected.
2. **No eUI components in the UI (D160).** The UI uses @eui/deps-base 21.4.4 for the Angular version set, but plain Angular templates instead of eUI components; reason in `offboarding-fe/UI-NOTES.md` (accessibility checks with axe in Jest and the exact texts of texts.json were easier to guarantee). The Module Federation remote is configured but not built; the UI runs standalone.
3. **Hand-written trace propagation.** Micrometer tracing is not used (see REUSE.md). Trace id and span id follow W3C traceparent by hand.
4. **simpl-api-iaa not used.** Own DTOs for the new neighbour operations (see REUSE.md).
5. **Simpl starter partly excluded.** Five autoconfigurations are excluded (see REUSE.md), mainly because the problem form must have exactly five members.
6. **Management on a second connector.** Port 8081 is a second Tomcat connector of the same server (not a Spring management child context), so the request rules and problem form apply there too. The API port answers 401 for management paths without a token.
7. **Secrets from the environment, test CA from openssl** instead of OpenBao and EJBCA (REUSE.md).
8. **Keycloak test realm gets the `basic` scope.** Without it Keycloak 26 issues tokens without `sub`; the backend now refuses tokens without `sub` (401), so the realm generator adds `basic` to the default scopes of every client.
9. **Notice values in the stack.** The compose file had example values; changed to the E107 test values ('Simpl Test Data Space', 'Test Governance Authority', 'governance@ga.example').
10. **Onboarding path.** The backend calls `{OFFBOARDING_ONBOARDING_BASE_URL}/participants/{id}/tier1Users` with base `/onboarding/v1` (E102). D105 can be read as `/v1/participants/...` on a base that already ends in /v1; the stub answers both.
11. **Stopped attempts and 503 release the lock** (OFFB-4/AC4 read over AC15): a 503 never leaves the participant locked until the TTL.
12. **Third-party images keep known HIGH findings** (SECURITY-SCAN.md): their pinned versions are the ones the build profile names.
