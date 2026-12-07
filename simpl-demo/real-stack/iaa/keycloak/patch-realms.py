#!/usr/bin/env python3
"""Derive the two realm import files from authority-iaa-chart v1.9.25 (charts/data/keycloak/*.json).

  authority-realm.json   PATCHED: the notary login of the real chart runs the Simpl Keycloak plugin
                         (attribute-authenticator) which calls Authentication Provider -> OpenBao.
                         That chain is not part of phase A. Changes:
                           1. browserFlow and directGrantFlow point to the built-in flows 'browser' and 'direct grant'
                           2. client frontend-cli: the plugin-filled scopes dsRoles, dsAttributes, dsParticipantId, dsPublicKey are
                              replaced by a realm-role mapper to the claim 'client-roles', the same mapper the
                              onboarding realm already has on frontend-cli ('roles-mapper')
  onboarding-realm.json  unchanged copy
Usage: patch-realms.py <authority.json> <onboarding.json> <outdir>
"""
import json, sys

src_auth, src_onb, out = sys.argv[1:4]
a = json.load(open(src_auth))
a["browserFlow"] = "browser"
a["directGrantFlow"] = "direct grant"
for c in a["clients"]:
    if c["clientId"] == "frontend-cli":
        c["defaultClientScopes"] = [s for s in c["defaultClientScopes"]
                                    if s not in ("dsRoles", "dsAttributes", "dsParticipantId", "dsPublicKey")]
        c["protocolMappers"] = [m for m in c.get("protocolMappers", []) if m["name"] != "roles-mapper"] + [{
            "name": "roles-mapper", "protocol": "openid-connect",
            "protocolMapper": "oidc-usermodel-realm-role-mapper", "consentRequired": False,
            "config": {"multivalued": "true", "userinfo.token.claim": "true", "id.token.claim": "true",
                       "access.token.claim": "true", "claim.name": "client-roles", "jsonType.label": "String"}}]
json.dump(a, open(out + "/authority-realm.json", "w"), indent=1)
json.dump(json.load(open(src_onb)), open(out + "/onboarding-realm.json", "w"), indent=1)
