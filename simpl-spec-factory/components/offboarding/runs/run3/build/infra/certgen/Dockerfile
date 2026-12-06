FROM alpine:3.21@sha256:bc21487101ae47172509130ee1092cc273a831968d64b617776d1f69c81e42ab
RUN apk upgrade --no-cache && apk add --no-cache openssl python3
COPY gen.sh gen.py /opt/certgen/
ENTRYPOINT ["sh", "/opt/certgen/gen.sh"]
