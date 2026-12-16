"""Compare standalone builds with the old universal APK. Use apksigner separately."""
from hashlib import sha256
from pathlib import Path
from sys import argv
from zipfile import ZipFile, ZIP_STORED

def inspect_apk(path):
    with ZipFile(path) as apk:
        entries = {}
        for entry in apk.infolist():
            name = entry.filename
            # AGP generates these startup profiles for release builds only.
            if name in {"assets/dexopt/baseline.prof", "assets/dexopt/baseline.profm"}:
                continue
            if name.startswith(("assets/", "lib/")):
                if name.endswith((".onnx", ".tflite", ".so")) and entry.compress_type != ZIP_STORED:
                    raise ValueError(f"{name} must stay directly accessible")
                entries[name] = sha256(apk.read(entry)).digest()
        return entries

if __name__ == "__main__":
    if len(argv) < 3:
        raise SystemExit("python verify_apks.py old.apk new.apk=all arm.apk=armeabi-v7a,arm64-v8a")
    old = Path(argv[1])
    original = inspect_apk(old)
    for arg in argv[2:]:
        filename, requested = arg.rsplit("=", 1)
        target = Path(filename)
        expected = {k: v for k, v in original.items() if requested == "all" or
                    k.startswith("assets/") or k.split("/")[1] in requested.split(",")}
        actual = inspect_apk(target)
        if actual != expected or not any(k.endswith(".so") for k in actual):
            raise ValueError(f"Model, asset or native library mismatch in {filename}")
        size = target.stat().st_size
        print(f"{target.name}: {size:,} bytes, {100*(1-size/old.stat().st_size):.1f}% smaller, assets and native libraries verified")
