FROM python:3.14-alpine@sha256:5862d971d1f0ae26b258cefa4e893556b1d3aba81bd2ff30888704ad378bab67
# The stubs use the standard library only, so pip and its vendored packages are removed.
RUN apk upgrade --no-cache && python -m pip uninstall -y pip && adduser -D -u 10001 stub
WORKDIR /app
COPY stubs.py .
USER 10001
EXPOSE 8080
HEALTHCHECK --interval=5s --timeout=3s --retries=10 CMD wget -qO- http://127.0.0.1:8080/health || exit 1
CMD ["python", "-u", "stubs.py"]
