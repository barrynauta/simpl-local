# Data Offering test on the full R4.1 stack (11 Dec 2026)

Question (Gianni): does Resource Description publishing work in R4.1 without hotfixes, also for a Data Offering?
Answer: yes, end to end, with configuration only. Published, found, negotiated and transferred; the file arrived unchanged.

| Step | Result |
|---|---|
| Data Offering schema in the authority schema manager | 201 with `data/semantics-and-vocabulary/resource-description-schemas` `sdtooling-sd-schemas-utils/shape/service-offering/data-offeringShape.ttl` (main, 8660b72, 14 May 2026). The older shape in `test-data/catalogue/` is refused (mandatory billing schema properties missing). The R4.1 chart import job also loads shapes from a main branch, not a tag. |
| Schema sync to the provider agent | DataOffering.ttl and .json in schema-sync-prov within seconds |
| SD tooling `finalized?schemaId=DataOffering` | 200 after fixing my own values (the validation refused parentheses in the description, a non-URL `producedBy` and `text/csv` as format). EDC asset with data address `MinioS3` (bucket, object, endpoint), access and usage policies, contract definition |
| `publications` | 200, active in the federated catalogue, quality assessment from the real quality scoring service, issuer `did:demo:stub-issuer` (VC issuer stubbed) |
| Consumer search (m.b, quick search "weather") | 1 result |
| Negotiation through contract-consumption | FINALIZED |
| Transfer, template 5 (MinioS3), destination the consumer bucket | COMPLETED; `weather.csv` (63 bytes) in `consumer-bucket`, content identical |
| Cleanup | offering revoked in the federated catalogue (stack-wide ACTIVE count back to 0 for the off-boarding checks) |

Storage: Garage v2.1.0 (dxflrs/garage), one node, region us-east-1, service `garage` in `docker-compose.garage.yml` (alias `garage.simpl.test`),
with both buckets. Simpl's own environments use Garage; the R4.1 agent chart leaves the S3 choice to the participant ("Minio or Garage").
The R4.1 connector has no Garage template: the MinioS3 path (MinIO client library) works against Garage as is.
MinIO itself: the Docker Hub and quay.io images are no longer available (MinIO stopped publishing images in 2025).

Configuration, no image change: `docker-compose.garage.yml` adds Garage and sets `fr.gxfs.s3.endpoint`, `.access.key`, `.secret.key` of both
connectors (chart defaults are MinIO's `minioadmin` at `http://localhost:9000`). The key is a fixed test key that protects nothing.

Run it again:

    # add docker-compose.garage.yml to COMPOSE_FILE in .env
    docker compose up -d garage && bash garage/setup.sh         # layout, buckets, test key, sample file
    docker compose up -d --no-deps --force-recreate edc-prov edc-cons && docker compose restart tier2-gateway-prov tier2-gateway-cons
    bash catalogue/data-offering-test.sh                         # about 25 s, prints ALL CHECKS PASSED, revokes the offering at the end

The DataOffering schema must be registered once (schema manager `POST /schemas`, name DataOffering, resourceType Data, the shape named above).
Second run (11 Dec 2026, compose Garage): ALL CHECKS PASSED in 22 s.

Caveats: data offering created through the SD tooling API, not the SD UI wizard (D56); connector-be image carries the demo OFFB-31 patch (guard off).
Payload builder: `catalogue/make_data_payload.py`, based on `../smoke/make_payload.py`.
