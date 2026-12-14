# syntax=docker/dockerfile:1
# Onboarding UI: Angular build, served by nginx-unprivileged on port 8080.

# Java runtime for openapi-generator (the API clients are generated during the build).
FROM eclipse-temurin:21-jre-alpine@sha256:5d7689f47d670aca766b9503a70bccc2d73b4eb9221ae8f714ae958313c4ce70 AS jre

FROM node:22-alpine@sha256:2dcba0c1231f6aeb65339ab6c76a46f4c1e5f697de5a48243abdcbf50edbc498 AS build
COPY --from=jre /opt/java/openjdk /opt/java/openjdk
ENV JAVA_HOME=/opt/java/openjdk \
    PATH="/opt/java/openjdk/bin:${PATH}" \
    CI=true \
    NG_CLI_ANALYTICS=false
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build

FROM nginxinc/nginx-unprivileged:1.30-alpine@sha256:f5116ed4606f3eb015dd4a8e28cb9b351476dc0ad4bc6e9f93b19cec130cdf03
# The pinned base can lag behind Alpine security fixes: apply them at build time (SECURITY-SCAN.md).
USER root
RUN apk upgrade --no-cache
USER 101
COPY docker/nginx.conf /etc/nginx/conf.d/default.conf
COPY --chmod=0755 docker/40-onboarding-config.sh /docker-entrypoint.d/40-onboarding-config.sh
COPY --from=build /app/dist/onboarding-ui/browser /usr/share/nginx/html
# Fail the build on an invalid nginx configuration.
RUN nginx -t
ENV EIDAS_ENABLED=false \
    KEYCLOAK_URL=http://localhost:8396/auth \
    KEYCLOAK_REALM=onboarding \
    KEYCLOAK_MANAGEMENT_REALM=authority \
    KEYCLOAK_CLIENT_ID=frontend-cli \
    API_URL=http://localhost:8396/onboardingApplicantApi \
    MANAGEMENT_API_URL=http://localhost:8396/onboardingManagementApi \
    IDP_API_URL=http://localhost:8396/identityApplicantApi \
    SAP_API_URL=http://localhost:8396/sapApi \
    UI_BASE_URL=http://localhost:4633 \
    REQUEST_TIMEOUT_MS=30000
EXPOSE 8080
USER 101
HEALTHCHECK --interval=30s --timeout=3s --retries=3 CMD wget -q -O /dev/null http://127.0.0.1:8080/healthz || exit 1
