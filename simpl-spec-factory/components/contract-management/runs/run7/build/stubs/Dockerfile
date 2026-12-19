FROM python:3.13-alpine@sha256:2dafa4c95926379dcc636436837cce19e084c7c42cf65f141e011529febca06e
RUN apk upgrade --no-cache && pip uninstall -y pip setuptools wheel 2>/dev/null; rm -rf /usr/local/lib/python3.13/ensurepip && adduser -S -D stub
WORKDIR /app
COPY stubs.py .
USER stub
EXPOSE 8080
CMD ["python", "-I", "/app/stubs.py"]
