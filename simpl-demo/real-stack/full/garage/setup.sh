#!/usr/bin/env bash
# Idempotent: layout, buckets provider-bucket and consumer-bucket, the fixed test key, and a sample file weather.csv in provider-bucket.
set -euo pipefail
cd "$(dirname "$0")/.."
C=$(docker compose ps -q garage); [ -n "$C" ] || { echo "garage is not running: add docker-compose.garage.yml to COMPOSE_FILE, docker compose up -d garage"; exit 1; }
g() { docker exec "$C" /garage "$@" 2>/dev/null; }
KEY=GK00000000000000000000de01; SEC=0000000000000000000000000000000000000000000000000000000000000de1
for i in $(seq 1 30); do g status >/dev/null && break; sleep 1; done
NODE=$(g status | awk '/^[0-9a-f]{16}/{print $1; exit}')
if g status | grep -q "NO ROLE ASSIGNED"; then g layout assign -z dc1 -c 1G "$NODE" >/dev/null; g layout apply --version 1 >/dev/null; fi
g key info "$KEY" >/dev/null || g key import --yes -n demo-key "$KEY" "$SEC" >/dev/null
for b in provider-bucket consumer-bucket; do g bucket info $b >/dev/null || g bucket create $b >/dev/null; g bucket allow --read --write --owner $b --key "$KEY" >/dev/null; done
NET=$(docker inspect -f '{{range $k,$v := .NetworkSettings.Networks}}{{$k}} {{end}}' "$C" | awk '{print $1}')
docker run --rm --network "$NET" -e AWS_ACCESS_KEY_ID=$KEY -e AWS_SECRET_ACCESS_KEY=$SEC -e AWS_DEFAULT_REGION=us-east-1 --entrypoint sh amazon/aws-cli:latest -c \
  'printf "station,date,temp_c\nUccle,2026-12-11,6.4\nOstend,2026-12-11,7.9\n" > /tmp/weather.csv && aws --endpoint-url http://garage.simpl.test:3900 s3 cp /tmp/weather.csv s3://provider-bucket/weather.csv >/dev/null'
g bucket list | grep -E "provider-bucket|consumer-bucket" | awk '{print "bucket", $3}'; echo "garage ready: key $KEY, sample s3://provider-bucket/weather.csv"
