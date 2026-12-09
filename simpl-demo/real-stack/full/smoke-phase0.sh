#!/bin/bash
# Phase 0 smoke test (plan section 4): proxy, local CA, names, postgres, kafka, redis, OpenBao. Prints ALL CHECKS PASSED.
cd "$(dirname "$0")"
. ./lib.sh

# wait for the stack
for _ in $(seq 1 60); do
  [ "$(docker compose ps --format '{{.Health}}' 2>/dev/null | grep -c healthy)" -ge 6 ] && break; sleep 3
done
[ "$(docker compose ps -a --format '{{.Name}} {{.State}} {{.ExitCode}}' | grep -E 'certgen|openbao-seed' | grep -c 'exited 0')" = 2 ] || sleep 5

# 1. TLS and names from the Mac (curl --resolve, CA from certs/ca.crt)
check "Mac: https://$T1/__proxy/health answers ok through the local CA" eq "$(hc $T1H https://$T1/__proxy/health)" ok
check "Mac: the server certificate lists all 19 simpl.test names" eq "$(openssl x509 -in certs/server.crt -noout -ext subjectAltName | grep -o 'simpl\.test' | wc -l | tr -d ' ')" 19
check "Mac: a client without the CA refuses the certificate (curl exit 60)" bash -c "curl -sS -m 10 -o /dev/null --resolve $T1H:8443:127.0.0.1 https://$T1/__proxy/health; [ \$? = 60 ]"

# 2. from a container on the network (the alias on the proxy)
check "container: curl https://$T1/__proxy/health with the CA answers ok" \
  eq "$(in_net -v "$FULLDIR/certs/ca.crt:/ca.crt:ro" alpine/curl:latest -sS -m 15 --cacert /ca.crt https://$T1/__proxy/health)" ok
PROXY_IP=$(docker inspect -f '{{(index .NetworkSettings.Networks "'$NET'").IPAddress}}' simpl-full-proxy-1)
check "container: $T1H resolves to the proxy ($PROXY_IP)" \
  eq "$(in_net alpine/curl:latest getent hosts $T1H | awk '{print $1}')" "$PROXY_IP"

# 3. a JVM container fetches the URL with the CA in its truststore, and fails without it
JV="eclipse-temurin:21-jdk-alpine"
JVMRUN() { in_net -v "$FULLDIR/certs:/c:ro" -v "$FULLDIR/smoke-helpers:/h:ro" --platform linux/amd64 "$JV" "$@"; }
check "JVM: Fetch.java with the local CA in cacerts gets 200 ok" \
  eq "$(JVMRUN java -Djavax.net.ssl.trustStore=/c/cacerts -Djavax.net.ssl.trustStorePassword=changeit /h/Fetch.java https://$T1/__proxy/health 2>&1 | tail -1)" "200 ok"
check "JVM: the same call with the default truststore fails (PKIX)" \
  bash -c "JV=$JV; docker run --rm --network $NET -v '$FULLDIR/smoke-helpers:/h:ro' --platform linux/amd64 \$JV java /h/Fetch.java https://$T1/__proxy/health 2>&1 | grep -qi 'PKIX\|unable to find valid certification'"

# 4. tls.authority resolves to a container, not the proxy (plan: Tier 2 must bypass the proxy)
# Once phase 1 runs, the real Tier 2 gateway owns the name tls.authority..., so the probe uses a sibling name (same pattern, same rule).
TLSN=tls.authority.auth.simpl.test
[ "$(docker inspect -f '{{.State.Running}}' simpl-full-tier2-gateway-1 2>/dev/null)" = true ] && TLSN=tls.probe.auth.simpl.test
docker rm -f full-t2-probe >/dev/null 2>&1
docker run -d --name full-t2-probe --network "$NET" --network-alias $TLSN busybox:1.36 sleep 60 >/dev/null
PROBE_IP=$(docker inspect -f '{{(index .NetworkSettings.Networks "'$NET'").IPAddress}}' full-t2-probe)
TLS_IP=$(in_net alpine/curl:latest getent hosts $TLSN | awk '{print $1}')
check "container: $TLSN resolves to the probe container ($PROBE_IP)" eq "$TLS_IP" "$PROBE_IP"
check "container: $TLSN does not resolve to the proxy" bash -c "[ '$TLS_IP' != '$PROXY_IP' ]"
docker rm -f full-t2-probe >/dev/null 2>&1

# 5. OpenBao seeded
bao() { docker exec -e BAO_ADDR=http://127.0.0.1:8200 -e BAO_TOKEN=root simpl-full-openbao-1 bao "$@"; }
check "OpenBao: secret/auth-keycloak admin is seeded" eq "$(bao kv get -mount=secret -field=admin auth-keycloak)" admin
check "OpenBao: secret/auth-ejbca keystorepass is seeded" eq "$(bao kv get -mount=secret -field=keystorepass auth-ejbca)" changeit
check "OpenBao: secret/auth-postgres-passwords has auth-identityprovider" eq "$(bao kv get -mount=secret -field=auth-identityprovider auth-postgres-passwords)" auth_identityprovider

# 6. shared infrastructure
PSQL() { docker exec simpl-full-postgres-1 psql -U postgres -At -c "$1"; }
check "postgres: 22 service databases exist" eq "$(PSQL "select count(*) from pg_database where datname not in ('postgres','template0','template1')")" 22
check "postgres: auth_identityprovider owner can log in with its name as password" \
  eq "$(docker exec -e PGPASSWORD=auth_identityprovider simpl-full-postgres-1 psql -h 127.0.0.1 -U auth_identityprovider -d auth_identityprovider -At -c 'select 1')" 1
for r in auth prov cons; do
  check "redis-$r answers PONG with password redis" eq "$(docker exec simpl-full-redis-$r-1 redis-cli -a redis ping 2>/dev/null)" PONG
done
check "kafka (apache/kafka 4.1.1, KRaft) answers on the PLAINTEXT listener and advertises kafka:9092" bash -c "docker exec simpl-full-kafka-1 /opt/kafka/bin/kafka-broker-api-versions.sh --bootstrap-server localhost:9092 | grep -q kafka:9092"
check "kafka answers on the SASL_PLAINTEXT listener with user auth_usersroles (D23 fix)" bash -c "printf 'security.protocol=SASL_PLAINTEXT\nsasl.mechanism=PLAIN\nsasl.jaas.config=org.apache.kafka.common.security.plain.PlainLoginModule required username=\"auth_usersroles\" password=\"usersroles-secret\";\n' | docker exec -i simpl-full-kafka-1 sh -c 'cat > /tmp/sasl.properties && /opt/kafka/bin/kafka-broker-api-versions.sh --bootstrap-server kafka:9093 --command-config /tmp/sasl.properties' | grep -q kafka:9093"
check "kafka refuses a wrong SASL password" bash -c "! printf 'security.protocol=SASL_PLAINTEXT\nsasl.mechanism=PLAIN\nsasl.jaas.config=org.apache.kafka.common.security.plain.PlainLoginModule required username=\"auth_usersroles\" password=\"wrong\";\n' | docker exec -i simpl-full-kafka-1 sh -c 'cat > /tmp/sasl2.properties && timeout 20 /opt/kafka/bin/kafka-broker-api-versions.sh --bootstrap-server kafka:9093 --command-config /tmp/sasl2.properties' >/dev/null 2>&1"

finish
