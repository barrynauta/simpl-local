# Onboarding UI: Angular + EUI build, served by unprivileged nginx on port 8080.
# Base images are pinned by digest (node:24-alpine, nginxinc/nginx-unprivileged:1.29-alpine).

FROM node:24-alpine@sha256:c20202e30389495313c0525dea9595a486ff2b09dda6bdf40bf95706e2498a54 AS build
WORKDIR /app
ENV NG_CLI_ANALYTICS=false CI=true
COPY package.json package-lock.json .npmrc ./
RUN npm ci --no-audit --no-fund
COPY angular.json tsconfig.json tsconfig.app.json ./
COPY public ./public
COPY src ./src
RUN npx ng build --configuration production

FROM nginxinc/nginx-unprivileged:1.29-alpine@sha256:0c79d56aee561a1d81c63f00eee5fb5fe29279560cdc55e91425133104c7fbe6
USER root
# OS packages of the pinned base get their security fixes at build time (SECURITY-SCAN.md).
RUN apk upgrade --no-cache && apk del --no-cache curl
RUN rm -f /etc/nginx/conf.d/default.conf /usr/share/nginx/html/*
COPY --from=build /app/dist/ui/browser/ /usr/share/nginx/html/
COPY docker/40-onboarding-ui-config.sh /docker-entrypoint.d/40-onboarding-ui-config.sh
# The start script writes runtime-config.json and the server config, so only those two
# files are writable by the nginx user; the application files stay read-only.
RUN chmod 0755 /docker-entrypoint.d/40-onboarding-ui-config.sh \
 && touch /usr/share/nginx/html/runtime-config.json /etc/nginx/conf.d/default.conf \
 && chown 101:101 /usr/share/nginx/html/runtime-config.json /etc/nginx/conf.d/default.conf
USER 101
ENV EIDAS_ENABLED=true \
    KEYCLOAK_URL=http://localhost:8396/auth \
    KEYCLOAK_REALM=onboarding \
    KEYCLOAK_MANAGEMENT_REALM=authority \
    KEYCLOAK_CLIENT_ID=frontend-cli \
    API_URL=http://localhost:8396 \
    API_APPLICANT_PREFIX=/onboardingApplicantApi \
    API_MANAGEMENT_PREFIX=/onboardingManagementApi \
    IDP_API_URL=http://localhost:8396/identityApplicantApi \
    REQUEST_TIMEOUT_MS=30000
EXPOSE 8080
