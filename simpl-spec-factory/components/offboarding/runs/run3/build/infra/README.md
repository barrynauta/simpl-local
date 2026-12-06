# Stub behaviour

The `stubs` container is WireMock 3 with a global extension (`infra/stubs/src`, class
`example.offb.IdpStateTransformer`). It only acts on paths under `/idp/tier1/v2`. State is kept in memory,
guarded by one lock, and is lost when the container restarts.

1. Participant status memory. A 2xx `PUT /participants/{id}/status` remembers the body `status`. Later 200 JSON
   answers of `GET /participants/{id}`, `GET /participants/{id}/status` and `GET /participants` (list items)
   get their `status` member replaced by the remembered value.
2. Credential memory. Every 200 answer of `GET /participants/{pid}/credentials` registers each item by
   `credentialId` with its status. A 2xx `PATCH /credentials/{cid}` remembers the body `status`. When
   `GET /participants/{pid}/credentials?status=X` is called and the participant has registered credentials,
   the extension answers 200 itself (even if no mapping matched) with the registered credentials whose
   remembered status is X, sliced by `page` (default 0) and `pageSize` (default 10), plus `page`, `pageSize`,
   `total` and `renew`. `GET /credentials/{cid}` for a registered credential answers 200 with the item and its
   remembered status. Without matching memory the answer is left untouched.

Default mappings (`infra/stubs/mappings`, priority 10, so test mappings at the default priority 5 win): echoing
PATCH of credentials, PUT of participant status, 404 for GET and 204 for PUT of `/usersroles/users/*`.
Smoke (`5a0e0000-*`) and load (`10ad0000-*`) participants have priority 8 mappings for participant, credentials
(one VALID credential `zSmoke<first 8 chars of id>`, other statuses empty), catalogue summary, tier1 users and
one enabled user (`7ee40000` plus the id from character 8 on). The `agents` container is plain WireMock whose
file mappings (fixtures `GET /test-fixtures/agent-credential-id/{host}` and the agent-default contract summary)
are written by `certgen` into the `certs` volume.
