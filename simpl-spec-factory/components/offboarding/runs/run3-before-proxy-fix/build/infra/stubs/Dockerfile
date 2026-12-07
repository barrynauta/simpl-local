FROM maven:3.9-eclipse-temurin-21@sha256:99e61abcff91a9b1333463bd8451fb18495d6eba9250ac66a338b518f8278320 AS build
WORKDIR /w
COPY pom.xml .
RUN mvn -q -B dependency:resolve
COPY src src
RUN mvn -q -B package

FROM wiremock/wiremock:3.13.1@sha256:d61e7720f89483fdef5366843b58d1dfd06bcce5828179c9f2f54de5c28354b0
COPY --from=build /w/target/offb-idp-state.jar /var/wiremock/extensions/offb-idp-state.jar
COPY mappings /opt/offb/mappings
COPY entrypoint.sh /opt/offb/entrypoint.sh
# gosu is only used when the uid variable is set. This stack never sets it, so it is removed (old Go stdlib findings).
RUN chmod 755 /opt/offb/entrypoint.sh \
    && rm -f /usr/local/bin/gosu \
    && apt-get update && apt-get -y upgrade && rm -rf /var/lib/apt/lists/*
ENTRYPOINT ["/opt/offb/entrypoint.sh"]
CMD ["--global-response-templating", "--extensions", "example.offb.IdpStateTransformer", "--disable-banner"]
