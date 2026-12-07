FROM python:3.14-alpine@sha256:5862d971d1f0ae26b258cefa4e893556b1d3aba81bd2ff30888704ad378bab67
RUN apk add --no-cache openssl && apk upgrade --no-cache && python3 -m pip uninstall -y pip setuptools wheel 2>/dev/null; rm -rf /usr/local/lib/python3*/ensurepip
COPY gen.sh gen.py /opt/certs/
ENTRYPOINT ["/bin/sh", "/opt/certs/gen.sh"]
