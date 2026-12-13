# Stubs of the Identity Provider, the Authentication Provider and the Vocabulary Manager (D41, D42).
FROM nginx:1.29-alpine@sha256:5616878291a2eed594aee8db4dade5878cf7edcb475e59193904b198d9b830de
RUN apk upgrade --no-cache
COPY nginx.conf /etc/nginx/nginx.conf
COPY idp /stubs/idp
COPY authp /stubs/authp
USER nginx
EXPOSE 8080
HEALTHCHECK --interval=5s --timeout=3s --retries=10 CMD wget -q -O /dev/null http://127.0.0.1:8080/health || exit 1
