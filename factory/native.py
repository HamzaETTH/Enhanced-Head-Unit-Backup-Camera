"""App-local ARM64 runtime for the verified QCM6125 build only. Never edit system files."""
from hashlib import sha256
from pathlib import Path
import struct
import subprocess
from zipfile import ZIP_STORED

INPUTS = {
    "libbase.so": "8802a79d9d4ea05326e3d766a984b8f4c146ba0005ab2e0b03de99fe176584a7",
    "libc++.so": "1f5be66cc40e90278421d34be611d97734bf7708fab23dbeb4fdf1c27663ca7b",
    "libcutils.so": "62d4a7e8120c35b924ca8da2837bd51fc99c05563ffcfdb594c3f1f8fd9ae4a2",
    "libcvbs_jni.so": "50800f7d9ad06f6c0d74aac060438a361e00acb294d9a5a58dddfd4e7d7cfa12",
    "libutils.so": "8670a92baa74db82565edfa89f3f6c975c72747422465089288d32cadbc16862",
}
OUTPUTS = {
    "libbase.so": "8802a79d9d4ea05326e3d766a984b8f4c146ba0005ab2e0b03de99fe176584a7",
    "libc++.so": "1f5be66cc40e90278421d34be611d97734bf7708fab23dbeb4fdf1c27663ca7b",
    "libcutils.so": "62d4a7e8120c35b924ca8da2837bd51fc99c05563ffcfdb594c3f1f8fd9ae4a2",
    "libcvbs_jni.so": "d290b4a01bb5fafa0ba250927b2da6b65690c74f46b19ccd2e5b8c0cfc45200f",
    "libutils.so": "8670a92baa74db82565edfa89f3f6c975c72747422465089288d32cadbc16862",
    "libvndksupport.so": "8c614569b76409dbeb5ea310aa5a36eeaba78581095948ef229eb50ccd013d1e",
}


def camera_library(blob):
    # Use only the libraries required by the imported symbols in this exact build.
    # Keep the original code, offsets, relocations and string table intact.
    assert sha256(blob).hexdigest() == INPUTS["libcvbs_jni.so"]
    assert blob[:6] == bytes.fromhex("7f454c460201")
    offset, = struct.unpack_from("<Q", blob, 32)
    width, count = struct.unpack_from("<HH", blob, 54)
    headers = [struct.unpack_from("<IIQQQQQQ", blob, offset+i*width) for i in range(count)]
    dynamic, = [p for p in headers if p[0] == 2]
    begin, size = dynamic[2], dynamic[5]
    entries = list(struct.iter_unpack("<QQ", blob[begin:begin+size]))
    strings, = [v for k, v in entries if k == 5]

    def library(v):
        return blob[strings+v:].split(b"\0")[0].decode()

    needed = {"libc.so", "libm.so", "libdl.so", "libGLESv2.so", "liblog.so", "libutils.so", "libc++.so"}
    trimmed = [(k,v) for k,v in entries if k != 1 or library(v) in needed]
    assert {library(v) for k,v in trimmed if k == 1} == needed
    data = b"".join(struct.pack("<QQ", k, v) for k,v in trimmed)
    return blob[:begin] + data.ljust(size, b"\0") + blob[begin+size:]


def package_libraries(apk, directory, zig, out):
    modules = {}
    for name, digest in INPUTS.items():
        data = (directory/name).read_bytes()
        if sha256(data).hexdigest() != digest:
            raise ValueError("Unexpected firmware library " + name)
        modules[name] = data
    modules["libcvbs_jni.so"] = camera_library(modules["libcvbs_jni.so"])
    # No driver loading in the app. Only the RefBase part of libutils is needed.
    subprocess.run([str(zig), "cc", "-target", "aarch64-linux-android", "-Oz", "-shared",
                    "-nostdlib", "-fPIC", "-fno-stack-protector", "-Wl,-soname,libvndksupport.so",
                    "-o", str(out/"local-libvndksupport.so"), "no_hal.c"],
                   cwd=Path(__file__).resolve().parent, check=True)
    modules["libvndksupport.so"] = (out/"local-libvndksupport.so").read_bytes()
    for name, digest in OUTPUTS.items():
        if sha256(modules[name]).hexdigest() != digest:
            raise ValueError("Unexpected output " + name)
        apk.writestr("lib/arm64-v8a/"+name, modules[name], compress_type=ZIP_STORED)
