# Apprise API (D25 e-mail relay), with the glibc security fix that has a fixed Debian package
# (SECURITY-SCAN.md). The other findings of the base image have no fixed version yet.
FROM caronc/apprise@sha256:f45f635d939ec647b5f99a410020ee8fc17eea122290137072d3b5825af0703f
RUN apt-get update \
 && apt-get install -y --only-upgrade --no-install-recommends libc6 libc-bin \
 && rm -rf /var/lib/apt/lists/*
