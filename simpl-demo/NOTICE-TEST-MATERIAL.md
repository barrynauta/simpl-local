# Test material in this folder

The factory builds under `builds/` carry throwaway test material: test certificates and keys (`builds/onboarding/stack/tls`, `builds/onboarding/stack/eidas`) and test passwords (`builds/offboarding/.env`). They exist only to run the demo on a laptop, protect nothing, and must never be used outside a local test machine. The same practice as the factory exports in `simpl-spec-factory/components/*/generated/`.

The demo key pair of the real stack's stub (`real-stack/stubs/demo-*.pem`) is not committed: `real-stack/demo/clean-start.sh` generates it on first start.
