# Shared helpers for smoke-phase0.sh and smoke-phase1.sh. Source it, do not run it.
# Host side checks use curl --resolve and --cacert so nothing depends on the sudo steps in BARRY-SUDO-STEPS.md.
FULLDIR=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
CA=$FULLDIR/certs/ca.crt
NET=simpl-full_full
T1H=authority.be.auth.simpl.test
T1=$T1H:8443
PASS=0; FAIL=0
check() { # description, then a condition as a command
  local d=$1; shift
  if "$@" >/dev/null 2>&1; then PASS=$((PASS+1)); echo "ok   $d"; else FAIL=$((FAIL+1)); echo "FAIL $d"; fi
}
eq() { [ "$1" = "$2" ]; }
# contains <text> <grep -E pattern>: safe for any text (no quoting of the text into a command line;
# s_client output has a random session ticket that can hold a ' and broke the old echo '$X' checks)
contains() { grep -qE -- "$2" <<<"$1"; }
nonempty() { [ -n "$1" ] && [ "$1" != null ]; }
# hc <host> <curl args...>: curl from the Mac to a simpl.test name through the proxy on 127.0.0.1:8443 (443 is taken by OrbStack, D21), trusting the local CA
hc() { local h=$1; shift; curl -sS -m 20 --resolve "$h:8443:127.0.0.1" --cacert "$CA" "$@"; }
# in_net <image> <args...>: run a throwaway container on the compose network
in_net() { docker run --rm --network "$NET" "$@"; }
finish() {
  echo "----"; echo "passed $PASS, failed $FAIL"
  if [ "$FAIL" = 0 ]; then echo "ALL CHECKS PASSED"; else echo "SOME CHECKS FAILED"; exit 1; fi
}
