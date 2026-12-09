# Security Attributes Provider tier 1 v2 (consumed)

Added 9 Dec 2026 (journal O52, run 4 question 3). Copied from upstream `security-attributes-provider-be/openapi/securityattributesprovider-tier1-v2.yaml` (commit dc74dd0, 20 Oct 2026).

Onboarding uses two operations, as upstream onboarding-be does:

- Catalogue check (D17): GET `/tier1/v2/identityAttributes` with `enabled=true` and unpaged; the codes are `items[].code`. An unknown code on a request answers 400 (upstream `IdentityAttributeAdapterImpl.checkIdentityAttributes`).
- Assign at approval: PUT `/tier1/v2/participants/{participantId}/identityAttributes` (`updateParticipantIdentityAttributes`), body a list of identifiers (id or code). It replaces the set and is skipped when the list is empty (upstream `AbstractApproveHandler.createParticipant`).

Base URL: the Security Attributes Provider URL plus `/tier1/v2`; through the gateway the prefix is `/sapApi`.
