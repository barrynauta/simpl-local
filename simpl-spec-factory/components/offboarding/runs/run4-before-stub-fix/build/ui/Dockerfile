# Build stage
FROM node:22-alpine@sha256:4e5e4d771c83a7427bf92fa7706b43a3bb0e0374ff2583319a4af2e46e05e694 AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY index.html vite.config.ts tsconfig.json ./
COPY src ./src
RUN npx vite build

# Serve stage
FROM nginx:1-alpine@sha256:7fc0fb4af7bf006aeb31aea88069976060f8f0a0a86b667126742cc17f4e31ae
RUN apk upgrade --no-cache
COPY --from=build /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/nginx.conf
COPY default.conf.template /etc/nginx/offb/default.conf.template
COPY entrypoint.sh /docker-entrypoint.d/40-offb-ui.sh
RUN rm -f /etc/nginx/conf.d/default.conf \
 && chmod 755 /docker-entrypoint.d/40-offb-ui.sh \
 && chown -R nginx:nginx /usr/share/nginx/html /etc/nginx/conf.d /var/cache/nginx /etc/nginx/offb
ENV KEYCLOAK_URL=http://localhost:8483 \
    KEYCLOAK_REALM=simpl \
    KEYCLOAK_CLIENT_ID=offboarding-ui \
    API_BASE=/v1 \
    IDP_BASE=/tier1/v2
USER nginx
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --retries=5 CMD wget -q -O /dev/null http://127.0.0.1:8080/healthz || exit 1
