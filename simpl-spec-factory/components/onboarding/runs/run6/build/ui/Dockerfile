# Onboarding UI: Angular 21 + EUI 21, served by unprivileged nginx on port 8080.
# The OpenAPI clients are generated at dev time (npm run generate:api) and committed under
# src/app/api/generated, so the image build does not need Java or the generator.

FROM node:24-alpine@sha256:0b019592717d952c939500c73f855a8441f7b6d0b9ad4b4cdcaf086c7de477c4 AS build
WORKDIR /app
ENV NG_CLI_ANALYTICS=false CI=true
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY angular.json tsconfig.json tsconfig.app.json ./
COPY public ./public
COPY src ./src
RUN npx ng build --configuration production

FROM nginxinc/nginx-unprivileged:1.29-alpine@sha256:0c79d56aee561a1d81c63f00eee5fb5fe29279560cdc55e91425133104c7fbe6
USER root
RUN apk upgrade --no-cache \
  && rm -f /etc/nginx/conf.d/default.conf && mkdir -p /etc/nginx/onboarding
COPY docker/nginx.conf /etc/nginx/nginx.conf
COPY docker/default.conf.template /etc/nginx/onboarding/default.conf.template
COPY docker/40-onboarding-config.sh /docker-entrypoint.d/40-onboarding-config.sh
COPY --from=build /app/dist/onboarding-ui/browser/ /usr/share/nginx/html/
RUN chmod 0755 /docker-entrypoint.d/40-onboarding-config.sh \
  && rm -f /usr/share/nginx/html/assets/config.json \
  && chown -R 101:101 /usr/share/nginx/html/assets /etc/nginx/conf.d
USER 101
EXPOSE 8080
ENV EIDAS_ENABLED=false \
    KEYCLOAK_URL=http://localhost:8396/auth \
    KEYCLOAK_REALM=onboarding \
    KEYCLOAK_MANAGEMENT_REALM=authority \
    KEYCLOAK_CLIENT_ID=frontend-cli \
    API_URL=http://localhost:8396 \
    REQUEST_TIMEOUT_MS=30000
