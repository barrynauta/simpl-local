# Apprise API 2.4.0 with the Debian packages upgraded (Trivy: OS findings with a fix). Test infrastructure only.
FROM caronc/apprise:latest@sha256:f45f635d939ec647b5f99a410020ee8fc17eea122290137072d3b5825af0703f
RUN apt-get update && apt-get -y upgrade && rm -rf /var/lib/apt/lists/*
