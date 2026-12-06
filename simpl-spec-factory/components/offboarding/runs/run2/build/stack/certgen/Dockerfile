FROM python:3.13-alpine@sha256:9ef1a599f863231c3d91e941389bfdc4a2d6070557243d54df1a4e57015b960e
# OS upgrade and no pip or setuptools at run time (Trivy findings in their vendored libraries)
RUN apk upgrade --no-cache && apk add --no-cache openssl \
    && rm -rf /usr/local/lib/python3.13/site-packages/pip* /usr/local/lib/python3.13/site-packages/setuptools* /usr/local/bin/pip* \
    && adduser -D -u 10001 certgen \
    && mkdir -p /pki /stubmaps /agentmaps && chown 10001 /pki /stubmaps /agentmaps
COPY gen.py /opt/certgen/gen.py
USER 10001
ENTRYPOINT ["python3", "-I", "/opt/certgen/gen.py", "/pki"]
