# Test-only socat sidecar (D60) with the Alpine security fixes applied on top of the pinned base.
FROM alpine/socat:latest@sha256:c95c67c1b4860a195bb2ea1351cb8388e1ec1bf4636633ccac7e0d19661ed5fe
USER root
RUN apk upgrade --no-cache
USER nobody
