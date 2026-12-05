# Offboarding UI (E109): Vue 3, Vite, TypeScript, PrimeVue unstyled, Tailwind; served by nginx.
FROM node:24-alpine@sha256:da569d43a16b0fb87cfd57abdbf55e8bf7175a19683ebca4328bbddb68061a4c AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build

FROM nginxinc/nginx-unprivileged:1.31-alpine3.24@sha256:b5047b9b76845eac124358373c6852377c52e4b05834a47647e955dd91cb8f1e
# security fixes over the pinned base (SECURITY-SCAN.md): current Alpine packages, curl removed (the healthcheck uses busybox wget)
USER root
RUN apk upgrade --no-cache && apk del --no-cache curl libcurl 2>/dev/null; true
USER 101
ENV OIDC_ISSUER=http://localhost:8483/realms/simpl \
    OIDC_ORIGIN=http://localhost:8483 \
    OIDC_CLIENT_ID=offboarding-ui \
    BACKEND_URL=http://backend:8080 \
    IDP_URL=http://stubs:8080/idp/tier1/v2/
COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template
COPY --chmod=0755 nginx/40-ui-config.sh /docker-entrypoint.d/40-ui-config.sh
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --retries=5 CMD wget -q -O /dev/null http://127.0.0.1:8080/healthz || exit 1
