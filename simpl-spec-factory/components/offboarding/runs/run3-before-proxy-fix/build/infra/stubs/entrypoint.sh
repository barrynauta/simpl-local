#!/bin/bash
# Renders the default mappings (injecting the agent-default credentialId from the
# certs volume) and then starts WireMock through the stock entrypoint.
set -e
cred=""
if [ -f /certs/credential-ids.json ]; then
  cred=$(grep -o '"agent-default.example": *"[^"]*"' /certs/credential-ids.json | sed 's/.*: *"\(.*\)"/\1/')
fi
if [ -z "$cred" ]; then
  echo "WARNING: agent-default.example credentialId not found in /certs/credential-ids.json" >&2
  cred="zMissingAgentDefaultCredentialId"
fi
mkdir -p /home/wiremock/mappings
for f in /opt/offb/mappings/*.json; do
  sed "s/__AGENT_DEFAULT_CRED__/${cred}/g" "$f" > "/home/wiremock/mappings/$(basename "$f")"
done
exec /docker-entrypoint.sh "$@"
