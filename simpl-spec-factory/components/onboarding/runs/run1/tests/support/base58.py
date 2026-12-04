"""base58btc (Bitcoin alphabet, no multibase prefix), for credentialId (D18)."""
import os

ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"


def encode(data: bytes) -> str:
    num = int.from_bytes(data, "big")
    out = ""
    while num > 0:
        num, rem = divmod(num, 58)
        out = ALPHABET[rem] + out
    pad = len(data) - len(data.lstrip(b"\0"))
    return "1" * pad + out


def credential_id(nbytes=48) -> str:
    """A valid credentialId: base58btc of nbytes random bytes (48 = SHA-384 digest)."""
    data = os.urandom(nbytes)
    while data[0] == 0:
        data = os.urandom(nbytes)
    return encode(data)
