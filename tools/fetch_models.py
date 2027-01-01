#!/usr/bin/env python3
"""Fetch the exact pinned TinyASR model assets for a source checkout."""
from hashlib import sha256
from pathlib import Path
from urllib.request import urlopen
from shutil import copyfileobj

ROOT = Path(__file__).resolve().parents[1] / "app/src/main/assets"
BASE = "https://huggingface.co/TelegramMessenger/TinyASR/resolve/7a22af6ecb5b28aab96afb92be6b528b079a4d7d/models/"
MODELS = {
    "tinypar.tpar.gz": "e8b35212b43fd673de7fd86ced813fe44a2b126132a52b1c394d227e04917f4c",
    "tinylid.bin.gz": "40237963d6012b31ac8a62a3efe887f0a1a1a07ed6dd99bf0b3e48b739029876",
    "en-fa.tzf.gz": "026ec5da9f9eede7619f2c18e1fe2766a389dd6368f998572d2edc7cb9e36411",
    "silero_vad.onnx.gz": "4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13",
}
ROOT.mkdir(parents=True, exist_ok=True)
for name, checksum in MODELS.items():
    target = ROOT / name
    if target.exists() and sha256(target.read_bytes()).hexdigest() == checksum:
        print(f"{name}: already verified")
        continue
    temp = target.with_suffix(target.suffix + ".part")
    try:
        # Tinypar is the official upstream model, pinned independently of the speech models.
        url = ("https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/" + name) if name == "tinypar.tpar.gz" else BASE + name
        with urlopen(url, timeout=60) as response, temp.open("wb") as out:
            copyfileobj(response, out)
        if sha256(temp.read_bytes()).hexdigest() != checksum:
            raise ValueError(f"SHA-256 verification failed for {name}")
        temp.replace(target)
        print(f"{name}: downloaded and verified")
    finally:
        temp.unlink(missing_ok=True)

