# Apache Jena Fuseki 6.3.0 (the triple store of the reuse catalogue) on a pinned JRE.
FROM eclipse-temurin:21-jre-alpine@sha256:5d7689f47d670aca766b9503a70bccc2d73b4eb9221ae8f714ae958313c4ce70

ARG FUSEKI_VERSION=6.3.0
ADD --checksum=sha256:67f8b4f6ee0013ee46a8d8cc1a056513ecbb624aee545113f45538c7c1aacc96 \
    https://repo1.maven.org/maven2/org/apache/jena/jena-fuseki-server/${FUSEKI_VERSION}/jena-fuseki-server-${FUSEKI_VERSION}.jar \
    /opt/fuseki/fuseki-server.jar

RUN apk upgrade --no-cache && addgroup -S -g 10001 fuseki && adduser -S -u 10001 -G fuseki fuseki \
    && mkdir -p /fuseki/databases/schemas && chown -R fuseki:fuseki /fuseki \
    && chmod 0444 /opt/fuseki/fuseki-server.jar

USER 10001
WORKDIR /fuseki
VOLUME ["/fuseki/databases"]
EXPOSE 3030

ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -XX:+ExitOnOutOfMemoryError"

HEALTHCHECK --interval=10s --timeout=3s --start-period=20s --retries=5 \
    CMD wget -q -O /dev/null http://127.0.0.1:3030/\$/ping || exit 1

# One TDB2 dataset 'schemas' with query and update endpoints; no admin UI.
ENTRYPOINT ["sh", "-c", "mkdir -p /fuseki/databases/schemas && exec java $JAVA_OPTS -jar /opt/fuseki/fuseki-server.jar --port 3030 --tdb2 --loc /fuseki/databases/schemas --update /schemas"]
