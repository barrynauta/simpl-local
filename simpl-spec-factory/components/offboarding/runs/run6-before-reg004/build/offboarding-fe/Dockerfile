# syntax=docker/dockerfile:1
# Build stage: Node 22 (pinned by digest), yarn through corepack.
FROM node@sha256:4e5e4d771c83a7427bf92fa7706b43a3bb0e0374ff2583319a4af2e46e05e694 AS build
WORKDIR /app
RUN corepack enable && corepack prepare yarn@1.22.22 --activate
COPY package.json yarn.lock ./
RUN yarn install --frozen-lockfile --ignore-engines --network-timeout 600000
COPY angular.json tsconfig.json tsconfig.app.json ./
COPY src ./src
RUN yarn build

# Runtime stage: nginx unprivileged on alpine (pinned by digest).
FROM nginxinc/nginx-unprivileged@sha256:b5047b9b76845eac124358373c6852377c52e4b05834a47647e955dd91cb8f1e
# Pull in Alpine security fixes released after the pinned base digest.
USER root
RUN apk --no-cache upgrade && apk --no-cache version -l "<"
COPY --chown=101:101 docker/default.conf /etc/nginx/conf.d/default.conf
COPY --chown=101:101 --from=build /app/dist/offboarding-fe/browser /usr/share/nginx/html
COPY --chown=101:101 docker/config.json /usr/share/nginx/html/config.json
# Run as the unprivileged nginx user (uid 101). Port 80 stays reachable because the
# container runtime sets net.ipv4.ip_unprivileged_port_start=0 for the container.
USER 101:101
EXPOSE 80
HEALTHCHECK --interval=10s --timeout=3s --start-period=5s --retries=3 \
  CMD wget -q -O /dev/null http://127.0.0.1:80/ || exit 1
