"""Verify the native entry in the signed APK, not just the build directory."""
from pathlib import Path
import re
import struct
import sys
import zipfile

apk = Path(sys.argv[1])
with zipfile.ZipFile(apk) as z:
    name = z.read("META-INF/xposed/native_init.list").decode().strip()
    assert name == "libhyperveil.so"
    assert z.read("META-INF/xposed/scope.list").splitlines() == [b"com.miui.home"]
    entry = z.getinfo("lib/arm64-v8a/" + name)
    assert entry.compress_type == zipfile.ZIP_STORED
    elf = z.read(entry)
    assert elf[:6] == b"\x7fELF\x02\x01"
    assert struct.unpack_from("<HH", elf, 16) == (3, 183)  # ET_DYN, AArch64
    dex = z.read("classes.dex")
    for token in [b"io.github.zhejianglin.hyperveil.status.1", b"HyperVeil/0.1.3"]:
        assert token in dex and token in elf, token
    assert re.search(rb'\x00native_init\x00', elf)
print("Native APK contract passed")
