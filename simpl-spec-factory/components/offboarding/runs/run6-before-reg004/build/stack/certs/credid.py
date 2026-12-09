#!/usr/bin/env python3
"""credentialId of decision D119.

'z' + base58btc( 0x12 0x20 + SHA-256( DER SubjectPublicKeyInfo of the certificate ) ).
Usage: credid.py <certificate.pem>
"""
import hashlib
import subprocess
import sys

ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"


def base58btc(data: bytes) -> str:
    n = int.from_bytes(data, "big")
    out = ""
    while n > 0:
        n, r = divmod(n, 58)
        out = ALPHABET[r] + out
    pad = len(data) - len(data.lstrip(b"\x00"))
    return ALPHABET[0] * pad + out


def spki_der(cert_pem_path: str) -> bytes:
    pub = subprocess.run(["openssl", "x509", "-in", cert_pem_path, "-pubkey", "-noout"],
                         check=True, capture_output=True).stdout
    return subprocess.run(["openssl", "pkey", "-pubin", "-outform", "DER"],
                          input=pub, check=True, capture_output=True).stdout


def credential_id(cert_pem_path: str) -> str:
    digest = hashlib.sha256(spki_der(cert_pem_path)).digest()
    return "z" + base58btc(bytes([0x12, 0x20]) + digest)


if __name__ == "__main__":
    print(credential_id(sys.argv[1]))
