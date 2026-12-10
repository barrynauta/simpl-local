# Changelog

All notable changes to the Offboarding UI are written here.

## 0.1.0

First version, built from the specifications of the Offboarding component (stories OFFB-18, OFFB-19, OFFB-20, OFFB-27).

- Participant list (route /identity-provider/participants) with status column, status filter kept in the page address (statuses=), pager, row actions and the read-only view.
- Participant detail (route /identity-provider/participants/{participantId}) with status, status since, credential actions, Off-board, Repeat off-boarding and Review forced off-boarding.
- Off-boarding dialog D1 (confirmation with mandatory reason, running, result, errors) and forced off-boarding dialog D2 (request, request sent, review by a second operator, review of the own request, cancelled).
- Login with Keycloak (authorization code with PKCE), runtime configuration from /config.json.
- Docker image: Angular build, nginx runtime on port 8080 with proxies for /v1/ and /tier1/v2/.
