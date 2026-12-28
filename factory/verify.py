"""Offline structural checks on a signed test update. Never accesses a device."""
import argparse
from hashlib import sha256
from pathlib import Path
import os, re, subprocess, sys, tempfile
from zipfile import ZipFile

sys.path.insert(0, str(Path(__file__).resolve().parent))
from build import APKTOOL, FACTORY, EXE, verify
from manifest import patch_manifest
from native import OUTPUTS

CERT = "a40da80a59d170caa950cf15c18c454d47a39b26989d8b640ecd745ba71bf5dc"

def run(*args):
    return subprocess.check_output([str(s) for s in args], encoding="utf-8", errors="replace")

def main():
    if not __debug__:
        raise SystemExit("Checks require assertions")
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("apk","preview","apktool","sdk","jdk"):
        parser.add_argument("--"+name, required=True, type=Path)
    args = parser.parse_args()
    verify(args.apk, FACTORY)
    verify(args.apktool, APKTOOL)
    tools = args.sdk/"build-tools/34.0.0"
    java = args.jdk/"bin"/("java"+EXE)
    aapt = tools/("aapt"+EXE)
    for apk in args.apk, args.preview:
        info = run(java,"-jar",tools/"lib/apksigner.jar","verify","--print-certs",apk)
        assert info.count("certificate SHA-256 digest:") == 1
        assert "certificate SHA-256 digest: "+CERT in info
    run(tools/("zipalign"+EXE), "-c", "-p", "4", args.preview)
    with ZipFile(args.apk) as old, ZipFile(args.preview) as new:
        assert new.testzip() is None
        def content(z):
            return {n for n in z.namelist() if not n.startswith("META-INF/")}
        native = {"lib/arm64-v8a/"+name: digest for name, digest in OUTPUTS.items()}
        extras = content(new) - (content(old) | {"classes2.dex"} | set(native))
        assert extras in (set(), {"assets/insights-camera.key"})
        assert b"InsightsHost" in new.read("classes2.dex")
        for name, digest in native.items():
            assert sha256(new.read(name)).hexdigest() == digest, name
        assert len(new.namelist()) == len(set(new.namelist()))
        for file in content(old) - {"classes.dex", "AndroidManifest.xml"}:
            assert old.read(file) == new.read(file), file
        assert new.read("AndroidManifest.xml") == patch_manifest(old.read("AndroidManifest.xml"))
        assert b"com.waze" not in new.read("classes2.dex")
    def manifest(apk):
        return run(aapt, "dump", "xmltree", apk, "AndroidManifest.xml").splitlines()
    orig, updated = manifest(args.apk), manifest(args.preview)
    internet, = [i for i,s in enumerate(updated) if '"android.permission.INTERNET"' in s]
    assert updated[internet - 1].strip().startswith("E: uses-permission ")
    assert 'A: android:name(' in updated[internet]
    def permissions(lines):
        return {b.strip() for a,b in zip(lines,lines[1:]) if a.strip().startswith("E: uses-permission ")}
    added=permissions(updated)-permissions(orig)
    assert permissions(orig)<=permissions(updated)
    assert len(added)==3 and all(any('"android.permission.'+p+'"' in line for line in added)
                                for p in ("INTERNET","ACCESS_FINE_LOCATION","ACCESS_COARSE_LOCATION"))
    assert all(any("io.github.hamzaetth.insights."+n+'"' in line for line in updated) for n in ("Init","InsightsActivity"))
    for name,value in [("resizeableActivity", "0xffffffff"), ("supportsPictureInPicture","0xffffffff"),
                       ("configChanges","0xd80"), ("versionCode","0xc")]:
        line, = [s for s in updated if "android:"+name+"(" in s]
        assert line.endswith(value), line
    assert not any("excludeFromRecents" in s for s in updated)
    assert "versionName='1.1.2'" in run(aapt, "dump", "badging", args.preview)
    with tempfile.TemporaryDirectory() as temp:
        t = Path(temp)/"preview"
        run(java,"-jar",args.apktool,"d","-r","-p",Path(temp)/"framework","-o",t,args.preview)
        java_base = (t/"smali_classes2/preview/fcam/CameraBase.smali").read_text("utf-8")
        stock = (t/"smali/com/microntek/frontview/MainActivity.smali").read_text("utf-8")
        assert ".super Lpreview/fcam/CameraBase;" in stock
        abstract = re.findall(r"\.method protected abstract (enhanced\S+)", java_base)
        assert len(abstract) == 5
        for signature in abstract:
            assert ".method protected "+signature+"\n" in stock
        hooks = "\n".join(f.read_text("utf-8") for f in (t/"smali").rglob("*.smali"))
        for call, count in [("frame",2), ("startViewer",1), ("stopViewer",2),
                            ("allowCommand",1), ("permitTap",2), ("rearSignal",1)]:
            signatures = re.findall(r"Lpreview/fcam/CameraBase;->("+call+r"\(\S+)", hooks)
            assert len(signatures) == count, signatures
            assert all(any(line.startswith(".method public") and line.endswith(" "+s)
                           for line in java_base.splitlines()) for s in signatures)
        assert "Landroid/microntek/CarManager;->getBooleanState(Ljava/lang/String;)Z" in stock
        assert "->enterPictureInPictureMode(" in java_base
        # The original camera code must still own both preview paths and the release.
        assert all(s in stock for s in ['"view_front"', '"view_back"', '->stopPreview()V'])
    print("Verified original signer, package, resources, diagnostics permissions, PiP, version and DEX hooks.")
    print("SHA256",sha256(args.preview.read_bytes()).hexdigest())

if __name__ == "__main__":
    main()
