FROM python:3.13-alpine@sha256:2dafa4c95926379dcc636436837cce19e084c7c42cf65f141e011529febca06e
# The stubs need only the standard library: pip and its vendored packages are removed (SECURITY-SCAN.md)
RUN apk upgrade --no-cache \
    && rm -rf /usr/local/lib/python3.13/site-packages/pip /usr/local/lib/python3.13/site-packages/pip-* \
        /usr/local/lib/python3.13/ensurepip /usr/local/bin/pip* \
    && adduser -S -D stub
COPY stubs.py /app/stubs.py
USER stub
EXPOSE 8080
CMD ["python", "-u", "/app/stubs.py"]
