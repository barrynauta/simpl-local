# Operations notes (NFR-06, NFR-12, ARCH-19)

## Availability

- The backend is stateless. The chart runs 2 replicas with a rolling update (`maxUnavailable: 0`) and a
  disruption budget of 1, so one pod can fail or be replaced without an outage.
- Readiness includes the store. When Fuseki is down, pods leave the load balancer and every API call answers
  503 with a problem body; liveness stays UP so pods are not restarted for a store outage.
- Fuseki is the single stateful part and the single point of failure of this build. Target: availability of the
  store host; there is no replication.

## Recovery targets

| Target | Value in this build | How |
|---|---|---|
| RPO | 24 hours | Daily dump of the dataset (below). Shorter with more frequent dumps. |
| RTO | 30 minutes | Start a new Fuseki, load the last dump, restart the backend pods. |

## Backup and restore of Fuseki

Dump all graphs (catalogue and content) as N-Quads through the graph store endpoint:

```
curl -u schema-manager:$FUSEKI_PASSWORD -H 'Accept: application/n-quads' \
  http://fuseki:3030/schemas/data > schemas-$(date +%F).nq
```

Restore into an empty dataset:

```
curl -u schema-manager:$FUSEKI_PASSWORD -X PUT -H 'Content-Type: application/n-quads' \
  --data-binary @schemas-YYYY-MM-DD.nq http://fuseki:3030/schemas/data
```

In the local stack Fuseki has no host port; run the commands from a container on the compose network. The
dump was checked on the running stack (730 quads after the smoke test).

## Design load

- Up to 100 Tomcat threads; one Fuseki update at a time (writes are serialised by the store).
- Reads: a few hundred requests per second on one pod with small pages; list pages up to 1000 items.
- Writes: tens per second; each write waits for webhook delivery (D24), so slow targets slow down writes
  (30 s read timeout, 3 attempts). Webhooks that fail 10 times are removed.
- Content up to 5 MB per version.

## Graceful shutdown

Spring graceful shutdown with 30 s per phase; in-flight requests finish before the pod stops.

## Monitoring

Prometheus metrics at `/actuator/prometheus` on the management port, among them
`schema_manager_webhook_deliveries_total` and `schema_manager_provider_emails_total` (all labels start at 0).
Logs are JSON lines with a correlation id per request.
