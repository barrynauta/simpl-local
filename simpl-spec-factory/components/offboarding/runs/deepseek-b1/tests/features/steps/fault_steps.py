"""Faults through the stack (E108, D118, D125). Every step that breaks something registers its repair."""
import time

from behave import step, then, use_step_matcher

from lib import config, docker_ctl, helpers
from lib.helpers import participant

use_step_matcher("re")
P = r"(?P<name>[PQG])"


def restore(role, url=None):
    def undo():
        if not docker_ctl.is_running(role):
            docker_ctl.start(role)
        if role == "postgres":
            docker_ctl.wait_postgres()
        if url:
            docker_ctl.wait_api(url)
    return undo


@step(r"the lock-test backend is killed")
def kill_locktest(context):
    context.cleanups.append(restore("locktest", config.LOCK_TTL_API_URL))
    docker_ctl.kill("locktest")


@step(r"the lock-test backend is started again and answers")
def start_locktest(context):
    docker_ctl.start("locktest")
    docker_ctl.wait_api(config.LOCK_TTL_API_URL)


@step(r"Kafka is stopped")
def stop_kafka(context):
    from lib.kafka_reader import notifications
    notifications.start()

    def undo():
        if not docker_ctl.is_running("kafka"):
            docker_ctl.start("kafka")
            time.sleep(10)
    context.cleanups.append(undo)
    docker_ctl.stop("kafka")


@step(r"Kafka is started again")
def start_kafka(context):
    """Returns once the broker answers, so that time limits count from then."""
    from kafka import KafkaConsumer
    docker_ctl.start("kafka")

    def ready():
        try:
            consumer = KafkaConsumer(bootstrap_servers=config.KAFKA_BOOTSTRAP)
            try:
                return consumer.topics() is not None
            finally:
                consumer.close()
        except Exception:
            return False
    helpers.wait_until(ready, 60, "the Kafka broker to answer again")


@step(r"the store is stopped")
def stop_store(context):
    context.cleanups.append(restore("postgres", config.API_URL))
    docker_ctl.stop("postgres", 3)


@step(r"the store is started again")
def start_store(context):
    docker_ctl.start("postgres")
    docker_ctl.wait_postgres()
    time.sleep(3)


@step(r"the store holds (?P<n>\d+) older open attempts whose participant the Identity Provider does not know")
def open_attempts(context, n):
    """Starts n off-boardings that hang on the last step, kills the backend, then makes the
    Identity Provider forget those participants. The stubs stay until the suite ends."""
    calls, made = [], []
    for i in range(int(n)):
        p = helpers.new_participant(context, f"X{i}")
        p.put["OFFBOARDED"] = ("always_delay", 90000)
        p.apply()
        made.append(p)
    for i in range(int(n)):
        calls.append(helpers.offboard_in_background(context, f"X{i}", base=config.LOCK_TTL_API_URL))
    helpers.wait_until(lambda: all(helpers.status_puts(context, p.name, "OFFBOARDED") for p in made), 60,
                       "every setup attempt reached PUT OFFBOARDED")
    context.cleanups.append(restore("locktest", config.LOCK_TTL_API_URL))
    docker_ctl.kill("locktest")
    context.background = None
    for p in made:
        p.exists = False
        p.keep_stubs = True
        p.apply()
    ended = set()
    for value, _ in docker_ctl.log_records(context.started):
        for rec in helpers.find_key(value, "offboarding"):
            if isinstance(rec, dict):
                ended.add((rec.get("participant") or {}).get("id"))
    still_open = [p for p in made if p.id not in ended]
    assert len(still_open) > 20, \
        f"setup failed: only {len(still_open)} of {len(made)} attempts have no end entry, more than 20 are needed"
    docker_ctl.start("locktest")
    docker_ctl.wait_api(config.LOCK_TTL_API_URL)
    # let the locks of these attempts expire, so that every round of the recovery job picks them up
    time.sleep(25)
    helpers.reset_marks(context)


# ---- database ---------------------------------------------------------------
@then(r"the database refuses UPDATE and DELETE on the attempt entries to the application role")
def grants(context):
    for table in ("attempt_start", "attempt_end"):
        found = docker_ctl.psql(config.POSTGRES_OWNER_USER,
                                "SELECT table_schema || '|' || column_name FROM information_schema.columns "
                                f"WHERE table_name = '{table}' ORDER BY ordinal_position LIMIT 1;")
        assert found.returncode == 0 and found.stdout.strip(), f"table {table} not found: {found.stderr[:300]}"
        schema, column = found.stdout.strip().split("|")
        for sql in (f'UPDATE "{schema}"."{table}" SET "{column}" = "{column}" WHERE false;',
                    f'DELETE FROM "{schema}"."{table}" WHERE false;'):
            p = docker_ctl.psql(config.POSTGRES_APP_USER, sql)
            assert p.returncode != 0 and "permission denied" in p.stderr, \
                f"the application role may run: {sql} ({p.stdout} {p.stderr[:200]})"


@step(r"the database is dumped, dropped, created again and restored from the dump")
def backup_restore(context):
    pg = docker_ctl.name("postgres")
    dump = docker_ctl.run("exec", pg, "pg_dump", "-U", config.POSTGRES_OWNER_USER, "-d", config.POSTGRES_DB,
                          timeout=180).stdout
    assert "attempt" in dump, "the dump holds no attempt tables"
    admin = docker_ctl.run("exec", pg, "printenv", "POSTGRES_USER", check=False).stdout.strip() or "postgres"
    init = docker_ctl.run("exec", pg, "sh", "-c", "cat /docker-entrypoint-initdb.d/*.sql", check=False).stdout
    at = init.upper().find("CREATE DATABASE")
    if at >= 0:
        create = init[at:]
    else:
        create = f"CREATE DATABASE {config.POSTGRES_DB} OWNER {config.POSTGRES_OWNER_USER};\n"

    def database_there():
        p = docker_ctl.psql(admin, f"SELECT 1 FROM pg_database WHERE datname = '{config.POSTGRES_DB}';", "postgres")
        return p.stdout.strip() == "1"

    def undo():
        # only needed when the scenario failed half way: make sure there is a database with the data
        if not database_there():
            docker_ctl.psql(admin, create, "postgres")
            docker_ctl.psql(config.POSTGRES_OWNER_USER, dump)
            for role in ("backend", "locktest"):
                docker_ctl.run("restart", docker_ctl.name(role))
    context.cleanups.append(undo)
    for role in ("backend", "locktest"):
        docker_ctl.stop(role)
    context.cleanups.append(restore("backend", config.API_URL))
    context.cleanups.append(restore("locktest", config.LOCK_TTL_API_URL))
    p = docker_ctl.psql(admin, f"DROP DATABASE {config.POSTGRES_DB} WITH (FORCE);\n", "postgres")
    assert p.returncode == 0, f"drop: {p.stderr[:500]}"
    p = docker_ctl.run("exec", "-i", pg, "psql", "-U", admin, "-d", "postgres", "-v", "ON_ERROR_STOP=0",
                       input_text=create, check=False)
    assert database_there(), f"the database was not created again: {p.stderr[:600]}"
    p = docker_ctl.run("exec", "-i", pg, "psql", "-U", config.POSTGRES_OWNER_USER, "-d", config.POSTGRES_DB,
                       "-v", "ON_ERROR_STOP=0", input_text=dump, check=False, timeout=180)
    assert p.returncode == 0, f"restore: {p.stderr[:600]}"
    for role in ("backend", "locktest"):
        docker_ctl.start(role)
    docker_ctl.wait_api(config.API_URL)
    docker_ctl.wait_api(config.LOCK_TTL_API_URL)


@step(r"the backend is asked to stop with SIGTERM and exits within 20 seconds")
def sigterm(context):
    context.cleanups.append(restore("backend", config.API_URL))
    started = time.time()
    docker_ctl.stop("backend", 30)
    took = time.time() - started
    code = docker_ctl.run("inspect", "-f", "{{.State.ExitCode}}", docker_ctl.name("backend")).stdout.strip()
    assert took <= 21.5 and code != "137", f"stopped after {took:.1f} s with exit code {code}"


@step(r"the backend is started again and answers")
def start_backend(context):
    docker_ctl.start("backend")
    docker_ctl.wait_api(config.API_URL)


use_step_matcher("parse")


use_step_matcher("re")


@step(r"the backend is killed")
def kill_backend(context):
    context.cleanups.append(restore("backend", config.API_URL))
    docker_ctl.kill("backend")


@then(r"less than (?P<s>\d+) seconds have passed since the background off-boarding started")
def lock_still_young(context, s):
    passed = time.time() - context.background_started
    assert passed < int(s), f"{passed:.0f} s have passed: the lock may have expired, the check proves nothing"


@then(r"the background off-boarding is still running, so the lock is held")
def still_running(context):
    assert context.background.thread.is_alive(), "the first attempt had already ended: the lock was not held"


use_step_matcher("parse")


use_step_matcher("re")


@step(r"the lock-test backend is stopped for this scenario")
def stop_locktest(context):
    context.cleanups.append(restore("locktest", config.LOCK_TTL_API_URL))
    docker_ctl.stop("locktest")


use_step_matcher("parse")
