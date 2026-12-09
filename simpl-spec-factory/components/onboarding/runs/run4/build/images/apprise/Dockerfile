# Notification relay (Apprise API) used by the backend for e-mail: pinned upstream image
# with its OS packages patched.
FROM caronc/apprise:latest@sha256:f45f635d939ec647b5f99a410020ee8fc17eea122290137072d3b5825af0703f
RUN apt-get update && apt-get -y upgrade && apt-get clean && rm -rf /var/lib/apt/lists/*
