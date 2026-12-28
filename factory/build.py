"""Build a local, unsigned F-Cam preview, without ADB or a live camera."""
import argparse
from hashlib import sha256
import os
from pathlib import Path
import subprocess
import sys
from zipfile import ZipFile, ZIP_STORED

ROOT = Path(__file__).resolve().parent
sys.path.insert(0, str(ROOT))
from hooks import patch_tree
from native import package_libraries, OUTPUTS
from manifest import patch_manifest

FACTORY = "5d6f72d1e079451a391fc39ea3b987ab587c6b4ef733ad2c77dd4f8034b390fe"
APKTOOL = "bc2b9a87ac5a86905b6ca343c21a0db3bc37bdd51154bc9cdf65523d95895d34"
EXE = ".exe" if os.name == "nt" else ""

def run(*cmd):
    subprocess.run([str(c) for c in cmd], check=True)

def verify(path, expected):
    if sha256(path.read_bytes()).hexdigest() != expected:
        raise SystemExit(f"Wrong input digest for {path.name}")

def main():
    if not __debug__:
        raise SystemExit("Do not disable build assertions")
    parser = argparse.ArgumentParser(description=__doc__)
    for arg in ("apk", "apktool", "sdk", "jdk", "out"):
        parser.add_argument("--"+arg, type=Path, required=True)
    parser.add_argument("--native",type=Path)
    parser.add_argument("--zig",type=Path)
    parser.add_argument("--runtime-apk",type=Path,help="Copy only the verified ARM64 runtime from a prior custom F-Cam build")
    args = parser.parse_args()
    if not args.runtime_apk and not (args.native and args.zig):
        parser.error("Supply --native and --zig or --runtime-apk")
    verify(args.apk, FACTORY)
    verify(args.apktool, APKTOOL)
    out = args.out.resolve()
    out.mkdir(parents=True, exist_ok=False)
    tools = args.sdk / "build-tools/34.0.0"
    android = args.sdk / "platforms/android-34/android.jar"
    java = args.jdk / "bin" / ("java"+EXE)
    javac = args.jdk / "bin" / ("javac"+EXE)
    tree = out/"tree"
    (out/"classes").mkdir()
    (out/"dex").mkdir()
    run(java, "-jar", args.apktool, "d", "-r", "-p", out/"framework", "-o", tree, args.apk)
    patch_tree(tree)
    run(java, "-jar", args.apktool, "b", "-p", out/"framework", "-o", out/"patched.apk", tree)
    run(javac, "--release", "8", "-encoding", "UTF-8", "-cp", android, "-d", out/"classes",
        *sorted((ROOT/"src").rglob("*.java")))
    run(java, "-cp", tools/"lib/d8.jar", "com.android.tools.r8.D8", "--min-api", "33",
        "--release", "--lib", android, "--output", out/"dex", *sorted((out/"classes").rglob("*.class")))
    unsigned = out/"unsigned.apk"
    with ZipFile(args.apk) as stock, ZipFile(out/"patched.apk") as patched, ZipFile(unsigned,"w") as apk:
        for entry in stock.infolist():
            name = entry.filename
            if name.startswith("META-INF/"):
                continue
            payload = stock.read(name)
            if name == "AndroidManifest.xml":
                payload = patch_manifest(payload)
            if name == "classes.dex":
                payload = patched.read(name)
                assert b"Lpreview/fcam/CameraBase;" in payload
            apk.writestr(entry, payload)
        apk.writestr("classes2.dex", (out/"dex/classes.dex").read_bytes(), compress_type=ZIP_STORED)
        if args.runtime_apk:
            with ZipFile(args.runtime_apk) as previous:
                for name, digest in OUTPUTS.items():
                    entry = "lib/arm64-v8a/"+name
                    data = previous.read(entry)
                    if sha256(data).hexdigest()!=digest:
                        raise ValueError("Unexpected runtime library "+name)
                    apk.writestr(entry,data,compress_type=ZIP_STORED)
        else:
            package_libraries(apk, args.native, args.zig.resolve(), out)
    aligned = out/"fcam-aligned.apk"
    align = tools/("zipalign"+EXE)
    run(align, "-p", "4", unsigned, aligned)
    run(align, "-c", "-p", "4", aligned)
    print(aligned, sha256(aligned.read_bytes()).hexdigest())

if __name__ == "__main__":
    main()
