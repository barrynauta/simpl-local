# Steps for Barry on the Mac (full stack, phases 0 to 2)

These two steps need your password. Nothing in the build or the smoke tests waits for them: every host-side check uses
`curl --resolve <host>:8443:127.0.0.1 --cacert certs/ca.crt`, and the phase 2 browser test maps the names itself. You need them only to open the UIs
in your own Chrome (URLs and users in README.md) or to use plain `curl https://authority.be.auth.simpl.test:8443/...`.

Port note: the stack is published on **8443**, not 443. OrbStack owns `*:443` on this Mac (its own HTTPS proxy for `*.orb.local`),
so every URL carries `:8443`. This is deviation D21 in README.md.

## Step 1: make the names resolve to this Mac (needs sudo)

Simplest, no extra program. One block, copy and paste. It adds one line to `/etc/hosts`.

    echo '127.0.0.1 authority.be.auth.simpl.test authority.fe.auth.simpl.test simpl.auth.simpl.test schema-manager-fe.auth.simpl.test schema-manager-be.auth.simpl.test vocabulary-manager.auth.simpl.test participant.be.prov.simpl.test participant.fe.prov.simpl.test simpl.prov.simpl.test catalogue-ui.prov.simpl.test sd-ui.prov.simpl.test files.prov.simpl.test participant.be.cons.simpl.test participant.fe.cons.simpl.test simpl.cons.simpl.test catalogue-ui.cons.simpl.test mailpit.simpl.test offboarding.simpl.test offboarding-ui.simpl.test' | sudo tee -a /etc/hosts

Check:

    curl --cacert ~/wt-offb/simpl-demo/real-stack/full/certs/ca.crt https://authority.be.auth.simpl.test:8443/__proxy/health

Expected answer: `ok` (after step 2 you can drop `--cacert`).

Alternative (the plan's `/etc/resolver` way). It needs a DNS server that answers for the whole `simpl.test` domain, so dnsmasq:

    brew install dnsmasq
    echo 'address=/simpl.test/127.0.0.1' | sudo tee -a "$(brew --prefix)/etc/dnsmasq.conf"
    sudo brew services start dnsmasq
    sudo mkdir -p /etc/resolver
    echo 'nameserver 127.0.0.1' | sudo tee /etc/resolver/simpl.test

Use only one of the two ways. The `/etc/hosts` line is enough for everything in phases 0 to 2.

## Step 2: trust the local CA in your login keychain (no sudo, one password prompt)

The CA is created by the `certgen` service and lives in `certs/ca.crt`. Chrome and Safari use the macOS keychain.

**This CA is limited to `simpl.test` names, and that is why trusting it is safe.** It carries a critical name constraint: it can vouch for
`simpl.test` and its subdomains (and mail at `simpl.test`), and for nothing else, no other domain and no IP address. A trusted CA without that limit
could vouch for any site, for example your bank, so anyone who got hold of the CA key could read your HTTPS traffic. With the limit, even a stolen key
cannot be used for any name outside `simpl.test`, and the key is not readable by other users (mode 600). Check it yourself:

    openssl x509 -in ~/wt-offb/simpl-demo/real-stack/full/certs/ca.crt -noout -ext nameConstraints

It must print `critical`, `Permitted: DNS:simpl.test, DNS:.simpl.test, email:simpl.test` and both IP ranges under `Excluded`. If it does not, do not trust the file.
Every run of `smoke-phase2.sh` tests the limit (certificates for example.com, localhost and an IP address are refused). If you trusted an earlier CA
(from phase 0 or 1, no constraint), delete "Simpl Full Local CA" in Keychain Access first: this one has a new key and replaces it.

    security add-trusted-cert -r trustRoot -k ~/Library/Keychains/login.keychain-db ~/wt-offb/simpl-demo/real-stack/full/certs/ca.crt

macOS shows its normal password dialog. If you prefer to trust it for all users, add `-d` and run it with `sudo`
(not needed for you alone).

To undo: open Keychain Access, search for "Simpl Full Local CA", delete it. Remove the `/etc/hosts` line with `sudo nano /etc/hosts`.

## Not needed

- No change for port 443 or OrbStack.
- No change in Docker or OrbStack settings.
- `certs/ca.crt` is a throwaway CA for `*.simpl.test`. If you wipe `certs/`, run `docker compose up -d certgen` again, recreate the containers that mount `certs/cacerts` and `certs/ca.crt` (`docker compose up -d --force-recreate --no-deps proxy keycloak ...`, then restart `tier2-gateway` after the AP) and redo step 2.
