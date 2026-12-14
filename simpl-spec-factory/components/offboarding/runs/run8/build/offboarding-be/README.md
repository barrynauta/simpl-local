# offboarding-be

Offboarding service of the governance authority agent (Simpl-Open, BP-OB). Java 21, Spring Boot 4 on the Simpl
parent 3.3.0. See ../docs/ for architecture, API notes, data model, threat model and operations.

    mvn verify            # unit and integration tests (Testcontainers PostgreSQL), JaCoCo gate 80 % lines
    mvn spotless:apply    # format (Palantir), checked at compile

Licence: EUPL-1.2 (see LICENSE).
