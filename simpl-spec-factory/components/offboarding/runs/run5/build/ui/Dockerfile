# Build stage
FROM node:24-alpine@sha256:c20202e30389495313c0525dea9595a486ff2b09dda6bdf40bf95706e2498a54 AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY index.html vite.config.ts tsconfig.json ./
COPY public ./public
COPY src ./src
RUN npm run build && rm -f dist/config.json

# Runtime stage: nginx as an unprivileged user, listening on 8080
FROM nginxinc/nginx-unprivileged:1.29-alpine@sha256:0c79d56aee561a1d81c63f00eee5fb5fe29279560cdc55e91425133104c7fbe6
USER root
RUN apk upgrade --no-cache
USER 101
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --chmod=0755 docker/40-ui-config.sh /docker-entrypoint.d/40-ui-config.sh
COPY --from=build /app/dist /usr/share/nginx/html
ENV UI_ISSUER=http://localhost:8483/realms/simpl \
    UI_CLIENT_ID=offboarding-ui \
    UI_API_BASE=/v1 \
    UI_IDP_BASE=/tier1/v2
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --retries=5 CMD wget -q -O /dev/null http://127.0.0.1:8080/healthz || exit 1
