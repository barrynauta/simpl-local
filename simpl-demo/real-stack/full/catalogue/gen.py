#!/usr/bin/env python3
"""Phase 4 generator: the authority catalogue chain and the data parts of the provider and the consumer agent.
Writes   docker-compose.catalogue.yml   (merged with the others through COMPOSE_FILE in .env, project simpl-full)
         proxy/catalogue.Caddyfile      (imported by proxy/Caddyfile)
Run again after editing: `python3 catalogue/gen.py`.

Sources (all read with git show, paths relative to /Users/barrynauta/src/gitlab; "simpl-real" = ../docker-compose.yml, the lightweight stack whose env values were proven there):
  authority-gaia-x-edc 1.2.7   chart package, project 2102 (templates/application.yaml, values.yaml)   + integration/resource-sharing/resource-sharing-runtime/connector/authority-cc-chart v1.2.7 app-values
  provider-data1 1.9.7 / consumer-data1 1.9.12 / provider-gaia-x-edc 1.2.8 / consumer-gaia-x-edc 1.2.6   chart packages, projects 2064, 2063, 2105, 2103 (templates/application.yaml, values.yaml)
  connector-be v1.1.3  charts/templates/deployment.yaml:133-183 (proxy flags, proxy certificate import), charts/values-provider.yaml:31 (authentication provider URL)
  sd-tooling-be v1.31.0 charts/templates/deployment.yaml (env names), schema-sync-adapter-be v1.8.1, catalogue-client-be v1.27.0, edc-connector-adapter-be v1.19.2 (env names)
  simpl-data1-common-tier2 README (development/data1/common-tier2): the Feign clients call the Tier 2 gateway with the key pair and credential of the agent AP (authentication-provider.service.url)
"""
import os

FULL = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
R = "${REG:-code.europa.eu:4567/simpl/simpl-open}"
SUF = "simpl.test"
AUTH_T2 = f"https://tls.authority.auth.{SUF}:8443"
AUTH_T1 = f"https://authority.be.auth.{SUF}:8443"

IMG = dict(
    sm=R + "/data/semantics-and-vocabulary/schema-management/schema-manager/schema-manager-be:1.0.2",
    smfe=R + "/data/semantics-and-vocabulary/schema-management/schema-manager/schema-manager-fe:1.8.0",
    fc=R + "/integration/resource-discovery/resource-catalogue/federated-catalogue/catalogue-be:1.1.1",
    adapter=R + "/integration/resource-discovery/search-engine/catalogue-search/query-mapper-adapter-be:1.1.26",
    qss=R + "/data/data-governance/data-quality-rules:1.0.0",
    edc="${EDC_IMAGE-simpl-demo/connector-be:1.1.3-offb31}",
    edca=R + "/integration/resource-sharing/resource-sharing-runtime/connector/edc-connector-adapter-be:1.19.2",
    sync=R + "/data/semantics-and-vocabulary/schema-management/schema-manager/schema-sync-adapter-be:1.8.1",
    sdt=R + "/governance/resource-management/metadata-description/resource-description-tooling/sd-tooling-be:1.31.0",
    sdui=R + "/governance/resource-management/metadata-description/resource-description-tooling/sd-tooling-fe:1.17.1",
    val=R + "/governance/resource-management/metadata-description/validation/validation-be:1.21.1",
    files=R + "/development/data1/simpl-files:1.4.0",
    cbe=R + "/integration/resource-discovery/search-engine/catalogue-search/catalogue-client-be:1.27.0",
    cfe=R + "/integration/resource-discovery/search-engine/catalogue-search/catalogue-client-fe:2.10.1",
    cc=R + "/integration/resource-sharing/resource-sharing-runtime/resource-consumption/contract-consumption-adapter-be:1.25.1",
)

JVM = "-XX:-UseBASE64Intrinsics -Xmx256m -Xss512k -Djavax.net.ssl.trustStore=/etc/simpl-full/cacerts -Djavax.net.ssl.trustStorePassword=changeit"
TLS_VOLS = ["./certs/cacerts:/etc/simpl-full/cacerts:ro", "./certs/ca.crt:/etc/simpl-full/ca.crt:ro"]
HC_WGET = lambda url, grep="": f'''    healthcheck:
      test: ["CMD-SHELL", "wget -qO- {url}{(' | grep -q ' + grep) if grep else ' >/dev/null'}"]
      interval: 10s
      retries: 60
      start_period: 40s
'''

AG = {
    "prov": dict(ns="prov", title="data provider", sync_db="schema_sync_provider", edc_db="edc_provider", profile="provider",
                 ports=dict(edc=52210, edca=52211, sync=52212, sdt=52213, val=52214, cbe=52216, sdui=52217, cfe=52218, files=52219)),
    "cons": dict(ns="cons", title="consumer", sync_db="schema_sync_consumer", edc_db="edc_consumer", profile="consumer",
                 ports=dict(edc=52310, edca=52311, sync=52312, val=52314, cc=52315, cbe=52316, cfe=52318)),
}


def trust_oneshot(name, proxy, why):
    """The chart's init container importProxyCert (connector-be v1.1.3 charts/templates/deployment.yaml:111-134, 'apk add curl; GET <proxy>:3000/cert')
    plus the image's /__cacert_entrypoint.sh (USE_SYSTEM_CA_CERTS) as one one-shot: a JVM truststore = the JDK cacerts + our local CA + the Tier 2 proxy certificate."""
    return f"""
  {name}:
    # {why}
    image: eclipse-temurin:21-jre
    entrypoint: ["sh", "-c"]
    command:
      - |
        set -e
        until curl -fsS -m 5 http://{proxy}:3000/cert -o /trust/proxy.pem; do echo "waiting for the proxy certificate"; sleep 5; done
        cp /certs/cacerts /trust/cacerts
        chmod u+w /trust/cacerts
        keytool -importcert -noprompt -alias {proxy} -file /trust/proxy.pem -keystore /trust/cacerts -storepass changeit
        chmod 644 /trust/cacerts /trust/proxy.pem
        echo "truststore ready"
    volumes:
      - {name}-vol:/trust
      - ./certs:/certs:ro
    depends_on:
      {proxy}: {{condition: service_started}}
    networks: [full]
    restart: "no"
"""


def authority():
    s = f"""
  # ======================================================================= authority catalogue chain (authority-gaia-x-edc 1.2.7)
  # The chart's service names (xsfc-service, adapter-service, schema-manager-service, quality-scoring-service) are network aliases, so the Tier 1 and Tier 2
  # routes of the authority (authority-iaa-chart v1.9.25 application.yaml:300-316 and values-routes-authority.yaml) are used verbatim and the
  # `Failed to resolve adapter-service` 500 of phase 3 (D30) is gone.
  fuseki:
    # schema-manager chart's own triple store (simpl-real: secoresearch/fuseki:5.3.0)
    image: secoresearch/fuseki:5.3.0
    environment:
      ADMIN_PASSWORD: admin1234
      JAVA_OPTIONS: "-Xmx256m"
    volumes: [fusekidata:/fuseki/databases]
    mem_limit: 512m
    healthcheck:
      test: ["CMD", "wget", "--spider", "-q", "http://localhost:3030/"]
      interval: 5s
      retries: 20
    networks: [full]
    restart: unless-stopped

  schema-manager:
    # schema-manager-be 1.0.2 (authority-gaia-x-edc 1.2.7 values.yaml simpl_schema_manager). Env of simpl-real. Like the chart (deployment.yaml:150 of
    # schema-manager-be v1.0.2) it reaches the participants' Tier 2 URLs (webhook callbacks) through the authority Tier 2 proxy and a truststore with the proxy
    # certificate; only https goes through the proxy (the chart also sets http.proxyHost, which would send fuseki traffic through the proxy too, D52).
    <<: *common
    image: {IMG['sm']}
    environment:
      JAVA_TOOL_OPTIONS: "-Xmx256m -Dhttps.proxyHost=tier2-proxy -Dhttps.proxyPort=3001 -Djavax.net.ssl.trustStore=/trust/cacerts -Djavax.net.ssl.trustStorePassword=changeit"
      FUSEKI_BASE_URL: http://fuseki:3030
      ADMIN_USERNAME: admin
      ADMIN_PASSWORD: admin1234
      NOTIFICATION_ENABLED: "false"          # no apprise for the schema manager, as simpl-real (the chart sets appriseNotification)
      SEMANTIC_VALIDATION_ENABLED: "false"   # no vocabulary manager (deviation D53)
      EMAIL_ADDRESS: notifications@simpl.local
    volumes:
      - edc-trust-auth-vol:/trust:ro
    ports: ["127.0.0.1:52412:8085"]
    mem_limit: 640m
    healthcheck:
      test: ["CMD-SHELL", "wget -qO- http://localhost:8085/health >/dev/null"]
      interval: 10s
      retries: 60
      start_period: 30s
    depends_on:
      fuseki: {{condition: service_healthy}}
      edc-trust-auth: {{condition: service_completed_successfully}}
    networks:
      full:
        aliases: [schema-manager-service]

  quality-scoring-service:
    # quality-scoring-service 1.0.0 (authority-gaia-x-edc 1.2.7 values.yaml quality_scoring_service); replaces the qualityscoring stub. Chart: port 8080, no env.
    <<: *common
    image: {IMG['qss']}
    environment:
      JAVA_TOOL_OPTIONS: "-Xmx256m -Xss512k"
    ports: ["127.0.0.1:52413:8080"]
    mem_limit: 512m
    healthcheck:
      test: ["CMD-SHELL", "wget -qO- http://localhost:8080/health >/dev/null"]
      interval: 10s
      retries: 60
      start_period: 30s
    networks:
      full:
        aliases: [quality-scoring-service]

  federated-catalogue:
    # catalogue-be (fc-service) 1.1.1 (values.yaml xsfc_catalogue). Env of simpl-real, database fed_cat (own owner), quality scoring is the real service. Neo4j stays out (see simpl-real README).
    <<: *common
    image: {IMG['fc']}
    environment:
      JAVA_TOOL_OPTIONS: "-Xmx384m"
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/fed_cat
      SPRING_DATASOURCE_USERNAME: fed_cat
      SPRING_DATASOURCE_PASSWORD: fed_cat
      GRAPHSTORE_URI: bolt://neo4j:7687
      GRAPHSTORE_USER: neo4j
      GRAPHSTORE_PASSWORD: neo12345
      SPRING_NEO4J_URI: bolt://neo4j:7687
      SPRING_NEO4J_AUTHENTICATION_USERNAME: neo4j
      SPRING_NEO4J_AUTHENTICATION_PASSWORD: neo12345
      KAFKA_BOOTSTRAP_SERVERS: kafka:9092
      SMS_URL: http://schema-manager-service:8085
      FC_CALLBACK_URL: http://xsfc-service:8081
      SCHEMA_MANAGER_SUBSCRIPTION_ENABLED: "true"
      QUALITY_SCORING_VALIDATE_ENABLED: "true"
      QUALITY_SCORING_URL: http://quality-scoring-service:8080
      OTEL_SDK_DISABLED: "true"
    ports: ["127.0.0.1:52410:8081"]
    mem_limit: 896m
    healthcheck:
      test: ["CMD-SHELL", "wget -qO- http://localhost:8081/health >/dev/null"]
      interval: 10s
      retries: 90
      start_period: 60s
    depends_on:
      postgres: {{condition: service_healthy}}
      kafka: {{condition: service_healthy}}
      schema-manager: {{condition: service_healthy}}
      quality-scoring-service: {{condition: service_healthy}}
    networks:
      full:
        aliases: [xsfc-service]

  catalogue-adapter:
    # query-mapper-adapter-be 1.1.26 (values.yaml adapter, chart poc-charts, fullnameOverride adapter, port 8084)
    <<: *common
    image: {IMG['adapter']}
    environment:
      JAVA_TOOL_OPTIONS: "-Xmx256m"
      FEDERATED_CATALOOGUE_CLIENT_URL: http://xsfc-service:8081     # sic, upstream typo (simpl-real README)
      OTEL_SDK_DISABLED: "true"
    ports: ["127.0.0.1:52411:8084"]
    mem_limit: 576m
    healthcheck:
      test: ["CMD-SHELL", "wget -qO- http://localhost:8084/health >/dev/null"]
      interval: 10s
      retries: 60
      start_period: 30s
    depends_on:
      federated-catalogue: {{condition: service_healthy}}
    networks:
      full:
        aliases: [adapter-service]

  schema-manager-fe:
    # schema-manager-fe 1.8.0 (values.yaml simpl_schema_manager_ui): static nginx, env-config.js mounted as the chart's init container writes it
    image: {IMG['smfe']}
    platform: linux/amd64
    restart: unless-stopped
    volumes:
      - ./catalogue/schema-manager-fe-env-config.js:/usr/share/nginx/html/env-config.js:ro
    mem_limit: 64m
    healthcheck:
      test: ["CMD-SHELL", "curl -fs http://127.0.0.1:8080/ >/dev/null"]
      interval: 10s
      retries: 30
    networks: [full]

  catalogue-bootstrap:
    # one-shot, idempotent: demo shape into the schema manager, SIMPL ontology into the federated catalogue (stands in for authority-cc-chart import-ttl job)
    image: curlimages/curl:8.10.1
    entrypoint: ["/bin/sh", "/bootstrap.sh"]
    volumes:
      - ./catalogue/bootstrap.sh:/bootstrap.sh:ro
      - ./test-data/catalogue:/data:ro
    depends_on:
      federated-catalogue: {{condition: service_healthy}}
      schema-manager: {{condition: service_healthy}}
    networks: [full]
    restart: "no"
    mem_limit: 64m

  stubs-min:
    # the only stand-ins left (D12, D13): VC issuer for sd-tooling and the workflow definition call of template 13. Logs every request.
    image: python:3.12-alpine
    command: ["python", "-u", "/stubs_min.py"]
    volumes: ["./catalogue/stubs_min.py:/stubs_min.py:ro"]
    ports: ["127.0.0.1:52490:8080"]
    mem_limit: 64m
    healthcheck:
      test: ["CMD-SHELL", "wget -qO- http://127.0.0.1:8080/health >/dev/null"]
      interval: 10s
      retries: 20
    networks: [full]
    restart: unless-stopped
"""
    s += trust_oneshot("edc-trust-auth", "tier2-proxy", "truststore for the schema manager: JDK cacerts + local CA + the authority Tier 2 proxy certificate (chart importProxyCert, schema-manager-be v1.0.2 deployment.yaml:95-125)")
    return s


def agent(x):
    a = AG[x]; p = a["ports"]
    be = f"https://participant.be.{x}.{SUF}:8443"
    t2 = f"https://tls.participant.{x}.{SUF}:8443"
    ap = f"http://authentication-provider-be-{x}:8080"
    prov = x == "prov"
    s = f"""
  # ======================================================================= {a['title']} agent ({x}): data parts (provider-data1 1.9.7 / consumer-data1 1.9.12, provider-gaia-x-edc 1.2.8 / consumer-gaia-x-edc 1.2.6)
"""
    s += trust_oneshot(f"edc-trust-{x}", f"tier2-proxy-{x}", f"truststore for the EDC: JDK cacerts + local CA + the proxy certificate of the {x} Tier 2 proxy (connector-be v1.1.3 importProxyCert init container and __cacert_entrypoint.sh)")
    s += f"""
  edc-{x}:
    # connector-be 1.1.3 with the OFFB-31 patch (D17). As the chart (deployment.yaml:133-183 of connector-be v1.1.3) it runs with -Dhttps.proxyHost/Port set to the Tier 2 proxy
    # of the agent and trusts the proxy certificate; identity attributes come from the REAL Authentication Provider (client.authenticationprovider.url, values-provider.yaml:31),
    # no mocked.agent.identity.attributes, no registry glue. Ports 19191-19194, 19291 as simpl-real (the chart's 29xxx are renamed in the Tier 2 routes, D49).
    restart: unless-stopped
    platform: linux/amd64
    image: {IMG['edc']}
    environment:
      JAVA_TOOL_OPTIONS: "-Xmx320m -Xss512k -Dhttps.proxyHost=tier2-proxy-{x} -Dhttps.proxyPort=3001 -Djavax.net.ssl.trustStore=/trust/cacerts -Djavax.net.ssl.trustStorePassword=changeit"
      OTEL_JAVAAGENT_ENABLED: "false"
      OTEL_SDK_DISABLED: "true"
      web.http.port: "19191"
      web.http.path: /api
      web.http.management.port: "19193"
      web.http.management.path: /management
      web.http.protocol.port: "19194"
      web.http.protocol.path: /protocol
      web.http.control.port: "19192"
      web.http.control.path: /control
      web.http.public.port: "19291"
      web.http.public.path: /public
      edc.api.auth.key: password
      edc.dsp.callback.address: {t2}/edc/protocol        # chart: callbackAddress (https://tls.participant.<ns>.<suffix>/edc) + protocolPath
      edc.participant.id: ${{{x.upper()}_PARTICIPANT_ID:-{x}}}   # chart: edcParticipantId = namespace. The adapter writes the AP participant id as assigner into the policy, the agreement carries this id, EDC compares them (D50): catalogue/set-ids.sh sets the variable
      # Phase 5 (D64): the OFFB-31 membership guard of the patched connector (real-stack/offb31/README.md). The status of the counterparty is read from the Off-boarding shim (interface I9), the address
      # map names the AP participant ids (D50); both come from .env (catalogue/set-ids.sh), empty = guard off as in phases 3 and 4. Cache of ACTIVE answers 10 s (offb31 demo value, default 300).
      simpl.membership.status.url: ${{OFFB_STATUS_URL:-}}
      simpl.membership.address.map: ${{OFFB_ADDRESS_MAP:-}}
      simpl.membership.cache.seconds: "10"
      edc.ids.id: urn:connector:{x}
      edc.component.id: {x}
      edc.dataplane.api.public.baseurl: http://edc-{x}:19291/public
      edc.dataplane.token.validation.endpoint: http://edc-{x}:19191/api/v1/validation/token
      edc.dataplane.embedded.enabled: "true"
      edc.datasource.default.url: jdbc:postgresql://postgres:5432/{a['edc_db']}
      edc.datasource.default.user: {a['edc_db']}
      edc.datasource.default.password: {a['edc_db']}
      edc.datasource.policy.driver-class-name: org.postgresql.Driver
      edc.datasource.policy.url: jdbc:postgresql://postgres:5432/{a['edc_db']}
      edc.datasource.policy.user: {a['edc_db']}
      edc.datasource.policy.password: {a['edc_db']}
      edc.sql.schema.autocreate: "true"
      client.authenticationprovider.url: {ap}/tier1/v2
      contractmanager.extension.enabled: "false"
      contractmanager.apikey: test
      contractmanager.url: http://localhost:1/contract/v1
      transfer.extension.enabled: "false"                # as simpl-real: the asset orchestrator is out of scope (D13)
      transfer.externalapp.url: http://localhost:1/trigger
      fr.gxfs.s3.access.key: minioadmin
      fr.gxfs.s3.secret.key: minioadmin
      fr.gxfs.s3.endpoint: http://localhost:9000
      edc.kafka.bootstrap.servers: kafka:9092
      edc.kafka.security.protocol: PLAINTEXT
      edc.kafka.acl.enabled: "false"
    volumes:
      - edc-trust-{x}-vol:/trust:ro
    ports: ["127.0.0.1:{p['edc']}:19193"]
    mem_limit: 640m
    healthcheck:
      test: ["CMD-SHELL", "wget -S -O /dev/null http://127.0.0.1:19193/management 2>&1 | grep -q 'HTTP/'"]   # any HTTP answer: the management port is up (no health endpoint in this EDC build)
      interval: 10s
      retries: 60
      start_period: 40s
    depends_on:
      postgres: {{condition: service_healthy}}
      edc-trust-{x}: {{condition: service_completed_successfully}}
    networks: [full]

  edc-connector-adapter-{x}:
    # edc-connector-adapter-be 1.19.2 (provider-data1 1.9.7 / consumer-data1 1.9.12). Env of simpl-real; tier2BaseUrl as the chart (https://tls.participant.<ns>.<suffix>/edc).
    <<: *common
    image: {IMG['edca']}
    environment:
      JAVA_TOOL_OPTIONS: "{JVM}"
      SPRING_PROFILES_ACTIVE: {a['profile']}
      EDC_CONNECTOR_BASE_URL: http://edc-{x}:19193
      EDC_CONNECTOR_TIER2_BASE_URL: {t2}/edc
      EDC_CONNECTOR_PARTICIPANT_ID: ${{{x.upper()}_PARTICIPANT_ID:-{x}}}
      EDC_CONNECTOR_API_KEY_VALUE: password
      SPRING_KAFKA_BOOTSTRAP_SERVERS: kafka:9092
      KAFKA_AUTH_TYPE: ""
      KAFKA_AUTH_SASL_USERNAME: dummy
      KAFKA_AUTH_SASL_PASSWORD: dummy
      KAFKA_FATAL_IF_BROKER_NOT_AVAILABLE: "false"
{"      FEDERATED_CATALOGUE_TIER2_GATEWAY_URI: " + AUTH_T2 + chr(10) + "      FEDERATED_CATALOGUE_TIER2_GATEWAY_PATH_PREFIX: /fc" + chr(10) if prov else ""}      OTEL_SDK_DISABLED: "true"
    volumes: {TLS_VOLS}
    ports: ["127.0.0.1:{p['edca']}:8080"]
    mem_limit: 640m
{HC_WGET('http://localhost:8080/actuator/health/liveness')}    depends_on:
      edc-{x}: {{condition: service_healthy}}
      kafka: {{condition: service_healthy}}

  init-schemas-{x}:
    image: busybox:1.36
    command: ["sh", "-c", "chown -R 1001:1001 /data"]
    volumes: ["schemas-{x}:/data"]
    networks: [full]
    restart: "no"

  schema-sync-{x}:
    # schema-sync-adapter-be 1.8.1. Env of simpl-real; Tier 2 URL of the schema manager and webhook target as the chart (provider-data1 1.9.7 application.yaml schema_sync_adapter);
    # the Feign client takes the mTLS key pair and credential from the REAL AP (AUTHENTICATION_PROVIDER_SERVICE_URL).
    <<: *common
    image: {IMG['sync']}
    environment:
      JAVA_TOOL_OPTIONS: "{JVM}"
      SPRING_DATASOURCE_MAIN_JDBC_URL: jdbc:postgresql://postgres:5432/{a['sync_db']}?ssl=false
      SPRING_DATASOURCE_MAIN_USERNAME: {a['sync_db']}
      SPRING_DATASOURCE_MAIN_PASSWORD: {a['sync_db']}
      KAFKA_BOOTSTRAP_SERVERS: kafka:9092
      KAFKA_AUTH_TYPE: NONE
      KAFKA_CONSUMER_GROUP_ID: schema-sync-adapter-{x}
      KAFKA_FATAL_IF_BROKER_NOT_AVAILABLE: "false"
      KAFKA_TOPIC_PROCESS_SCHEMA_EVENT: schema-sync-adapter-{x}
      SCHEMA_MANAGER_TIER2_GATEWAY_URL: {AUTH_T2}
      SCHEMA_MANAGER_TIER2_GATEWAY_PATH_PREFIX: /schema-manager
      WEBHOOK_REGISTRATION_TARGET_URL: {t2}/schema-sync-adapter
      SCHEMA_SYNC_SERVICE_REPOSITORY_PATH: /home/simpluser/data/schemas
      JOB_SYNC_SCHEMA_MANAGER_INITIAL_DELAY_SECONDS: "10"
      JOB_SYNC_SCHEMA_MANAGER_INTERVAL_SECONDS: "60"
      AUTHENTICATION_PROVIDER_SERVICE_URL: {ap}
      OTEL_SDK_DISABLED: "true"
    volumes:
      - schemas-{x}:/home/simpluser/data/schemas
      - ./certs/cacerts:/etc/simpl-full/cacerts:ro
    ports: ["127.0.0.1:{p['sync']}:8080"]
    mem_limit: 768m
{HC_WGET('http://localhost:8080/actuator/health/liveness')}    depends_on:
      postgres: {{condition: service_healthy}}
      kafka: {{condition: service_healthy}}
      init-schemas-{x}: {{condition: service_completed_successfully}}
      authentication-provider-be-{x}: {{condition: service_healthy}}

  validation-{x}:
    # validation-be 1.21.1 (chart sd-validation). No state, no AP.
    <<: *common
    image: {IMG['val']}
    environment:
      JAVA_TOOL_OPTIONS: "-XX:-UseBASE64Intrinsics -Xmx256m -Xss512k"
      OTEL_SDK_DISABLED: "true"
    ports: ["127.0.0.1:{p['val']}:8080"]
    mem_limit: 640m
{HC_WGET('http://localhost:8080/actuator/health/liveness')}
  catalogue-client-be-{x}:
    # catalogue-client-be (xfsc-advsearch-be) 1.27.0. Env names from catalogue-client-be v1.27.0 charts/templates/deployment.yaml, URLs as the chart
    # (data1 application.yaml xfsc_advsearch_be: catalogueAdapter /adapter, federatedCatalogue /fc, schemaManager /schema-manager, all on the authority Tier 2 URL).
    <<: *common
    image: {IMG['cbe']}
    environment:
      JAVA_TOOL_OPTIONS: "{JVM}"
      CATALOGUE_ADAPTER_TIER2_GATEWAY_URL: {AUTH_T2}
      CATALOGUE_ADAPTER_TIER2_GATEWAY_PATH_PREFIX: /adapter
      FEDERATED_CATALOGUE_TIER2_GATEWAY_URL: {AUTH_T2}
      FEDERATED_CATALOGUE_TIER2_GATEWAY_PATH_PREFIX: /fc
      SCHEMA_MANAGER_TIER2_GATEWAY_URL: {AUTH_T2}
      SCHEMA_MANAGER_TIER2_GATEWAY_PATH_PREFIX: /schema-manager
      AUTHENTICATION_PROVIDER_SERVICE_URL: {ap}
      SCHEMA_SYNC_ADAPTER_SERVICE_URL: http://schema-sync-{x}:8080
      SCHEMA_SYNC_SERVICE_REPOSITORY_PATH: /home/simpluser/data/schemas
      OTEL_SDK_DISABLED: "true"
    volumes:
      - schemas-{x}:/home/simpluser/data/schemas:ro
      - ./certs/cacerts:/etc/simpl-full/cacerts:ro
    ports: ["127.0.0.1:{p['cbe']}:8080"]
    mem_limit: 640m
{HC_WGET('http://localhost:8080/actuator/health/liveness')}    depends_on:
      schema-sync-{x}: {{condition: service_started}}
      authentication-provider-be-{x}: {{condition: service_healthy}}

  catalogue-ui-{x}:
    # catalogue-client-fe 2.10.1 (consumer-gaia-x-edc 1.2.6 / provider-gaia-x-edc 1.2.8 simpl_catalogue_client). Astro server: it talks to Keycloak and the Tier 1 gateway of its agent
    # with the real names (the simpl-real network trick and fake bearer router are gone), trusts the local CA through NODE_EXTRA_CA_CERTS.
    restart: unless-stopped
    platform: linux/amd64
    image: {IMG['cfe']}
    environment:
      NODE_OPTIONS: "--max-old-space-size=192"
      NODE_EXTRA_CA_CERTS: /etc/simpl-full/ca.crt
      PUBLIC_AUTH_KEYCLOAK_SERVER_URL: {be}
      PUBLIC_AUTH_KEYCLOAK_REALM: participant
      PUBLIC_AUTH_KEYCLOAK_CLIENT_ID: frontend-cli
      PUBLIC_FC_DATA_URL: {AUTH_T2}/fc
      PUBLIC_SEARCH_API_URL: {be}/xfsc-advsearch-be
      PUBLIC_SEARCH_API_VERSION: v1
      PUBLIC_CONTRACT_CONSUMPTION_API_URL: {be}/contract-consumption
      PUBLIC_CONTRACT_CONSUMPTION_API_VERSION: v1
      PUBLIC_AGENT_TYPE: consumer         # chart default (values.yaml env), neither gaia-x-edc chart overrides it
      PUBLIC_ALLOWED_DOMAINS: "**.{SUF}"
      USE_MOCK_APIS: "false"
    volumes: ["./certs/ca.crt:/etc/simpl-full/ca.crt:ro"]
    ports: ["127.0.0.1:{p['cfe']}:4321"]
    mem_limit: 384m
    healthcheck:
      test: ["CMD-SHELL", "curl -fs http://127.0.0.1:4321/status >/dev/null"]
      interval: 10s
      retries: 30
      start_period: 15s
    depends_on:
      catalogue-client-be-{x}: {{condition: service_started}}
    networks: [full]
"""
    if prov:
        s += f"""
  simpl-files-{x}:
    # simpl-files 1.4.0 (provider-data1 1.9.7), public as https://files.prov.simpl.test:8443 (Caddy)
    image: {IMG['files']}
    restart: unless-stopped
    ports: ["127.0.0.1:{p['files']}:80"]
    mem_limit: 64m
    networks: [full]

  sd-tooling-{x}:
    # sd-tooling-be 1.31.0. Env names from sd-tooling-be v1.31.0 charts/templates/deployment.yaml, values of simpl-real. The VC issuer and the workflow call stay on stubs-min (D12, D13).
    <<: *common
    image: {IMG['sdt']}
    environment:
      JAVA_TOOL_OPTIONS: "{JVM}"
      CONNECTOR_ADAPTER_SERVICE_URL: http://edc-connector-adapter-{x}:8080
      SCHEMA_SYNC_ADAPTER_SERVICE_URL: http://schema-sync-{x}:8080
      SCHEMA_SYNC_SERVICE_REPOSITORY_PATH: /home/simpluser/data/schemas
      VALIDATION_SERVICE_URL: http://validation-{x}:8080
      VALIDATION_ENABLED: "true"
      AUTHENTICATION_PROVIDER_SERVICE_URL: {ap}
      VC_ISSUER_SERVICE_URL: http://stubs-min:8080/vcIssuerService
      VC_ISSUER_API_KEY: apikey
      VC_ISSUER_CLIENT_ID: actor_1
      ASSET_ORCHESTRATOR_SERVICE_URL: http://stubs-min:8080
      CATALOGUE_ADAPTER_TIER2_GATEWAY_URL: {AUTH_T2}
      CATALOGUE_ADAPTER_TIER2_GATEWAY_PATH_PREFIX: /adapter
      FEDERATED_CATALOGUE_TIER2_GATEWAY_URL: {AUTH_T2}
      FEDERATED_CATALOGUE_TIER2_GATEWAY_PATH_PREFIX: /fc
      OTEL_SDK_DISABLED: "true"
    volumes:
      - schemas-{x}:/home/simpluser/data/schemas:ro
      - ./certs/cacerts:/etc/simpl-full/cacerts:ro
    ports: ["127.0.0.1:{p['sdt']}:8080"]
    mem_limit: 640m
{HC_WGET('http://localhost:8080/actuator/health/liveness')}    depends_on:
      edc-connector-adapter-{x}: {{condition: service_started}}
      validation-{x}: {{condition: service_started}}
      schema-sync-{x}: {{condition: service_started}}
      stubs-min: {{condition: service_healthy}}
      authentication-provider-be-{x}: {{condition: service_healthy}}

  sd-ui-{x}:
    # sd-tooling-fe 1.17.1 (provider-gaia-x-edc 1.2.8 sd_ui). Astro server on 4322. The signer, the asset orchestrator and the infrastructure URL of the chart point to services this stack does not run.
    restart: unless-stopped
    platform: linux/amd64
    image: {IMG['sdui']}
    environment:
      NODE_OPTIONS: "--max-old-space-size=192"
      NODE_EXTRA_CA_CERTS: /etc/simpl-full/ca.crt
      PUBLIC_AUTH_KEYCLOAK_SERVER_URL: {be}
      PUBLIC_AUTH_KEYCLOAK_REALM: participant
      PUBLIC_AUTH_KEYCLOAK_CLIENT_ID: frontend-cli
      PUBLIC_CREATION_WIZARD_API_URL: {be}/sdtooling-api
      PUBLIC_CREATION_WIZARD_API_VERSION: v2
      PUBLIC_SIGNER_URL: {be}/signer
      PUBLIC_ASSET_ORCHESTRATOR_API_URL: {be}/asset-orchestrator
      PUBLIC_DEPLOYMENT_SCRIPT_UPLOAD_URL: https://infrastructure-be.prov.{SUF}:8443/api/infrastructureProvisioning/v1/scripts?active=true&size=1000
      PUBLIC_ALLOWED_DOMAINS: "**.{SUF}"
    volumes: ["./certs/ca.crt:/etc/simpl-full/ca.crt:ro"]
    ports: ["127.0.0.1:{p['sdui']}:4322"]
    mem_limit: 384m
    healthcheck:
      test: ["CMD-SHELL", "curl -fs http://127.0.0.1:4322/status >/dev/null"]
      interval: 10s
      retries: 30
      start_period: 15s
    depends_on:
      sd-tooling-{x}: {{condition: service_started}}
    networks: [full]
"""
    else:
        s += f"""
  contract-consumption-{x}:
    # contract-consumption-adapter-be 1.25.1 (consumer-data1 1.9.12)
    <<: *common
    image: {IMG['cc']}
    environment:
      JAVA_TOOL_OPTIONS: "{JVM}"
      CONNECTOR_ADAPTER_SERVICE_URL: http://edc-connector-adapter-{x}:8080
      VALIDATION_SERVICE_URL: http://validation-{x}:8080
      OTEL_SDK_DISABLED: "true"
    volumes: {TLS_VOLS}
    ports: ["127.0.0.1:{p['cc']}:8080"]
    mem_limit: 640m
{HC_WGET('http://localhost:8080/actuator/health/liveness')}    depends_on:
      edc-connector-adapter-{x}: {{condition: service_started}}
      validation-{x}: {{condition: service_started}}
"""
    return s


def compose():
    out = [f"""# Phase 4: authority catalogue chain and the data parts of the provider and the consumer agent. GENERATED by catalogue/gen.py, edit the generator, not this file.
# Merged with docker-compose.yml and docker-compose.agents.yml through COMPOSE_FILE in .env (project simpl-full). Sources are listed in catalogue/gen.py.
# Every call that used the stubs of simpl-real now goes to the real Authentication Provider of the agent or the real quality scoring service; stubs-min keeps the VC issuer
# and the workflow definition call only.
name: simpl-full
x-common: &common
  restart: unless-stopped
  platform: linux/amd64
  networks: [full]
services:
  proxy:
    volumes:
      - ./proxy/catalogue.Caddyfile:/etc/caddy/catalogue.Caddyfile:ro
"""]
    out.append(authority())
    for x in AG:
        out.append(agent(x))
    out.append("""
networks:
  full:

volumes:
  fusekidata:
  edc-trust-auth-vol:
""")
    for x in AG:
        out.append(f"  edc-trust-{x}-vol:\n  schemas-{x}:\n")
    open(os.path.join(FULL, "docker-compose.catalogue.yml"), "w").write("".join(out))


def caddy():
    s = ["# Phase 4: Caddy sites of the catalogue chain UIs (generated by catalogue/gen.py, imported by proxy/Caddyfile). Tier 2 hosts never pass here.\n"]

    def site(host, upstream, note):
        s.append(f"""
# {note}
https://{host}:8443 {{
	import tls_local
	handle /__proxy/health {{
		respond "ok" 200
	}}
	handle {{
		reverse_proxy {upstream}
	}}
}}
""")
    site(f"schema-manager-fe.auth.{SUF}", "schema-manager-fe:8080", "authority: schema manager UI (schema-manager-fe 1.8.0)")
    for x in AG:
        site(f"catalogue-ui.{x}.{SUF}", f"catalogue-ui-{x}:4321", f"{x}: catalogue UI (catalogue-client-fe 2.10.1)")
    site(f"sd-ui.prov.{SUF}", "sd-ui-prov:4322", "prov: SD UI (sd-tooling-fe 1.17.1)")
    site(f"files.prov.{SUF}", "simpl-files-prov:80", "prov: simpl-files 1.4.0 (contract template and SLA documents)")
    open(os.path.join(FULL, "proxy/catalogue.Caddyfile"), "w").write("".join(s))


if __name__ == "__main__":
    compose(); caddy()
    print("generated")
