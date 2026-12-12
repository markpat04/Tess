"""Check the packaged OCR, original fonts, permissions and Android native alignment."""
import hashlib
import json
import os
from pathlib import Path
import struct
import subprocess
import zipfile

root = Path(__file__).resolve().parent
apk = root / "dist/TESS-1.1.0-S22.apk"
tools = Path(os.environ["LOCALAPPDATA"]) / "MeowJotPrototypeTools"
sdk = Path(os.environ.get("ANDROID_HOME", str(tools / "sdk")))
build_tools = sdk / "build-tools/36.0.0"
java = Path(os.environ.get("JAVA_HOME", str(tools / "jdk-17.0.21.1+2"))) / "bin/java.exe"
lock = json.loads((root / "model-lock.json").read_text(encoding="utf-8"))
fonts = {"bitcount_single.ttf", "instrument_serif.ttf", "blinker_semibold.ttf", "plex_mono.ttf", "plex_sans_regular.ttf", "plex_sans_medium.ttf", "plex_mono_regular.ttf"}
alignment = {}
with zipfile.ZipFile(apk) as archive:
    names = archive.namelist()
    assert not any("private/" in name or "make-slip.jpg" in name for name in names)
    assert not any(name.endswith((".jks", ".p12", ".keystore")) for name in names)
    for name, expected in lock["files"].items():
        actual = hashlib.sha256(archive.read("assets/ocr/" + name)).hexdigest()
        assert actual == expected, f"OCR asset changed: {name}"
    for name in names:
        if name.endswith(".dex"):
            dex = archive.read(name)
            assert b"MotionEvidenceInstrumentation" not in dex, "Test recorder must never ship"
            assert b"ReferenceFixtureKt" not in dex, "Synthetic fixture must never ship"
            assert b"public-reference-" not in dex, "Demo ledger must never ship"
    font_entries = [name for name in names if name.lower().endswith((".ttf", ".otf", ".woff", ".woff2"))]
    expected_fonts = {hashlib.sha256((root / "core/designsystem/src/main/res/font" / name).read_bytes()).hexdigest(): name for name in fonts}
    packaged_fonts = {hashlib.sha256(archive.read(name)).hexdigest() for name in font_entries}
    assert packaged_fonts == set(expected_fonts), font_entries
    assert len(font_entries) == 7, font_entries
    for name in names:
        if not name.endswith(".so"):
            continue
        binary = archive.read(name)
        assert binary[4] == 2, "Expected 64-bit native libraries"
        offset = struct.unpack_from("<Q", binary, 32)[0]
        stride, count = struct.unpack_from("<HH", binary, 54)
        load_alignments = [
            struct.unpack_from("<Q", binary, offset + i * stride + 48)[0]
            for i in range(count)
            if struct.unpack_from("<I", binary, offset + i * stride)[0] == 1
        ]
        alignment[name] = min(load_alignments)
        assert alignment[name] >= 16384, name


def run(arguments):
    return subprocess.check_output([str(value) for value in arguments], text=True, encoding="utf-8")


signature = run([java, "-jar", build_tools / "lib/apksigner.jar", "verify", "--print-certs", apk])
permissions = run([build_tools / "aapt2.exe", "dump", "permissions", apk])
assert "android.permission.INTERNET" not in permissions
assert "android.permission.MANAGE_EXTERNAL_STORAGE" not in permissions
assert "android.permission.READ_MEDIA_IMAGES" in permissions
manifest = run([build_tools / "aapt2.exe", "dump", "badging", apk])
assert "application-debuggable" not in manifest
assert "instrumentation:" not in manifest.lower()
assert "application-label:'TESS'" in manifest
assert "minSdkVersion:'31'" in manifest
run([build_tools / "zipalign.exe", "-c", "-P", "16", "4", apk])
report = {
    "apk": apk.name,
    "sha256": hashlib.sha256(apk.read_bytes()).hexdigest(),
    "size_bytes": apk.stat().st_size,
    "ocr_commit": lock["commit"],
    "font_files": sorted(fonts),
    "native_alignment": alignment,
    "signature": signature,
    "permissions": permissions,
    "debuggable": False,
}
(root / "dist/verification.json").write_text(json.dumps(report, indent=2), encoding="utf-8")
print("Verified signed release APK, pinned OCR, original reference fonts, restricted permissions and 16 KB native compatibility.")
