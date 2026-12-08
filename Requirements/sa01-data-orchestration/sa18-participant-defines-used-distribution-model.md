<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / [SA01 - Data orchestration used by a Participant](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/tree/main/sa01-data-orchestration?ref_type=heads) / 1.8 - Participant defines used distribution model
</div>

# 1.8 - Participant defines used distribution model

## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/18-participant-defines-used-distribution-model](https://simpl-programme.ec.europa.eu/book-page/18-participant-defines-used-distribution-model)

## Description

Simpl-Open shall allow a Participant to configure, for each workflow, the distribution model and required distribution parameters, including infrastructure target, based on data volume and processing complexity.

Issue ID: SIMPL-30520. Status at time of capture (15 September 2026): Proposed.

## Detailed Requirements

- **1.8.1 - Participant configures the distributed execution**: Simpl-Open shall allow a Participant to select the distribution model and execution target for a workflow. (SIMPL-30521) [Details](https://simpl-programme.ec.europa.eu/book-page/181-participant-configures-distributed-execution)
- **1.8.2 - Participant defines workflow distribution model**: Simpl-Open shall allow a Participant to define the workflow distribution model, i.e., this model treats each data workflow as a single, indivisible unit. (SIMPL-30523) [Details](https://simpl-programme.ec.europa.eu/book-page/182-participant-defines-workflow-distribution-model)
- **1.8.3 - Participant defines service distribution model**: Simpl-Open shall allow a Participant to define the service distribution model, i.e., this model breaks a workflow into its constituent services (e.g., Extract, then transform, then load). (SIMPL-30525) [Details](https://simpl-programme.ec.europa.eu/book-page/183-participant-defines-service-distribution-model)
- **1.8.4 - Participant defines sub-service distribution model**: Simpl-Open shall allow a Participant to define the sub-service distribution model, i.e., this model breaks a single service into tiny chunks (data partitioning) and processes those chunks across a specialized compute cluster (like Dask or Spark). (SIMPL-30527) [Details](https://simpl-programme.ec.europa.eu/book-page/184-participant-defines-sub-service-distribution-model)
- **1.8.5 - Participant defines used execution container cluster**: Simpl-Open shall allow a Participant to select the target Container Cluster (e.g., Kubernetes, Docker Swarm) as a required parameter for workflow and service distribution models. (SIMPL-30529) [Details](https://simpl-programme.ec.europa.eu/book-page/185-participant-defines-used-execution-container-cluster)
- **1.8.6 - Participant defines used sub-service distribution cluster**: Simpl-Open shall allow a Participant to select a Sub-Service Compute Cluster (e.g., Dask, Ray, or Spark) for high-performance data partitioning. (SIMPL-30531) [Details](https://simpl-programme.ec.europa.eu/book-page/186-participant-defines-used-sub-service-distribution-cluster)
