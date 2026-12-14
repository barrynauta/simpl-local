#!/usr/bin/env python3
"""Migrates upstream auth_onboarding into the build's schema in auth_onboarding_mig (same Postgres, container simpl-full-postgres-1).

usage: migrate.py            (the build must have run Flyway on auth_onboarding_mig once and be stopped: swap.sh on with SWAP_DB, then docker stop)
Steps: 1. Keycloak (admin API on 127.0.0.1:52180) gives the user id of every upstream applicant username in realm onboarding,
       2. migrate.sql runs in auth_onboarding_mig with that map as a temp table (reads the source over dblink, source is never written),
       3. counts of what has no place in the build's schema.
"""
import json, os, subprocess, sys, urllib.parse, urllib.request

HERE = os.path.dirname(os.path.abspath(__file__))
PG = ["docker", "exec", "-i", "simpl-full-postgres-1", "psql", "-U", "postgres", "-v", "ON_ERROR_STOP=1"]
KC = "http://localhost:52180"


def psql(db, sql, at=True):
    r = subprocess.run(PG + ["-d", db] + (["-At"] if at else []), input=sql.encode(), capture_output=True)
    if r.returncode:
        sys.exit(r.stderr.decode())
    return r.stdout.decode()


def kc_token():
    data = urllib.parse.urlencode({"client_id": "admin-cli", "username": "admin", "password": "admin", "grant_type": "password"}).encode()
    return json.load(urllib.request.urlopen(KC + "/realms/master/protocol/openid-connect/token", data))["access_token"]


tok = kc_token()
usernames = [u for u in psql("auth_onboarding", "select username from onboarding_applicant order by 1").split("\n") if u]
rows, missing = [], []
for u in usernames:
    q = urllib.parse.urlencode({"username": u, "exact": "true"})
    req = urllib.request.Request(f"{KC}/admin/realms/onboarding/users?{q}", headers={"Authorization": "Bearer " + tok})
    found = json.load(urllib.request.urlopen(req))
    if found:
        rows.append((u, found[0]["id"]))
    else:
        missing.append(u)
print(f"applicants: {len(usernames)} upstream, {len(rows)} found in Keycloak realm onboarding, {len(missing)} not found {missing}")

lit = lambda s: "'" + s.replace("'", "''") + "'"
pre = "CREATE TEMP TABLE applicant_map (username text primary key, kc_id text);\n"
if rows:
    pre += "INSERT INTO applicant_map VALUES " + ",".join(f"({lit(u)},{lit(i)})" for u, i in rows) + ";\n"
sql = pre + open(os.path.join(HERE, "migrate.sql")).read()
print(psql("auth_onboarding_mig", sql, at=False))

print("not carried over (no place in the build's schema):")
for t in ("event_log", "shedlock", "databasechangelog"):
    print(f"  {t}: {psql('auth_onboarding', f'select count(*) from {t}').strip()} rows")
