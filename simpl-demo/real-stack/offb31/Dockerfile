FROM code.europa.eu:4567/simpl/simpl-open/integration/resource-sharing/resource-sharing-runtime/connector/connector-be:1.1.3
# OFFB-31 (AD-26 b): membership check added to SimplIdentityService, demo build, not a Simpl-Open release.
USER root
COPY connector.jar /connector.jar
USER dockerUser
