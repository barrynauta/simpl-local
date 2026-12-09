FROM alpine:3.22@sha256:49340b346798875b5592e5d420241f2f9cfba5f47e62ebb1446a1b34734e898f
RUN apk upgrade --no-cache && apk add --no-cache openssl python3
COPY gen.sh credid.py gen_stub_mappings.py /opt/certs/
ENTRYPOINT ["sh", "/opt/certs/gen.sh"]
