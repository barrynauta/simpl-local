# Build stage: node 24 is the current LTS line. Pinned by digest.
FROM node:24-slim@sha256:f3690d9da7fcdea20facb2f14f08cbd0f6e442164d8b4bae44f11e850597b48f AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

# Serve stage: nginx without root rights, listening on 8080. Pinned by digest.
FROM nginxinc/nginx-unprivileged:alpine@sha256:b5047b9b76845eac124358373c6852377c52e4b05834a47647e955dd91cb8f1e
USER root
COPY --from=build /app/dist /usr/share/nginx/html
COPY docker/default.conf.template /etc/nginx/templates/default.conf.template
COPY docker/40-config-json.sh /docker-entrypoint.d/40-config-json.sh
RUN apk upgrade --no-cache \
    && chmod 755 /docker-entrypoint.d/40-config-json.sh \
    && chown -R 101:101 /usr/share/nginx/html /etc/nginx/conf.d
USER 101
ENV NGINX_ENTRYPOINT_LOCAL_RESOLVERS=1 \
    OFFBOARDING_UI_ISSUER=http://localhost:8483/realms/simpl \
    OFFBOARDING_UI_CLIENT_ID=offboarding-ui
EXPOSE 8080
