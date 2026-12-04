# syntax=docker/dockerfile:1
# Build stage: type check and bundle the Vue UI.
FROM node:24-alpine@sha256:da569d43a16b0fb87cfd57abdbf55e8bf7175a19683ebca4328bbddb68061a4c AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund
COPY . .
RUN npm run build

# Runtime: unprivileged nginx (uid 101). config.js is written at container start from UI_* variables (D68).
FROM nginxinc/nginx-unprivileged:stable-alpine@sha256:f5116ed4606f3eb015dd4a8e28cb9b351476dc0ad4bc6e9f93b19cec130cdf03
USER root
# The nginx.org package in the base lags Alpine main (fixed CVEs); drop the unused modules and take Alpine's nginx.
RUN apk upgrade --no-cache \
 && apk del --no-cache nginx-module-geoip nginx-module-image-filter nginx-module-njs nginx-module-xslt \
 && apk add --no-cache --upgrade 'nginx>=1.30.7' \
 && rm -f /etc/nginx/conf.d/default.conf
COPY docker/default.conf.template /etc/nginx/templates/default.conf.template
COPY docker/40-runtime-config.sh /docker-entrypoint.d/40-runtime-config.sh
COPY --from=build /app/dist /usr/share/nginx/html
RUN chmod 0755 /docker-entrypoint.d/40-runtime-config.sh \
 && rm -f /usr/share/nginx/html/config.js \
 && chown -R 101:101 /usr/share/nginx/html /etc/nginx/conf.d
USER 101
ENV UI_API_UPSTREAM=onboarding-be:8080 \
    UI_KEYCLOAK_URL=http://localhost:8393 \
    UI_KEYCLOAK_REALM=simpl \
    UI_KEYCLOAK_CLIENT_ID=onboarding-fe \
    UI_EIDAS_ENABLED=true
EXPOSE 8080
HEALTHCHECK --interval=5s --timeout=3s --retries=20 CMD wget -q -O /dev/null http://127.0.0.1:8080/healthz || exit 1
