# Changelog

All notable changes to this component are documented here. The format follows Keep a Changelog; versions follow
Semantic Versioning.

## [1.0.0] - 2026-12-12

### Added
- Participant list (SC1) with a status column, a status filter kept in the page address (`statuses=`, unknown values
  dropped with a note) and a pager (`page=`, 10 per page).
- Participant detail (SC2) with status, status since, and the pending forced request note.
- Off-boarding dialog (D1): confirmation with a mandatory reason, running state with a 75 second limit, results
  (completed, stopped, interrupted, forced) and one decided error text per problem type.
- Forced off-boarding dialog (D2): request, request sent, review by a second operator, cancellation.
- Disabled credential actions with their reason on hover and keyboard focus.
- Module federation remote (`./Routes`) that also runs standalone; Keycloak login (authorization code with PKCE).
- Container image (nginx, non-root, port 8080) and a Helm chart.
