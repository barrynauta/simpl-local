"""Seed the store with 10,000 onboarding requests before the load test (D76, Q1).

The seed is part of the test suite, never of the image. It goes straight into
PostgreSQL through a psql command given in LOAD_PSQL, for example

    LOAD_PSQL='docker exec -i onboarding-db psql -U onboarding -d onboarding -At'

It introspects the schema instead of assuming table names: the request table is the
table that has the columns 'organization' and 'contact_email' (or 'contactemail').
One existing row in a final state (APPROVED or REJECTED) is cloned N times with a new
id and organisation name 'Load seed <n>'. A final-state clone never expires and is
never touched by the jobs of D12. Columns that hold an owner reference are set to a
fixed seed owner, so the clones do not count against the 10 requests of a real test
user (D15 stays unchanged); if no owner column is found the seed stops. Child rows
(documents, comments) are not cloned; reads of the clones return the request itself.

The generated SQL is written to load/seed.generated.sql (for review) and then run, and
the row count is checked afterwards. Without LOAD_PSQL the seed fails (exit 2): Q1
asks for 10,000 requests in the store (D76), so a run without them is not a Q1 run."""
import os
import re
import shlex
import subprocess
import sys

TARGET = int(os.environ.get("LOAD_SEED_COUNT", "10000"))
PSQL = os.environ.get("LOAD_PSQL")
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "seed.generated.sql")
SEED_OWNER_UUID = "5eed0000-0000-4000-8000-000000000000"
OWNER_HINT = re.compile(r"^(owner[a-z_]*|[a-z_]*_sub|sub|applicant_id|user_id|created_by)$", re.I)


def psql(sql):
    cmd = shlex.split(PSQL)
    res = subprocess.run(cmd, input=sql, capture_output=True, text=True, timeout=600)
    if res.returncode != 0:
        raise SystemExit("psql failed: %s" % res.stderr.strip()[:500])
    return [line for line in res.stdout.splitlines() if line.strip()]


def main():
    if not PSQL:
        print("seed: LOAD_PSQL is not set; Q1 needs %d seeded requests (D76)" % TARGET, file=sys.stderr)
        return 2
    rows = psql("SELECT table_schema||'.'||table_name FROM information_schema.columns "
                "WHERE column_name IN ('organization') AND table_schema NOT IN ('pg_catalog','information_schema') "
                "INTERSECT SELECT table_schema||'.'||table_name FROM information_schema.columns "
                "WHERE column_name IN ('contact_email','contactemail');")
    if not rows:
        raise SystemExit("seed: no table with organization and contact_email found")
    table = rows[0].strip()
    schema, name = table.split(".", 1)
    cols = [line.split("|") for line in psql(
        "SELECT column_name, data_type FROM information_schema.columns WHERE table_schema='%s' "
        "AND table_name='%s' ORDER BY ordinal_position;" % (schema, name))]
    count = int(psql("SELECT count(*) FROM %s;" % table)[0])
    missing = TARGET - count
    if missing <= 0:
        print("seed: %s already holds %d rows" % (table, count))
        return 0
    status_cols = [c for c, _ in cols if c.lower() in ("status", "status_value", "request_status")]
    if not status_cols:
        raise SystemExit("seed: no status column found in %s; cannot pick a final-state row" % table)
    final = "%s::text IN ('APPROVED','REJECTED')" % ('"%s"' % status_cols[0])
    if int(psql("SELECT count(*) FROM %s WHERE %s;" % (table, final))[0]) == 0:
        raise SystemExit("seed: %s holds no APPROVED or REJECTED row; run the behave suite or approve one first"
                         % table)
    select = []
    owners = []
    for col, dtype in cols:
        qc = '"%s"' % col
        if col == "id":
            select.append("gen_random_uuid()" if dtype == "uuid" else "gen_random_uuid()::text")
        elif col == "organization":
            select.append("'Load seed ' || g")
        elif OWNER_HINT.search(col) and dtype in ("uuid", "character varying", "text"):
            select.append("'%s'%s" % (SEED_OWNER_UUID, "::uuid" if dtype == "uuid" else ""))
            owners.append(col)
        else:
            select.append("t.%s" % qc)
    if not owners:
        raise SystemExit("seed: no owner column found in %s; the clones would count against a real user (D15)"
                         % table)
    collist = ", ".join('"%s"' % c for c, _ in cols)
    sql = ("BEGIN;\nINSERT INTO %s (%s)\nSELECT %s\nFROM (SELECT * FROM %s WHERE %s LIMIT 1) t, "
           "generate_series(1, %d) g;\nCOMMIT;\n"
           % (table, collist, ", ".join(select), table, final, missing))
    with open(OUT, "w") as fh:
        fh.write(sql)
    psql(sql)
    now = int(psql("SELECT count(*) FROM %s;" % table)[0])
    if now < TARGET:
        raise SystemExit("seed: %s holds %d rows after seeding, expected %d" % (table, now, TARGET))
    print("seed: added %d rows to %s (now %d; owner columns replaced: %s)" % (missing, table, now, ", ".join(owners)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
