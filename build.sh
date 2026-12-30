#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
SDK_DIR="/opt/android-sdk"
BUILD_TOOLS="${SDK_DIR}/build-tools/35.0.0"
PLATFORM_JAR="${SDK_DIR}/platforms/android-36/android.jar"
BUILD_DIR="${PROJECT_DIR}/build"
KEYSTORE="${PROJECT_DIR}/stride-release.keystore"
OUT_APK="${PROJECT_DIR}/Strivo.apk"

rm -rf "${BUILD_DIR}"
mkdir -p "${BUILD_DIR}/gen" "${BUILD_DIR}/classes" "${BUILD_DIR}/dex"

echo "1/5 Compiling Android resources..."
"${BUILD_TOOLS}/aapt2" compile --dir "${PROJECT_DIR}/res" -o "${BUILD_DIR}/compiled_res.zip"

echo "2/5 Linking APK resources and assets..."
"${BUILD_TOOLS}/aapt2" link \
  -I "${PLATFORM_JAR}" \
  --manifest "${PROJECT_DIR}/AndroidManifest.xml" \
  -A "${PROJECT_DIR}/assets" \
  --java "${BUILD_DIR}/gen" \
  --auto-add-overlay \
  -o "${BUILD_DIR}/base.apk" \
  "${BUILD_DIR}/compiled_res.zip"

echo "3/5 Compiling Java sources..."
javac --release 11 \
  -cp "${PLATFORM_JAR}" \
  -d "${BUILD_DIR}/classes" \
  $(find "${PROJECT_DIR}/src" "${BUILD_DIR}/gen" -name "*.java")

echo "4/5 Running d8 dexer..."
"${BUILD_TOOLS}/d8" \
  --release \
  --min-api 24 \
  --lib "${PLATFORM_JAR}" \
  --output "${BUILD_DIR}/dex" \
  $(find "${BUILD_DIR}/classes" -name "*.class")

cp "${BUILD_DIR}/base.apk" "${BUILD_DIR}/unaligned.apk"
(cd "${BUILD_DIR}/dex" && zip -9 -q -u "${BUILD_DIR}/unaligned.apk" classes.dex)

# Losslessly re-compress deflated entries (level 9; uses zopfli on large GoogleSans TTFs if installed) while preserving STORED entries (resources.arsc)
python3 - <<PY
import zipfile, os, shutil, struct, subprocess, zlib

src = "${BUILD_DIR}/unaligned.apk"
tmp = "${BUILD_DIR}/unaligned_opt.apk"
has_zopfli = shutil.which("zopfli") is not None
ZOPFLI_TARGETS = {
    "assets/fonts/GoogleSans-Regular.ttf",
    "assets/fonts/GoogleSans-Medium.ttf",
    "assets/fonts/GoogleSans-Bold.ttf",
}

def write_raw_zip(entries, out_path):
    # entries: list of (info, comp_bytes, comp_method)
    central = []
    with open(out_path, "wb") as f:
        for info, comp, method in entries:
            fname = info.filename.encode("utf-8")
            extra = info.extra or b""
            offset = f.tell()
            dos_time = ((info.date_time[3] << 11) | (info.date_time[4] << 5) | (info.date_time[5] // 2))
            dos_date = (((info.date_time[0] - 1980) << 9) | (info.date_time[1] << 5) | info.date_time[2])
            flags = 0x800 if any(ord(ch) > 127 for ch in info.filename) else 0
            local_hdr = struct.pack(
                "<IHHHHHIIIHH",
                0x04034B50, 20, flags, method, dos_time, dos_date,
                info.CRC, len(comp), info.file_size, len(fname), len(extra)
            )
            f.write(local_hdr + fname + extra + comp)
            central.append((info, fname, extra, method, flags, dos_time, dos_date, len(comp), offset))
        cd_start = f.tell()
        for info, fname, extra, method, flags, dos_time, dos_date, csz, offset in central:
            cd_hdr = struct.pack(
                "<IHHHHHHIIIHHHHHII",
                0x02014B50, 20, 20, flags, method, dos_time, dos_date,
                info.CRC, csz, info.file_size, len(fname), len(extra), 0, 0, 0,
                info.external_attr, offset
            )
            f.write(cd_hdr + fname + extra)
        cd_size = f.tell() - cd_start
        eocd = struct.pack("<IHHHHIIH", 0x06054B50, 0, 0, len(central), len(central), cd_size, cd_start, 0)
        f.write(eocd)

with zipfile.ZipFile(src, "r") as zin:
    entries = []
    for info in zin.infolist():
        raw = zin.read(info.filename)
        info.CRC = zlib.crc32(raw) & 0xFFFFFFFF
        info.file_size = len(raw)
        if info.compress_type == zipfile.ZIP_STORED:
            entries.append((info, raw, zipfile.ZIP_STORED))
        else:
            co = zlib.compressobj(9, zlib.DEFLATED, -15, 9, zlib.Z_DEFAULT_STRATEGY)
            comp = co.compress(raw) + co.flush()
            if has_zopfli and info.filename in ZOPFLI_TARGETS:
                disk_path = os.path.join("${PROJECT_DIR}", info.filename)
                if os.path.isfile(disk_path):
                    zres = subprocess.run(["zopfli", "--deflate", "-c", disk_path], capture_output=True)
                    if zres.returncode == 0 and len(zres.stdout) < len(comp):
                        # Sanity-verify bit-for-bit lossless decompression before using
                        if zlib.decompress(zres.stdout, -15) == raw:
                            comp = zres.stdout
            entries.append((info, comp, zipfile.ZIP_DEFLATED))

write_raw_zip(entries, tmp)
with zipfile.ZipFile(tmp, "r") as zchk:
    bad = zchk.testzip()
    if bad is not None:
        raise RuntimeError(f"ZIP integrity failed on {bad}")
os.replace(tmp, src)
PY

echo "5/5 Aligning and signing APK..."
"${BUILD_TOOLS}/zipalign" -f -p 4 "${BUILD_DIR}/unaligned.apk" "${BUILD_DIR}/aligned.apk"

if [ ! -f "${KEYSTORE}" ]; then
  keytool -genkeypair \
    -v \
    -keystore "${KEYSTORE}" \
    -alias stride \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -storepass stride1234 \
    -keypass stride1234 \
    -dname "CN=Strivo, OU=App, O=Strivo, L=City, S=State, C=US" \
    >/dev/null 2>&1
fi

"${BUILD_TOOLS}/apksigner" sign \
  --ks "${KEYSTORE}" \
  --ks-key-alias stride \
  --ks-pass pass:stride1234 \
  --key-pass pass:stride1234 \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --out "${OUT_APK}" \
  "${BUILD_DIR}/aligned.apk"

echo "Built: ${OUT_APK}"
ls -lh "${OUT_APK}"
