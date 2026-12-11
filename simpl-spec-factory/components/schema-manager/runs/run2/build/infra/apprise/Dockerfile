# Apprise (notification relay of D41) with the Debian and Python security fixes that the upstream image does not have yet.
FROM caronc/apprise:latest@sha256:f45f635d939ec647b5f99a410020ee8fc17eea122290137072d3b5825af0703f
RUN apt-get update \
 && apt-get -y --no-install-recommends upgrade \
 && rm -rf /var/lib/apt/lists/* \
 && (python3 -m pip install --no-cache-dir --upgrade "setuptools==84.2.1" || pip install --no-cache-dir --upgrade "setuptools==84.2.1")
