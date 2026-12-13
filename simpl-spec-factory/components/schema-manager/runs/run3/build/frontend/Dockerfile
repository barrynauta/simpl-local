# Schema Manager UI. Stage 1 builds the Vue application; stage 2 serves it with nginx and proxies /v1 to the backend.
FROM node:24-alpine@sha256:0b019592717d952c939500c73f855a8441f7b6d0b9ad4b4cdcaf086c7de477c4 AS build
WORKDIR /src
COPY package.json package-lock.json .npmrc ./
RUN npm ci --no-audit --no-fund
COPY index.html vite.config.ts tsconfig.json env.d.ts ./
COPY src src
RUN npx vite build

FROM nginx:1.29-alpine@sha256:5616878291a2eed594aee8db4dade5878cf7edcb475e59193904b198d9b830de
RUN apk upgrade --no-cache && rm -rf /usr/share/nginx/html/*
COPY nginx.conf /etc/nginx/nginx.conf
COPY templates /etc/nginx/templates
RUN install -d -o nginx -g nginx /tmp/nginx-conf
# Runtime settings (MACH-07): the nginx entrypoint renders templates/ with these values at start.
ENV NGINX_ENVSUBST_OUTPUT_DIR=/tmp/nginx-conf \
    BACKEND_URL=http://backend:8080 \
    KEYCLOAK_URL=http://localhost:8293 \
    KEYCLOAK_REALM=simpl \
    KEYCLOAK_CLIENT_ID=schema-manager-ui
COPY --from=build /src/dist /usr/share/nginx/html
USER nginx
EXPOSE 8080
HEALTHCHECK --interval=5s --timeout=3s --retries=20 CMD wget -q -O /dev/null http://127.0.0.1:8080/healthz || exit 1
