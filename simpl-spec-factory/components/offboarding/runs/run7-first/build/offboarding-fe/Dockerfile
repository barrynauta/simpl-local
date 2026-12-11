# syntax=docker/dockerfile:1
# Offboarding UI: Angular build stage, nginx runtime. Base images are pinned by digest.

# ---- build: install, test, build ----
FROM node:24-alpine@sha256:0b019592717d952c939500c73f855a8441f7b6d0b9ad4b4cdcaf086c7de477c4 AS build
WORKDIR /app
# the node image carries yarn 1 (classic)
RUN yarn --version
COPY package.json yarn.lock ./
RUN yarn install --frozen-lockfile --network-timeout 600000 --non-interactive
COPY . .
# unit and component tests with coverage (jest.config.js), then the production build
RUN yarn test:cov --silent --ci && yarn build

# ---- runtime: nginx on 8080, no root ----
FROM nginxinc/nginx-unprivileged:alpine-slim@sha256:a8cb0f33d51fa107c96fd2bd3a71aaf564ec131e9d2bdf8700944f0ed8b170d7
USER root
RUN apk upgrade --no-cache && rm -f /etc/nginx/conf.d/default.conf /usr/share/nginx/html/*
COPY --from=build /app/dist/offboarding-fe/browser/ /usr/share/nginx/html/
COPY docker/default.conf.template /etc/nginx/templates/default.conf.template
COPY docker/security-headers.inc.template /etc/nginx/templates/security-headers.inc.template
COPY --chmod=755 docker/40-config-json.sh /docker-entrypoint.d/40-config-json.sh
# the template step writes the rendered files into conf.d (owned by the nginx user); the config.json step writes into the html directory
RUN chown -R 101:101 /usr/share/nginx/html /etc/nginx/conf.d
ENV NGINX_ENVSUBST_OUTPUT_DIR=/etc/nginx/conf.d \
    KEYCLOAK_URL=http://localhost:8483 \
    KEYCLOAK_REALM=simpl \
    KEYCLOAK_CLIENT_ID=offboarding-ui \
    API_BASE=/v1 \
    IDP_BASE=/tier1/v2
USER 101
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=3s --start-period=10s --retries=5 CMD wget -qO- http://localhost:8080/ >/dev/null || exit 1
