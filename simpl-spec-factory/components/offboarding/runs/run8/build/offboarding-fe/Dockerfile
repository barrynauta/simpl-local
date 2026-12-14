# Off-boarding micro-frontend: build with Node, serve with unprivileged nginx on port 8080.
# Base images are pinned by digest (looked up 12 Dec 2026).

FROM node:24-alpine@sha256:0b019592717d952c939500c73f855a8441f7b6d0b9ad4b4cdcaf086c7de477c4 AS build
WORKDIR /app
COPY package.json yarn.lock ./
RUN yarn install --frozen-lockfile --non-interactive --network-timeout 600000 \
 && yarn cache clean
COPY angular.json tsconfig.json tsconfig.app.json webpack.config.js webpack.prod.config.js ./
COPY src ./src
RUN NG_CLI_ANALYTICS=false yarn build

FROM nginxinc/nginx-unprivileged:1.31-alpine@sha256:b5047b9b76845eac124358373c6852377c52e4b05834a47647e955dd91cb8f1e
USER root
RUN apk upgrade --no-cache \
 && rm -f /etc/nginx/conf.d/default.conf \
 && chown -R 101:101 /usr/share/nginx/html /etc/nginx/conf.d
COPY --chown=101:101 docker/default.conf.template /etc/nginx/templates/default.conf.template
COPY --chmod=0755 docker/40-config-json.sh /docker-entrypoint.d/40-config-json.sh
COPY --from=build --chown=101:101 /app/dist/offboarding-fe/ /usr/share/nginx/html/
USER 101
ENV KEYCLOAK_URL=http://localhost:8483 \
    KEYCLOAK_REALM=simpl \
    KEYCLOAK_CLIENT_ID=offboarding-ui \
    API_BASE=/v1 \
    IDP_BASE=/tier1/v2 \
    BACKEND_UPSTREAM=http://backend:8080 \
    IDP_UPSTREAM=http://stubs:8080 \
    NGINX_RESOLVER=127.0.0.11 \
    NGINX_ENVSUBST_FILTER=^(KEYCLOAK_URL|BACKEND_UPSTREAM|IDP_UPSTREAM|NGINX_RESOLVER)$
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --retries=5 CMD wget -q -O /dev/null http://127.0.0.1:8080/healthz || exit 1
