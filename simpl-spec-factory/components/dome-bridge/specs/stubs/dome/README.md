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

- The query parameters `q` (text search, D6) and `qFields` (the attributes `q` matches, D6), and the query filters `name`, `description`, `category.name`, `productSpecification.name` (names from DOME-R09).
- The query parameter and property `simplExternalReference` (D15, O6).
- The property `providerContacts`, an array of open objects (A18, D8). The seed record Translation AI has one.
- `/oauth2/token` and both security schemes.

## Matching rule of the search (D6)

Stub assumption, confirmed by the operator on 22 Dec 2026, until DOME states its own rule.

- The text goes in one parameter, `q`. It matches case-insensitive, contains: a record matches when any of the attributes in `qFields` contains the text.
- `qFields` is a comma-separated list from `name`, `description`, `category.name` and `productSpecification.name`. Default: all four. The Bridge sends the deployment's quick-search attributes (DOME-R09, DOME-6 AC2 and AC21). Another name is outside the contract.
- The attribute names (`category.name`, `productSpecification.name` and the other fields of the DOME search schema) are equality filters only, exact match.
- `q` and the equality filters are combined with AND, all with each other.
- One search attempt is one GET.

Amended 22 Dec 2026 (operator): before, the text went in one parameter per quick-search attribute, so `category.name` and `productSpecification.name` served both as text and as filter.

Amended 22 Dec 2026 (operator): `qFields` added, so the deployment's quick-search attributes reach the stub (DOME-R09).

## External reference (D15)

The look-up is `GET /productOffering?simplExternalReference=<dataSpaceId>:<aiServiceId>`. The attribute name is a deployment value (`dome.externalReference.attribute`); `simplExternalReference` is its default and exists in the stub only. The non-retired seed records use the dataSpaceId `energy-ds`.

## Open

- **O5:** DOME token interface and endpoint. The stub offers `/oauth2/token` (client credentials) so tests can run.
- **O6:** the attribute that holds the external reference (data space and aiServiceId) is not named by DOME. The stub uses `simplExternalReference` (D15).
- How DOME really searches by text and combines it with filters (the rule above is a stub assumption).
- Where DOME gives the provider contact points (DOME-R07, A18): the official ProductOffering has no such property, so the stub uses `providerContacts` (D8).
- Which lifecycleStatus a new offering gets. The official property is a free string; only `retired` comes from the spec (A6). `Active` in the seed data is made up.
