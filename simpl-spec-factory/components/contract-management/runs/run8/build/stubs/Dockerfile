FROM python:3.13-alpine@sha256:9ef1a599f863231c3d91e941389bfdc4a2d6070557243d54df1a4e57015b960e
# The stub uses only the standard library: pip and setuptools are removed (their vendored libraries carry CVEs),
# and Alpine packages are upgraded at build time (SECURITY-SCAN.md).
RUN apk upgrade --no-cache \
    && (apk del --no-cache ssl_client >/dev/null 2>&1 || true) \
    && python -m pip uninstall -y pip setuptools wheel >/dev/null 2>&1 || true \
    && rm -rf /usr/local/lib/python3.13/ensurepip /root/.cache
WORKDIR /app
COPY stub.py /app/stub.py
USER nobody
EXPOSE 8080
CMD ["python", "-u", "/app/stub.py"]
