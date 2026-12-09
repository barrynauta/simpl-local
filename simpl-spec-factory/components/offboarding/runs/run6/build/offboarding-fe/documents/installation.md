# Installation, deployment and upgrade

Build and run the image:

    docker build -t offb-factory-run6-ui:local .
    docker run --rm -p 4733:80 offb-factory-run6-ui:local

The nginx inside listens on port 80 (user nginx, uid 101: the container runtime must allow binding port 80 without
root, which Docker and OrbStack do by default; on Kubernetes set `net.ipv4.ip_unprivileged_port_start=0`).
It proxies `/v1/` to `http://backend:8080` and `/tier1/v2/` to `http://stubs:8080/idp/tier1/v2/`, resolving the host
names at request time through the Docker resolver 127.0.0.11.

Runtime configuration is the file `/usr/share/nginx/html/config.json` (keycloakUrl, realm, clientId, apiBase,
idpBase). Replace it with a mounted file to change the values; no rebuild is needed.

Upgrade: build a new image, replace the container. The UI keeps no state.
