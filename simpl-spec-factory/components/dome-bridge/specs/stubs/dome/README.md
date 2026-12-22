# DOME stub contract (TMF620 productOffering subset)

An **operator-approved factory input** (Barry Nauta, 22 Dec 2026). It is **not** part of the approved steps 1 to 4 of the `dome-bridge` process, and it is not a DOME or TM Forum contract.

| File | What |
|---|---|
| `tmf620-productOffering-stub.yaml` | OpenAPI 3.0 subset for the WireMock `dome` stub: list, create, read, patch of productOffering, and a stub-only token endpoint |
| `seed-offerings.json` | 4 made-up productOffering records, one retired |
| `LICENSE` | Apache License 2.0, copied from the source repository |

## Source

- Repository: https://github.com/tmforum-apis/TMF620_ProductCatalog (a mirror of the official versions; the README names https://www.tmforum.org/oda/open-apis/directory/ as authoritative)
- File: https://raw.githubusercontent.com/tmforum-apis/TMF620_ProductCatalog/24e69f3026f2b514baa27d7206540fc7b55bcb45/TMF620-ProductCatalog-v4.1.0.swagger.json
- sha256 of that file: `10db69222fcdbeb7e99b423af3e83953bcacc832278af944016cdc05a5ed60cc`
- Version: API 4.1.0 (release 20.5, March 2021), Swagger 2.0
- Licence: the swagger file itself states none. The repository `LICENSE` is Apache 2.0, and its README says "TM Forum Open API (Apache 2.0)".
- Changes: converted to OpenAPI 3.0, reduced to the operations and properties the Bridge uses, additions marked `x-stub-only` or `x-open-item`.

## Stub only, not from the official file

- The query filters `name`, `description`, `category.name`, `productSpecification.name` (names from DOME-R09).
- `/oauth2/token` and both security schemes.

## Open

- **O5:** DOME token interface and endpoint. The stub offers `/oauth2/token` (client credentials) so tests can run.
- **O6:** the attribute that holds the external reference (data space and aiServiceId). Only the placeholder `TO-BE-NAMED-BY-DOME` is given. The lookup before a retried create cannot be stubbed on a real attribute until the operator or DOME names one.
- How DOME combines the quick-search filters (any of them or all of them, exact or partial match).
- Where DOME gives the provider contact points (DOME-R07, A18): the official ProductOffering has no such property.
- Which lifecycleStatus a new offering gets. The official property is a free string; only `retired` comes from the spec (A6). `Active` in the seed data is made up.
