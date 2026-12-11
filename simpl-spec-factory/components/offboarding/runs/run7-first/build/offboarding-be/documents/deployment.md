# Deployment

Deploy with the Helm chart in `charts/` (one Deployment, one Service with ports http 8080 and management 8081). Put the secrets in the secret named by `existingSecret` and the agent mTLS material in `agentTlsSecret`. The service is stateless: several replicas may run; the lock, the outbox and the job locks (ShedLock) live in PostgreSQL. Expose only port 8080 behind the Tier 1 gateway; keep 8081 inside the cluster for probes and Prometheus.
