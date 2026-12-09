#!/usr/bin/env python3
"""Generates the phase 3 files for the data provider agent (prov) and the consumer agent (cons) IAA part:
  docker-compose.agents.yml   the services (merged with docker-compose.yml through COMPOSE_FILE in .env)
  config/<x>-*.yml            the Spring application.yml blocks (as the charts' appConfig and kafkaConfig)
  proxy/agents.Caddyfile      the Caddy sites (imported by proxy/Caddyfile)
Run it again after editing it: `python3 agents/gen.py`. Sources (all paths relative to /Users/barrynauta/src/gitlab, read with git show):
  provider-iaa-chart v1.9.25  = cross-cutting/agents/agent-iaa/provider-iaa-chart   (data-provider-agent-chart v4.1.4 pins it)
  consumer-iaa-chart v1.9.26  = cross-cutting/agents/agent-iaa/consumer-iaa-chart   (consumer-agent-chart v4.1.4 pins it)
  "application" = charts/templates/applications/_<name>-application.yaml of that tag (the chart builds one ArgoCD source per component there)
"""
import subprocess, yaml, os, textwrap

FULL = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
GL = "/Users/barrynauta/src/gitlab"
REPO = {"prov": (GL + "/cross-cutting/agents/agent-iaa/provider-iaa-chart", "v1.9.25"),
        "cons": (GL + "/cross-cutting/agents/agent-iaa/consumer-iaa-chart", "v1.9.26")}

def show(x, path):
    repo, tag = REPO[x]
    return subprocess.run(["git", "-C", repo, "show", f"{tag}:{path}"], capture_output=True, text=True, check=True).stdout

def merge(a, b):  # Helm: maps merge, lists and scalars of the later file replace
    if isinstance(a, dict) and isinstance(b, dict):
        r = dict(a)
        for k, v in b.items():
            r[k] = merge(a[k], v) if k in a else v
        return r
    return b

def dump(path, header, data):
    with open(os.path.join(FULL, path), "w") as f:
        f.write("".join("# " + l + "\n" for l in header.strip().splitlines()))
        f.write(yaml.safe_dump(data, sort_keys=False, default_flow_style=False, width=200))

NOTRACE = {"management": {"tracing": {"sampling": {"probability": 0.0}}, "otlp": {"tracing": {"endpoint": "http://localhost:4318/v1/traces"}}}}  # D11

AGENTS = {
    "prov": dict(tag="prov", ns="prov", type="data-provider", profile="participant, data-provider", profile_nospace="participant,data-provider",
                 realm_file="participant-realm-dataprovider.yaml", realm_src="provider-iaa-chart v1.9.25 charts/data/keycloak-dataprovider/participant.yaml",
                 chart="provider-iaa-chart v1.9.25", values_dir="app-values/dataprovider", ports=(52200, 52204, 52205, 52280),
                 title="data provider"),
    "cons": dict(tag="cons", ns="cons", type="consumer", profile="participant", profile_nospace="participant",
                 realm_file="participant-realm-consumer.yaml", realm_src="consumer-iaa-chart v1.9.26 charts/data/keycloak-consumer/participant.yaml",
                 chart="consumer-iaa-chart v1.9.26", values_dir="app-values", ports=(52300, 52304, 52305, 52380),
                 title="consumer"),
}
SUF = "simpl.test"

def hosts(x):
    return dict(be=f"participant.be.{x}.{SUF}", fe=f"participant.fe.{x}.{SUF}", t2=f"tls.participant.{x}.{SUF}", simpl=f"simpl.{x}.{SUF}")

# ---------------------------------------------------------------- Spring config files
def write_configs(x):
    a = AGENTS[x]; h = hosts(x); C = a["chart"]; VD = a["values_dir"]
    be = f"https://{h['be']}:8443"; t2 = f"https://{h['t2']}:8443"
    auth_t1 = f"https://authority.be.auth.{SUF}:8443"; auth_t2 = f"https://tls.authority.auth.{SUF}:8443"
    # authentication provider: app-values/<dir>/auth-provider/values.yaml + application _auth_provider-application.yaml:17-83
    ap = {
        "spring": {"profiles": {"active": a["profile"]},
                   "config": {"import": ["/config/kafka.yml"]},
                   "data": {"redis": {"host": f"redis-{x}", "port": 6379, "username": "default"}}},
        "security": {"secret": {"location": "database"}},
        "microservice": {"identity-provider": {"url": f"http://identity-provider-be.{x}.invalid:8080"}},   # application:36-37 names a service that does not exist in an agent, kept as in the chart
        "client": {"connect-timeout": "5s", "read-timeout": "20s", "authority": {"url": auth_t2}},          # application:38-42
        "authority": {"tier-one-url": auth_t1},                                                             # application:43-44
        "simpl": {"gateway": {"tier-one-url": be, "tier-two-url": t2}, "certificate": {"san": h["t2"]}},     # application:45-50
        "openid-connect": {"certsEndpoint": f"{be}/auth/realms/participant/protocol/openid-connect/certs"},   # application:51-52
        "open-id-connect": {"certs-endpoint": f"{be}/auth/realms/participant/protocol/openid-connect/certs"}, # the key the jar reads, as in config/ap.yml
        "keypair": {"signature-algorithm": "SHA256withECDSA", "algorithm": "ECDSA", "key-length": 256, "read-algorithm": "EC"},   # authentication-provider-be v3.0.7 charts/values.yaml defaults
        **NOTRACE,
    }
    dump(f"config/{x}-ap.yml", f"appConfig of authentication-provider-be ({a['title']} agent): authentication-provider-be v3.0.7 charts/values.yaml merged with\n{C} {VD}/auth-provider/values.yaml and the application file _auth_provider-application.yaml:17-83.\nHosts carry :8443 (D21). Secret location is the database (plan finding 3). Vault config is not imported (see config/ap.yml).", ap)
    dump(f"config/{x}-ap-kafka.yml", f"kafkaConfig of authentication-provider-be, _auth_provider-application.yaml:69-83. SASL replaced by PLAINTEXT (D4).", {
        "spring": {"kafka": {"bootstrap-servers": "kafka:9092", "producer": {"properties": {"security.protocol": "PLAINTEXT"}}, "admin": {"auto-create": True}}},
        "simpl": {"kafka": {"topic": {"prefix": f"iaa.{a['ns']}."}}}})
    # users and roles: _users_roles-application.yaml:32-84 + app-values Users-Roles
    ur = {
        "spring": {"profiles": {"active": a["profile"]}, "liquibase": {"contexts": "test"}},   # contexts test: Keycloak user sync (D24)
        "simpl": {"notification": {"apprise": {"enabled": True, "url": "http://apprise:8000",
                  "mail-url-template": "mailto://smtp:smtppass@mailpit:1025/?from=noreply@simpl.eu&mode=insecure&to={recipient}"}}},   # D26, D32
        "notification": {"role-requests": {"my-profile-url": f"https://{h['fe']}:8443/users-roles/my-profile",
                         "role-request-review-page": f"https://{h['fe']}:8443/users-roles/role-requests-management/review/{{roleRequestId}}"}},
        "verifier-service": {"verifiable-credential-authentication-enabled": False, "verifier-service-type": "none", "accepted-credential-query-language": "dcql",
                             "verifier-service-documentation-url": "http://localhost", "url": "http://localhost"},   # placeholders of the jar, feature off (as config/users-roles.yml)
        **NOTRACE,
    }
    dump(f"config/{x}-users-roles.yml", f"appConfig of users-roles-be ({a['title']} agent): {C} _users_roles-application.yaml:32-60.", ur)
    dump(f"config/{x}-users-roles-kafka.yml", "kafkaConfig of users-roles-be, _users_roles-application.yaml:61-84. SASL replaced by PLAINTEXT (D4).", {
        "spring": {"kafka": {"bootstrap-servers": "kafka:9092",
                             "producer": {"properties": {"security.protocol": "PLAINTEXT"}},
                             "consumer": {"group-id": f"users-roles-{x}", "properties": {"security.protocol": "PLAINTEXT"}},
                             "admin": {"auto-create": True}}},
        "simpl": {"kafka": {"topic": {"prefix": f"iaa.{a['ns']}."}, "inbox": {"topic": {"pattern": f"iaa\\.{a['ns']}\\..*"}}}}})
    # tier 1 gateway: app-values tier1-gateway/values.yaml (rbac, logging, springdoc, keycloak) + application _tier1_gateway-application.yaml:35-206
    av = yaml.safe_load(show(x, f"{VD}/tier1-gateway/values.yaml"))["appConfig"]
    R = lambda i, uri, path, strip=1: {"id": i, "uri": uri, "predicates": [f"Path={path}"], "filters": [f"StripPrefix={strip}"]}
    # Phase 4 (D49): the chart's in-cluster service names (sd-creation-wizard-api, xfsc-advsearch-be, edc-connector-adapter, simpl-edc-service,
    # contract-consumption-be) exist once per agent, and both agents share one compose network, so the upstreams carry the compose service names.
    routes = []
    if a["type"] == "consumer":
        routes.append(R("contract-consumption-be", f"http://contract-consumption-{x}:8080", "/contract-consumption/**"))
    routes += [R("sdtooling-wizard-be", f"http://sd-tooling-{x}:8080", "/sdtooling-api/**"),
               R("xfsc-advsearch-be", f"http://catalogue-client-be-{x}:8080", "/xfsc-advsearch-be/**"),
               R("edc-connector", f"http://edc-connector-adapter-{x}:8080", "/edc-connector-adapter/**")]
    if a["type"] == "data-provider":
        routes += [R("signer", "http://signer:8080", "/signer/**"), R("infra-be", "http://infrastructure-be-api-svc", "/infra-be/**")]
    routes += [R("edc-management", f"http://edc-{x}:19193", "/edc/management/**"), R("edc-api", f"http://edc-{x}:19191", "/edc/api/**")]
    if a["type"] == "data-provider":
        routes += [R("asset-orchestrator-V1", "http://asset-orchestrator:8080", "/asset-orchestrator/**"),
                   {"id": "dagster-V1", "uri": "http://dagster-webserver:80", "predicates": ["Path=/dagster/**"]}]
    else:
        routes.append(R("application-deployer", "http://application-deployer-semaphoreui:3000", "/application-deployer/**", 0))
    pub = [{"method": "GET", "path": "/actuator/health/**"}]
    if a["type"] == "data-provider":
        pub += [{"method": "GET", "path": "/dagster/_next/static/**"}, {"method": "GET", "path": "/asset-orchestrator/v1/swagger-ui/**"},
                {"method": "GET", "path": "/sdtooling-api/swagger-ui/**"}, {"method": "GET", "path": "/sdtooling-api/api-docs/**"}, {"method": "GET", "path": "/sdtooling-api/status"}]
    else:
        pub += [{"method": m, "path": "/application-deployer/**"} for m in ("POST", "GET", "DELETE", "PUT")] + [{"method": "GET", "path": "/edc/api/health"}]
    tpl = {"external-routes": {"spring-route-definitions": routes, "public-urls": pub}, "jwt-configuration": {"primary": {"realm": "participant"}}, **NOTRACE}
    # appConfig.spring.profiles.active is in the env of the container (SPRING_PROFILES_ACTIVE), as for the authority gateway
    t1 = merge(av, tpl)
    dump(f"config/{x}-gateway.yml", f"appConfig of tier-1-gateway ({a['title']} agent): {C} {VD}/tier1-gateway/values.yaml (rbac, logging, springdoc, keycloak realm)\nmerged with _tier1_gateway-application.yaml:35-206 (route list and public URLs; lists replace, as Helm does). Upstreams of the catalogue and EDC routes do not exist before phase 4.", t1)
    # tier 2 gateway: values-routes.yaml (external routes + abac) + _tier2_gateway-application.yaml:42-44
    vr = yaml.safe_load(show(x, f"{VD}/tier2-gateway/values-routes.yaml"))["appConfig"]
    t2g = merge(vr, {"global-filters": {"non-federated-tier1-token-propagation-enabled": True}, **NOTRACE})
    # Phase 4 (D49): upstream hosts of the chart (simpl-edc-service:29194, edc-connector-adapter, schema-sync-adapter) become the compose service names of this agent
    for r in t2g["external-routes"]["spring-route-definitions"]:
        r["uri"] = (r["uri"].replace("http://simpl-edc-service:29194", f"http://edc-{x}:19194").replace("http://edc-connector-adapter:8080", f"http://edc-connector-adapter-{x}:8080")
                    .replace("http://schema-sync-adapter:8080", f"http://schema-sync-{x}:8080"))
    # Phase 5 (D61): the Contract Manager of the agent (interface I10 of the Off-boarding design, ARCHITECTURE.md section 5) is not in any R4.1 agent chart. The route /contract/** reaches the
    # WireMock stand-in `offboarding-wiremock`. It is served by this REAL Tier 2 gateway, so the mTLS answer carries the agent's own credential certificate, which the Off-boarding service
    # binds to the participant (AgentClient.boundToParticipant). Client chain and OCSP are still checked (X509CertificateChain and Ocsp filters); only the ephemeral proof is disabled
    # for this path, as for /edc/** above (the Off-boarding service has no authentication provider to make one).
    t2g["external-routes"]["spring-route-definitions"].append({"id": "contract-manager", "uri": "http://offboarding-wiremock:8080", "predicates": ["Path=/contract/**"]})
    t2g["external-routes"]["abac"].append({"method": "GET", "path": "/contract/**", "disable-ephemeral-proof-check": True})
    dump(f"config/{x}-t2gw.yml", f"appConfig of tier-2-gateway ({a['title']} agent): {C} {VD}/tier2-gateway/values-routes.yaml (routes to edc, edc-connector-adapter,\nschema-sync-adapter and the /test1 /test2 /test3 ABAC probes; upstream hosts renamed to this agent's compose services, D49) plus _tier2_gateway-application.yaml:42-44.", t2g)
    dump(f"config/{x}-t2gw-kafka.yml", "kafkaConfig of tier-2-gateway, _tier2_gateway-application.yaml:45-59. SASL replaced by PLAINTEXT (D4).", {
        "spring": {"kafka": {"bootstrap-servers": "kafka:9092", "consumer": {"properties": {"security.protocol": "PLAINTEXT"}}, "admin": {"auto-create": True}}},
        "simpl": {"kafka": {"topic": {"prefix": f"iaa.{a['ns']}."}}}})
    with open(os.path.join(FULL, f"config/{x}-t2proxy.properties"), "w") as f:
        f.write(f"""# appConfig of tier-2-proxy ({a['title']} agent): {C} _tier2_proxy-application.yaml:18-21
# D23 fixed in phase 3: the chart's SASL_PLAINTEXT PLAIN consumer talks to the SASL listener (kafka:9093) of apache/kafka 4.1.1.
kafka.consumer.bootstrap.servers=kafka:9093
kafka.user={a['ns']}_usersroles
simpl.kafka.topic.prefix=iaa.{a['ns']}.
""")

# ---------------------------------------------------------------- compose
def compose():
    out = ["""# Phase 3: data provider agent (prov) and consumer agent (cons), IAA part. GENERATED by agents/gen.py, edit the generator, not this file.
# Merged with docker-compose.yml through COMPOSE_FILE in .env (project simpl-full). Sources: provider-iaa-chart v1.9.25 (data-provider-agent-chart v4.1.4) and
# consumer-iaa-chart v1.9.26 (consumer-agent-chart v4.1.4), cross-cutting/agents/agent-iaa/*, "application" = charts/templates/applications/_<name>-application.yaml.
# Consent management (be and fe) is not run: optional in the plan, 550 MiB per agent, not needed for the phase 3 checks (deviation D43).
name: simpl-full
x-common: &common
  restart: unless-stopped
  platform: linux/amd64
  networks: [full]
x-jvm-opts: &jvm-opts "-XX:-UseBASE64Intrinsics -Xmx256m -Xss512k -Djavax.net.ssl.trustStore=/etc/simpl-full/cacerts -Djavax.net.ssl.trustStorePassword=changeit"
services:
"""]
    for x in AGENTS:
        a = AGENTS[x]; h = hosts(x); C = a["chart"]; p_t1, p_ur, p_ap, p_kc = a["ports"]
        REG = "${REG:-code.europa.eu:4567/simpl/simpl-open}"
        be = f"https://{h['be']}:8443"
        consent = ("      CONSENT_MANAGEMENT_URL: http://consent-management-be-prov:8080   # tier-1-gateway v3.0.5 env-configmap.yaml:15-17; the data-provider profile routes /consentManagementApi to it (application-data-provider.yml:29). Consent is not run (D43), the route stays dead\n" if x == "prov" else "")
        out.append(f"""
  # ======================================================================= {a['title']} agent ({x})
  keycloak-{x}:
    # {C} _keycloak-application.yaml:19-82 (image keycloak/keycloak:26.4, start with --import-realm; ours 26.4.7 start-dev, D5). Realm participant is imported by
    # keycloak-config-{x}, the chart's own method (keycloak-autoconfigure/job.yaml, adorsys/keycloak-config-cli).
    image: quay.io/keycloak/keycloak:26.4.7
    command: ["start-dev"]
    environment:
      KC_HOSTNAME: {be}/auth          # _keycloak-application.yaml:52-54
      KC_HOSTNAME_ADMIN: {be}/auth
      KC_PROXY_HEADERS: xforwarded
      KC_HTTP_ENABLED: "true"
      KC_TRUSTSTORE_PATHS: /etc/simpl-full/ca.crt
      JAVA_OPTS_APPEND: "-XX:-UseBASE64Intrinsics -Xmx512m -Djavax.net.ssl.trustStore=/etc/simpl-full/cacerts -Djavax.net.ssl.trustStorePassword=changeit"
      KC_DB: postgres                 # _keycloak-application.yaml:67-78
      KC_DB_URL_HOST: postgres
      KC_DB_URL_PORT: "5432"
      KC_DB_URL_DATABASE: {x}_keycloak
      KC_DB_USERNAME: {x}_keycloak
      KC_DB_PASSWORD: {x}_keycloak     # vault:secret/data/{x}-postgres-passwords#{x}-keycloak
      KC_BOOTSTRAP_ADMIN_USERNAME: admin    # vault:secret/data/{x}-keycloak#admin
      KC_BOOTSTRAP_ADMIN_PASSWORD: admin
      USERS_ROLES_BASE_URL: http://users-roles-be-{x}:8080/tier1/v2          # _keycloak-application.yaml:55-66 (plugin 2.9.2 env)
      KEYCLOAK_BASE_URL: {be}/auth
      AUTHENTICATION_PROVIDER_BASE_URL: http://authentication-provider-be-{x}:8080/tier1/v2
      REALM: participant
      KEYCLOAK_ADMIN: admin
      KEYCLOAK_ADMIN_PASSWORD: admin
    volumes:
      - ./keycloak/providers/keycloak-authenticator.jar:/opt/keycloak/providers/keycloak-authenticator.jar:ro   # plugin 2.9.2, _keycloak-application.yaml:97
      - ./certs/ca.crt:/etc/simpl-full/ca.crt:ro
      - ./certs/cacerts:/etc/simpl-full/cacerts:ro
    ports: ["127.0.0.1:{p_kc}:8080"]
    mem_limit: 1g
    depends_on:
      postgres: {{condition: service_healthy}}
      certgen: {{condition: service_completed_successfully}}
    healthcheck:
      test: ["CMD-SHELL", "exec 3<>/dev/tcp/127.0.0.1/8080 && printf 'GET /realms/master/.well-known/openid-configuration HTTP/1.1\\\\r\\\\nHost: localhost\\\\r\\\\nConnection: close\\\\r\\\\n\\\\r\\\\n' >&3 && head -1 <&3 | grep -q 200"]
      interval: 10s
      retries: 60
      start_period: 30s
    networks: [full]
    restart: unless-stopped

  keycloak-config-{x}:
    # one-shot: the chart's keycloak-config-cli job (keycloak-autoconfigure/job.yaml, image adorsys/keycloak-config-cli:6.5.1-26, env as there).
    # Realm file: {a['realm_src']}, unchanged. The chart's first init step (PUT firstBrokerLoginFlow) runs before the realm exists on a first sync and skips it; not repeated.
    image: adorsys/keycloak-config-cli:6.5.1-26
    environment:
      KEYCLOAK_URL: http://keycloak-{x}:8080
      KEYCLOAK_USER: admin
      KEYCLOAK_PASSWORD: admin
      KEYCLOAK_AVAILABILITYCHECK_ENABLED: "true"
      KEYCLOAK_AVAILABILITYCHECK_TIMEOUT: 120s
      IMPORT_VAR_SUBSTITUTION_ENABLED: "true"
      IMPORT_VAR_SUBSTITUTION_JAVASCRIPT_ENABLED: "true"
      IMPORT_VAR_SUBSTITUTION_SCRIPT_EVALUATION_ENABLED: "true"
      IMPORT_FILES_LOCATIONS: /config/*.yaml
      LOGGING_LEVEL_ROOT: info          # chart: debug
      NAMESPACETAG_COMMON: common
      MONITORING_NAMESPACE: {x}
      DOMAINSUFFIX: {SUF}
      DOMAIN_SUFFIX: {SUF}
      PARTICIPANT_BE_BASE_URL: {be}
      NAMESPACETAG_PARTICIPANT: {x}
    volumes:
      - ./keycloak/{a['realm_file']}:/config/participant-realm.yaml:ro
    mem_limit: 512m
    depends_on:
      keycloak-{x}: {{condition: service_healthy}}
    networks: [full]
    restart: "no"

  authentication-provider-be-{x}:
    # authentication-provider-be 3.0.7 ({C} values.yaml auth_provider targetRevision 3.0.7)
    <<: *common
    image: {REG}/security/access-control-and-trust/authentication-provider-federation/authentication-provider/authentication-provider-be:3.0.7
    environment:
      JAVA_TOOL_OPTIONS: *jvm-opts
      CRYPTO_SECRETKEYBASE64: "{'Cy7ta3fB/dae577+XrC5mYYxuL+cpwzgJMkFb5lOoYU=' if x == 'prov' else 'hq6nUq3p9yQmP2m7n0B1xYk3V9rT5aC8dE2fG4hJ6iM='}"   # chart: db-cipher-secret-job.yaml, openssl rand -base64 32 (local dev value)
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/{x}_authenticationprovider   # _auth_provider-application.yaml:26-28
      SPRING_DATASOURCE_USERNAME: {x}_authenticationprovider
      SPRING_DATASOURCE_PASSWORD: {x}_authenticationprovider   # vault:secret/data/{x}-postgres-passwords#{x}-authenticationprovider
      SPRING_DATA_REDIS_PASSWORD: redis
      SPRING_JPA_SHOW_SQL: "false"
      LOGGING_LEVEL_EU_EUROPA_EC_SIMPL: INFO
    volumes:
      - ./config/{x}-ap.yml:/config/application.yml:ro
      - ./config/{x}-ap-kafka.yml:/config/kafka.yml:ro
      - ./certs/cacerts:/etc/simpl-full/cacerts:ro
      - ./certs/ca.crt:/etc/simpl-full/ca.crt:ro
    mem_limit: 896m
    healthcheck:
      test: ["CMD-SHELL", "wget -qO- http://localhost:8080/actuator/health | grep -q UP"]
      interval: 10s
      retries: 60
      start_period: 40s
    depends_on:
      postgres: {{condition: service_healthy}}
      redis-{x}: {{condition: service_healthy}}
      kafka: {{condition: service_healthy}}
      certgen: {{condition: service_completed_successfully}}
    ports: ["127.0.0.1:{p_ap}:8080"]

  users-roles-be-{x}:
    # users-roles-be 3.0.4 ({C} values.yaml users_roles targetRevision 3.0.4)
    <<: *common
    image: {REG}/governance/participant-management/user-roles/user-roles/users-roles-be:3.0.4
    environment:
      JAVA_TOOL_OPTIONS: *jvm-opts
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/{x}_usersroles    # _users_roles-application.yaml:29-31
      SPRING_DATASOURCE_USERNAME: {x}_usersroles
      SPRING_DATASOURCE_PASSWORD: {x}_usersroles
      SPRING_CONFIG_IMPORT: /config/kafka.yml
      KEYCLOAK_URL: {be}/auth          # users-roles-be v3.0.4 configmap.yaml:12, the public URL through the Tier 1 gateway
      KEYCLOAK_APP_REALM: participant  # app-values Users-Roles keycloak.master.realm
      KEYCLOAK_MASTER_USER: admin
      KEYCLOAK_MASTER_PASSWORD: admin
      CLIENT_AUTHORITY_URL: https://tls.authority.auth.{SUF}:8443   # configmap.yaml:17 (authorityHostT2)
      DATABASESEEDING_ROLE_IDENTITY_ATTRIBUTES_MAPPING_ENABLED: "true"   # app-values Users-Roles values.yaml
      MICROSERVICE_AUTHENTICATION_PROVIDER_URL: http://authentication-provider-be-{x}:8080   # _users_roles-application.yaml:59-60
      SPRING_DATA_REDIS_PASSWORD: redis
      SPRING_JPA_SHOW_SQL: "false"
    volumes:
      - ./config/{x}-users-roles.yml:/config/application.yml:ro
      - ./config/{x}-users-roles-kafka.yml:/config/kafka.yml:ro
      - ./certs/cacerts:/etc/simpl-full/cacerts:ro
    ports: ["127.0.0.1:{p_ur}:8080"]
    mem_limit: 768m
    healthcheck:
      test: ["CMD-SHELL", "wget -qO- http://localhost:8080/actuator/health | grep -q UP"]
      interval: 10s
      retries: 60
      start_period: 40s
    depends_on:
      postgres: {{condition: service_healthy}}
      kafka: {{condition: service_healthy}}
      keycloak-config-{x}: {{condition: service_completed_successfully}}
      tier1-gateway-{x}: {{condition: service_healthy}}

  tier1-gateway-{x}:
    # tier-1-gateway 3.0.5 ({C} values.yaml tier1_gateway targetRevision 3.0.5), env from tier-1-gateway v3.0.5 charts/templates/env-configmap.yaml
    <<: *common
    image: {REG}/security/access-control-and-trust/supporting-security-services/gateway/tier-1-gateway:3.0.5
    environment:
      JAVA_TOOL_OPTIONS: *jvm-opts
      SPRING_PROFILES_ACTIVE: {a['profile_nospace']}      # _tier1_gateway-application.yaml:36-38
      GATEWAY_URL: {be}    # env-configmap.yaml:21 (https://<hostT1>), issuer and JWKS URLs derive from it
      KEYCLOAK_URL: http://keycloak-{x}:8080                      # _tier1_gateway-application.yaml:25
      USERSROLES_URL: http://users-roles-be-{x}:8080              # :26
      AUTHENTICATION_PROVIDER_URL: http://authentication-provider-be-{x}:8080   # :27
{consent}      CORS_ALLOWED_ORIGINS: https://{h['fe']}:8443,{be}{',https://infrastructure-fe.' + x + '.' + SUF + ':8443' if x == 'prov' else ''},http://localhost:4202,http://localhost:3000   # :17-22
      CORS_ALLOWED_HEADERS: "*"
      SPRING_CLOUD_GATEWAY_SERVER_WEBFLUX_TRUSTED_PROXIES: ".*"   # behind our proxy, as the authority gateway
    volumes:
      - ./config/{x}-gateway.yml:/config/application.yaml:ro
      - ./certs/cacerts:/etc/simpl-full/cacerts:ro
    ports: ["127.0.0.1:{p_t1}:9000"]
    mem_limit: 640m
    healthcheck:
      test: ["CMD-SHELL", "wget -qO- http://localhost:9000/actuator/health | grep -q UP"]
      interval: 10s
      retries: 60
      start_period: 40s
    depends_on:
      keycloak-{x}: {{condition: service_healthy}}
      proxy: {{condition: service_started}}

  tier2-gateway-{x}:
    # tier-2-gateway 3.0.7 ({C} values.yaml tier2_gateway targetRevision 3.0.7). Terminates mTLS itself, never behind the proxy.
    # The chart's init container check-authentication-provider (tier-2-gateway v3.0.7 charts/templates/deployment.yaml:48-85, values initContainers.checkAuthProvider)
    # waits for the AP and for GET /tier1/v2/credentials/active = 200 before the pod starts. Same here, in a wrapper (the image has sh and wget).
    <<: *common
    image: {REG}/security/access-control-and-trust/supporting-security-services/gateway/tier-2-gateway:3.0.7
    entrypoint: ["sh", "-c", "until wget -q -O /dev/null http://authentication-provider-be-{x}:8080/tier1/v2/credentials/active; do echo 'waiting for the credential installation'; sleep 10; done; echo 'credential is installed'; exec java -jar /app.jar"]
    environment:
      JAVA_TOOL_OPTIONS: *jvm-opts
      SPRING_PROFILES_ACTIVE: participant                  # app-values tier2-gateway/values.yaml profile
      SPRING_CONFIG_IMPORT: /config/kafka.yml,classpath:config/routes-participant.yml   # values.yaml extraConfigImport
      SERVER_PORT: "8443"                                  # D10, D21
      CLIENT_AUTHORITY_AUTH_PROVIDER_URL: https://authority.be.auth.{SUF}:8443/authApi   # tier-2-gateway values.yaml authorityAuthProviderUrl = authorityUrlT1/authApi
      AUTHENTICATION_PROVIDER_URL: http://authentication-provider-be-{x}:8080
      USERS_ROLES_URL: http://users-roles-be-{x}:8080
      SPRING_DATA_REDIS_HOST: redis-{x}
      SPRING_DATA_REDIS_PORT: "6379"
      SPRING_DATA_REDIS_USERNAME: default
      SPRING_DATA_REDIS_PASSWORD: redis
      KEYPAIR_ALGORITHM: EC
      SPRING_JPA_SHOW_SQL: "false"
    volumes:
      - ./config/{x}-t2gw.yml:/config/application.yml:ro
      - ./config/{x}-t2gw-kafka.yml:/config/kafka.yml:ro
      - ./certs/cacerts:/etc/simpl-full/cacerts:ro
    mem_limit: 768m
    healthcheck:
      test: ["CMD-SHELL", "wget -qO- http://localhost:8080/actuator/health | grep -q UP"]
      interval: 10s
      retries: 720
      start_period: 40s
    depends_on:
      kafka: {{condition: service_healthy}}
      redis-{x}: {{condition: service_healthy}}
      authentication-provider-be-{x}: {{condition: service_healthy}}
    networks:
      full:
        aliases: [{h['t2']}]

  tier2-proxy-{x}:
    # tier-2-proxy 1.7.2 ({C} values.yaml tier2_proxy targetRevision 1.7.2), env as tier-2-proxy v1.7.2 charts/values.yaml env and _tier2_proxy-application.yaml:13-21.
    # Same credential wait as the Tier 2 gateway (the chart has the same init container, charts/templates/statefulset.yaml).
    <<: *common
    image: {REG}/security/access-control-and-trust/supporting-security-services/gateway/tier-2-proxy:1.7.2
    entrypoint: ["sh", "-c", "until wget -q -O /dev/null http://authentication-provider-be-{x}:8080/tier1/v2/credentials/active; do echo 'waiting for the credential installation'; sleep 10; done; exec java -jar /app.jar"]
    environment:
      JAVA_TOOL_OPTIONS: *jvm-opts
      CERTS_FOLDER: /app/certs
      PROXY_CERTIFICATES_SERVER_PORT: "3000"
      PROXY_HTTP_SERVER_PORT: "3001"
      PROXY_SOCKS_SERVER_PORT: "3002"
      SIMPL_AUTHENTICATION_PROVIDER_BASEURL: http://authentication-provider-be-{x}:8080
      KAFKA_PASSWORD: usersroles-secret      # _tier2_proxy-application.yaml:16-17, vault:secret/data/common-kafka-credentials-{x}#{x}_usersroles
    volumes:
      - ./config/{x}-t2proxy.properties:/config/application.properties:ro
      - ./certs/cacerts:/etc/simpl-full/cacerts:ro
      - t2proxy-certs-{x}:/app/certs
    user: "0:0"          # D22
    mem_limit: 640m
    depends_on:
      kafka: {{condition: service_healthy}}
      authentication-provider-be-{x}: {{condition: service_healthy}}

  # front ends of the agent: users-roles-fe 3.0.4 and authentication-provider-fe 3.0.5 ({C} values.yaml users_roles_fe, authentication_provider_fe), three step init as in phase 2 (D9)
  users-roles-fe-{x}-copy:
    image: {REG}/governance/participant-management/user-roles/user-roles/users-roles-fe:3.0.4
    platform: linux/amd64
    user: "0:0"
    entrypoint: ["sh", "-c", "mkdir -p /fe/web /fe/cfg && cp -a /usr/share/nginx/html/. /fe/web/ && cp /nginx.conf.template /fe/cfg/nginx.conf.template"]
    volumes:
      - fe-users-roles-{x}:/fe
    networks: [full]
    restart: "no"

  authentication-provider-fe-{x}-copy:
    image: {REG}/security/access-control-and-trust/authentication-provider-federation/authentication-provider/authentication-provider-fe:3.0.5
    platform: linux/amd64
    user: "0:0"
    entrypoint: ["sh", "-c", "mkdir -p /fe/web /fe/cfg && cp -a /usr/share/nginx/html/. /fe/web/ && cp /nginx.conf.template /fe/cfg/nginx.conf.template"]
    volumes:
      - fe-authentication-provider-{x}:/fe
    networks: [full]
    restart: "no"

  fe-prep-{x}:
    image: nginx:1.31-alpine
    platform: linux/amd64
    entrypoint: ["sh", "/prep.sh"]
    environment:
      AGENT: {x}
    volumes:
      - ./fe/prep-agent.sh:/prep.sh:ro
      - fe-users-roles-{x}:/fe/users-roles
      - fe-authentication-provider-{x}:/fe/authentication-provider
    depends_on:
      users-roles-fe-{x}-copy: {{condition: service_completed_successfully}}
      authentication-provider-fe-{x}-copy: {{condition: service_completed_successfully}}
    networks: [full]
    restart: "no"
""")
        for fe, img in (("users-roles-fe", "users-roles-fe"), ("authentication-provider-fe", "authentication-provider-fe")):
            vol = {"users-roles-fe": "fe-users-roles", "authentication-provider-fe": "fe-authentication-provider"}[fe] + f"-{x}"
            out.append(f"""
  {fe}-{x}:
    image: {REG}/{'governance/participant-management/user-roles/user-roles/users-roles-fe:3.0.4' if fe == 'users-roles-fe' else 'security/access-control-and-trust/authentication-provider-federation/authentication-provider/authentication-provider-fe:3.0.5'}
    <<: *common
    volumes:
      - type: volume
        source: {vol}
        target: /usr/share/nginx/html
        volume: {{subpath: web}}
      - type: volume
        source: {vol}
        target: /etc/nginx/nginx.conf
        volume: {{subpath: cfg/nginx.conf}}
    mem_limit: 64m
    healthcheck:
      test: ["CMD-SHELL", "wget -qO- http://127.0.0.1:3000/remoteEntry.js >/dev/null"]
      interval: 10s
      retries: 30
      start_period: 5s
    depends_on:
      fe-prep-{x}: {{condition: service_completed_successfully}}
""")
    out.append("""
networks:
  full:

volumes:
""")
    for x in AGENTS:
        out.append(f"  t2proxy-certs-{x}:\n  fe-users-roles-{x}:\n  fe-authentication-provider-{x}:\n")
    with open(os.path.join(FULL, "docker-compose.agents.yml"), "w") as f:
        f.write("".join(out))

def caddy():
    s = ["# Phase 3: Caddy sites of the two agents (generated by agents/gen.py, imported by proxy/Caddyfile). Tier 2 hosts (tls.participant.*) never pass here: aliases on the gateways.\n"]
    for x in AGENTS:
        h = hosts(x)
        s.append(f"""
# {x} Tier 1: the Tier 1 gateway serves the APIs and publishes Keycloak under /auth
https://{h['be']}:8443 {{
	import tls_local
	handle /__proxy/health {{
		respond "ok" 200
	}}
	handle {{
		reverse_proxy tier1-gateway-{x}:9000
	}}
}}

# {x} front ends, one host, told apart by path (users-roles-fe path /users-roles, authentication-provider-fe path /participant-utility, root landing page of the chart)
https://{h['fe']}:8443 {{
	import tls_local
	handle /__proxy/health {{
		respond "ok" 200
	}}
	@ur path /users-roles /users-roles/*
	handle @ur {{
		reverse_proxy users-roles-fe-{x}:3000
	}}
	@ap path /participant-utility /participant-utility/*
	handle @ap {{
		reverse_proxy authentication-provider-fe-{x}:3000
	}}
	handle {{
		reverse_proxy landing:8000
	}}
}}

# plan 2.7: landing page of the agent on simpl.{x}.simpl.test
https://{h['simpl']}:8443 {{
	import tls_local
	handle {{
		reverse_proxy landing:8000
	}}
}}
""")
    with open(os.path.join(FULL, "proxy/agents.Caddyfile"), "w") as f:
        f.write("".join(s))

if __name__ == "__main__":
    for x in AGENTS:
        write_configs(x)
    compose(); caddy()
    print("generated")
