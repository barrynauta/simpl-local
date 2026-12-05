# Phase 1 boot log

Each boot failure, its cause and fix. Source refs are at the pinned tags, read with git show.

1. **bsd sed**: `sed -i` without an empty suffix fails on macOS. Use `sed -i ''`. (Tooling only.)
2. **Federated catalogue 1.1.1 crash: no bean QualityScoringService.**
   `SelfDescriptionService` takes `QualityScoringService` in its constructor (SelfDescriptionService.java:62), but the bean is
   `@ConditionalOnBooleanProperty("quality-scoring.validate.enabled")` (QualityScoringService.java:29). So setting
   QUALITY_SCORING_VALIDATE_ENABLED=false, which looks like the natural "off" switch, crashes the app. Fix: keep it `true`.
   Consequence for phase 2: `addSelfDescription` (SelfDescriptionService.java:305) calls the quality scoring service for every publish.
   The URL is QUALITY_SCORING_URL. Phase 2 needs a small stub that answers a SHACL ValidationReport in the shape the code parses
   (mqr:hasProfileScore etc.), or the SD publish fails.
3. **Federated catalogue: query hangs, "Unable to connect to localhost:7687".**
   The `graphstore.*` env vars were right (GRAPHSTORE_URI), but Spring Boot's own Neo4j auto-configuration still used its default.
   Fix: also set SPRING_NEO4J_URI, SPRING_NEO4J_AUTHENTICATION_USERNAME, SPRING_NEO4J_AUTHENTICATION_PASSWORD.
4. **Not a failure, but noisy:** the federated catalogue logs `Content is not allowed in prolog` from Jena riot at the first scheduler run
   (SchemaStoreImpl.initializeDefaultSchemas). It then reports "added 4 default schemas". The default ontologies point to the Gaia-X
   registry URLs; the failure looks like an HTML or empty reply. Harmless for phase 1, check again in phase 2 when SDs are verified.
5. **Not a failure:** `/actuator/health` is 404 on all three Simpl services. The health endpoint is `/health` (HealthController).
6. **Open question:** `n10s.graphconfig.show()` returns no rows in Neo4j. The catalogue's GraphDbConfig is the code that would init it
   (GraphDbConfig.java:44) but the class has no @Configuration in the part I read. Empty queries return fine; check in phase 2 whether
   SD insert needs `CALL n10s.graphconfig.init(...)` and run it by hand if so.

No attempt needed more than two fixes.
