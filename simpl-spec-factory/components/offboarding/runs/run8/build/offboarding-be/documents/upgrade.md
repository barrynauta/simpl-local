# Upgrade

Liquibase applies new change sets at start with the owner role. Change sets are append only. Stop old replicas after the new ones are ready; a graceful shutdown lets calls in flight finish within 20 seconds, and the recovery job closes any attempt a stopped replica left open.
