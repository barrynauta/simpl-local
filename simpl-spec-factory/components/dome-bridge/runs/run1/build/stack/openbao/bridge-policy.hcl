# What the Bridge may do in OpenBao (E2, AD-08): read and delete its own secrets, write none.
path "secret/data/dome-bridge/*" {
  capabilities = ["read", "delete"]
}
path "secret/metadata/dome-bridge/*" {
  capabilities = ["read", "delete"]
}
# Test names the Bridge may read but not delete, for a removal that fails (DOME-14, secretRemovalRequired).
path "secret/data/dome-bridge/protected-*" {
  capabilities = ["read"]
}
path "secret/metadata/dome-bridge/protected-*" {
  capabilities = ["read"]
}
