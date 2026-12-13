# Apache Jena Fuseki 6.3.0 (the store of the technology stack), built from the official server jar.
FROM eclipse-temurin:21-jre-alpine@sha256:5d7689f47d670aca766b9503a70bccc2d73b4eb9221ae8f714ae958313c4ce70
ARG JENA_VERSION=6.3.0
ARG FUSEKI_SHA1=853e1a7b69255ca6ddacb488ab99a742bcfd789a
RUN apk upgrade --no-cache \
 && addgroup -S -g 10001 fuseki && adduser -S -u 10001 -G fuseki fuseki \
 && mkdir -p /fuseki/databases /fuseki/run /opt/fuseki \
 && wget -q -O /opt/fuseki/fuseki-server.jar \
      "https://repo1.maven.org/maven2/org/apache/jena/jena-fuseki-server/${JENA_VERSION}/jena-fuseki-server-${JENA_VERSION}.jar" \
 && echo "${FUSEKI_SHA1}  /opt/fuseki/fuseki-server.jar" | sha1sum -c - \
 && chown -R fuseki:fuseki /fuseki
COPY entrypoint.sh /opt/fuseki/entrypoint.sh
RUN chmod 0755 /opt/fuseki/entrypoint.sh
USER 10001
VOLUME /fuseki/databases
EXPOSE 3030
ENV JAVA_OPTS="-Xmx384m -XX:+UseSerialGC" FUSEKI_BASE=/fuseki/run
HEALTHCHECK --interval=5s --timeout=3s --start-period=20s --retries=20 \
  CMD wget -q -O /dev/null http://127.0.0.1:3030/\$/ping || exit 1
ENTRYPOINT ["/opt/fuseki/entrypoint.sh"]
