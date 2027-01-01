#!/usr/bin/env python3
"""Fetch the exact pinned TinyASR model assets for a source checkout."""
from hashlib import sha256
from pathlib import Path
from urllib.request import urlopen
from shutil import copyfileobj
from time import sleep

ROOT = Path(__file__).resolve().parents[1] / "app/src/main/assets"
BASE = "https://huggingface.co/TelegramMessenger/TinyASR/resolve/7a22af6ecb5b28aab96afb92be6b528b079a4d7d/models/"
MODELS = {
    "tinylid.bin.gz": "40237963d6012b31ac8a62a3efe887f0a1a1a07ed6dd99bf0b3e48b739029876",
    "silero_vad.onnx.gz": "4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13",
}
def download_verified(urls, target, valid):
    last = None
    for attempt in range(3):
        for url in urls:
            try:
                with urlopen(url, timeout=120) as response, target.open("wb") as out:
                    copyfileobj(response, out)
                if not valid(target):
                    raise ValueError(f"Verification failed for {target.name}")
                return
            except Exception as err:
                last = err
                print(f"Download attempt {attempt + 1} failed: {err}", flush=True)
        if attempt < 2:
            sleep(2 ** attempt)
    raise RuntimeError(f"Unable to fetch {target.name}") from last

ROOT.mkdir(parents=True, exist_ok=True)
# Avoid carrying assets left by older builds.
for obsolete in ("tinypar.tpar.gz", "en-fa.tzf.gz"):
    (ROOT / obsolete).unlink(missing_ok=True)
for name, checksum in MODELS.items():
    target = ROOT / name
    if target.exists() and sha256(target.read_bytes()).hexdigest() == checksum:
        print(f"{name}: already verified")
        continue
    temp = target.with_suffix(target.suffix + ".part")
    try:
        # Tinypar is the official upstream model, pinned independently of the speech models.
        url = ("https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/" + name) if name == "tinypar.tpar.gz" else BASE + name
        urls = [url]
        if name == "tinypar.tpar.gz":
            urls.append("https://media.githubusercontent.com/media/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/"+name)
        else:
            urls.append("https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/"+name)
        download_verified(urls, temp, lambda p: sha256(p.read_bytes()).hexdigest() == checksum)
        temp.replace(target)
        print(f"{name}: downloaded and verified")
    finally:
        temp.unlink(missing_ok=True)


# Persian v2 supports embedded English words. Validate the exact pinned Git blob
# from upstream, not a mutable release or mirror. Retain the previous EN/FA asset.
from hashlib import sha1
from gzip import open as gzip_open
COMMIT = "c2e03f26442ab2e4b9e14c3919a85eede2f86d84"
def pinned_blob(source_name, destination, size, expected):
    def valid(path):
        if not path.is_file() or path.stat().st_size != size:
            return False
        h = sha1(f"blob {size}\0".encode("ascii"))
        with path.open("rb") as stream:
            for chunk in iter(lambda: stream.read(65536), b""):
                h.update(chunk)
        return h.hexdigest() == expected
    if valid(destination):
        print(f"{destination.name}: already verified")
        return
    temp = destination.with_suffix(destination.suffix + ".part")
    try:
        urls = [f"https://raw.githubusercontent.com/dkaraush/tinyasr/{COMMIT}/models/{source_name}",
                f"https://media.githubusercontent.com/media/dkaraush/tinyasr/{COMMIT}/models/{source_name}",
                f"https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/{source_name}"]
        download_verified(urls, temp, valid)
        with gzip_open(temp, "rb") as model:
            if model.read(3) != b"TZF":
                raise ValueError("Invalid TZF model")
        temp.replace(destination)
        print(f"{destination.name}: downloaded and verified; SHA-256 {sha256(destination.read_bytes()).hexdigest()}")
    finally:
        temp.unlink(missing_ok=True)

pinned_blob("fa.tzf.gz", ROOT / "fa-v2.tzf.gz", 35815700, "548616f1c77cf1bc24e23b851b1d4f83310f2871")
# Verify the optional Spanish download without bundling it in the APK or source.
from tempfile import TemporaryDirectory
with TemporaryDirectory() as directory:
    pinned_blob("en-fa.tzf.gz", Path(directory) / "en-check.tzf.gz", 30111631, "7e05ada18689b74815f301c02157c898bbd855a5")
    pinned_blob("en-es-it-pt.tzf.gz", Path(directory) / "es-check.tzf.gz", 32201841, "fa7fd4dd5521159511303a93b307cef17dfbd7b7")
