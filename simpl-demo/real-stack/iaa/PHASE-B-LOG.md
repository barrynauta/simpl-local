# Phase B log: Tier 1 gateway in simpl-iaa

Date 7 December 2026. Time spent: about 15 minutes for the build and smoke, plus about 10 minutes for the clean-start check and fixes. Far under the 8 hour budget (gateway started on the first try).

## Problems in order

1. The issuer problem. The gateway builds issuer and JWKS URLs from its own public URL, and Keycloak must serve at the root path behind the `/auth` route. Fix: gateway port 51100 equals the published port, `GATEWAY_URL=http://localhost:51100`, Keycloak `KC_HOSTNAME=http://localhost:51100/auth`, relative path removed, `KC_PROXY_HEADERS=xforwarded`. Backends reach Keycloak directly on `keycloak:8080`. The gateway fetches its JWKS through itself.
2. The Keycloak healthcheck needed the new path and a Host header.
3. Smoke failure: the applicant token on the management route gave 401. Applicant-realm tokens work only on `/onboardingApplicantApi`. Test changed.
4. Smoke failure: an applicant token on the SAP route gives 401, not 403 as a backend would. Expectation changed, kept as a finding.
5. The clean start at the end showed onboarding-be crash-looping: `MICROSERVICE_USERS_ROLES_URL` was missing (it worked in phase A runs by chance). Added with its chart line reference.
6. `sed -i` failed on macOS (BSD sed). Used perl and python.

## Result

smoke.sh: 57 checks passed, 0 failed, from a clean start (down -v, up, smoke) in 4 minutes. The onboarding runs once directly and once through the gateway. The gateway refuses a request without token, an applicant token on the SAP route and a forged NOTARY token (401). The same forged token sent straight to onboarding-be answers 200 APPROVED. That is documented as a finding.

Memory (docker stats, MiB): gateway 399, users-roles 575, keycloak 514, onboarding 605, SAP 571, IdP 585, redis 4, postgres 108, kafka 73. Total about 3.4 GiB for 9 containers.

## New deviations (README rows)

Row 2 changed (gateway present). New rows 14 to 16. See README.
