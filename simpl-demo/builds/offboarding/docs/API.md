# API notes

Contract: `input/specs/api/offboarding-be/offboarding-v1.yaml`, served under http://localhost:8486/v1. No change to it.

- Errors: application/problem+json with exactly type, title, status, detail, instance (`urn:uuid:<correlation id>`).
- Order of checks: 401, 403, 413 (body over 16 KiB), 415 (create operations only), 406, 400, 404, 409, 5xx.
- 405 for an undeclared method on a known path, with an Allow header. Its problem type `urn:problem-type:simpl:offboarding:methodNotAllowed` is not in the Problem enum because 405 is not part of the contract.
- `reason`: 20 to 2000 characters (code points), not only white space, no other member, duplicate members refused.
- `states` query: values of ForcedRequestState, repeated or comma separated, no duplicates.
- getOffboarding answers 404 until the attempt has an end entry (OFFB-11/AC16).
- `recovered` only appears when true; `forcedRequest` only on forced attempts.
- Location headers are absolute paths: `/v1/participants/{participantId}/offboardings/{offboardingId}` and `/v1/participants/{participantId}/forcedOffboardingRequests/{requestId}`.
- Calls Users and Roles with header `X-Simpl-Operator-Id: <operator user id>` "for the record" (the specs name no header).
- Kafka topic `notifications`: plain EmailNotification {channel, to, subject, message}, key = attempt id.
