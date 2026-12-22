#!/bin/sh
# Gives the Bridge its policy and its token. Runs once per start of the stack; repeating it changes nothing.
set -eu
bao policy write dome-bridge /init/bridge-policy.hcl
if ! BAO_TOKEN="$BRIDGE_TOKEN" bao token lookup >/dev/null 2>&1; then
  bao token create -id="$BRIDGE_TOKEN" -policy=dome-bridge -orphan -period=768h >/dev/null
fi
echo "The Bridge has its policy and token"
