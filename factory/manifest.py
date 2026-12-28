"""Edit the exact input's UTF-16 binary manifest without relinking the factory resources."""
import struct
from insights_manifest import patch

def pack(fmt, *args):
    return struct.pack("<" + fmt, *args)

def read(blob, fmt, pos):
    return struct.unpack_from("<" + fmt, blob, pos)

def chunk(kind, header, payload):
    return pack("HHI", kind, header, 8 + len(payload)) + payload

def patch_manifest(data):
    assert read(data, "HHI", 0) == (3, 8, len(data))
    kind, hdr, size, count, styles, flags, offset, _ = read(data, "HH6I", 8)
    assert (kind, hdr, styles, flags) == (1, 28, 0, 0)
    names = []
    for pos in read(data, "I" * count, 8 + hdr):
        start = 8 + offset + pos
        length, = read(data, "H", start)
        names.append(data[start+2:start+2+length*2].decode("utf-16le"))
    pos = 8 + size
    kind, hdr, size = read(data, "HHI", pos)
    assert (kind, hdr) == (0x180, 8)
    ids = list(read(data, "I" * ((size-8)//4), pos+8))
    pos += size
    # Keep every original string index. Unmapped strings have resource ID zero.
    names[names.index("1.0")] = "1.1-preview8"
    extra = [("configChanges", 0x0101001f, 0x11, 0xd80),
             ("resizeableActivity", 0x010104f6, 0x12, 0xffffffff),
             ("supportsPictureInPicture", 0x010104f7, 0x12, 0xffffffff)]
    ids.extend([0] * (count-len(ids)))
    for name, attr, _, _ in extra:
        assert name not in names
        names.append(name)
        ids.append(attr)
    internet = len(names)
    names.append("android.permission.INTERNET")
    pool, offsets = bytearray(), []
    for name in names:
        offsets.append(len(pool))
        raw = name.encode("utf-16le")
        pool += pack("H", len(raw)//2) + raw + b"\0\0"
    pool += bytes(-len(pool) % 4)
    strings = pack("5I", len(names), 0, 0, 28 + 4*len(names), 0)
    result = chunk(1, 28, strings + pack("I"*len(names), *offsets) + pool)
    result += chunk(0x180, 8, pack("I"*len(ids), *ids))
    updated = []
    added_internet = False
    while pos < len(data):
        kind, hdr, size = read(data, "HHI", pos)
        block = bytearray(data[pos:pos+size])
        pos += size
        # Copy the unqualified GET_TASKS declaration and its matching end tag.
        # Only the raw and typed strings of android:name change in the copy.
        if kind == 0x102 and names[read(block, "I", 20)[0]] == "uses-permission":
            if read(block, "I", 44)[0] == names.index("android.permission.GET_TASKS"):
                assert size == 56 and read(block, "I", 52)[0] == read(block, "I", 44)[0]
                assert read(data, "HHI", pos) == (0x103, 16, 24)
                permission = bytearray(block)
                struct.pack_into("<I", permission, 44, internet)
                struct.pack_into("<I", permission, 52, internet)
                result += permission + data[pos:pos+24]
                added_internet = True
        if kind == 0x102 and names[read(block, "I", 20)[0]] in ("manifest", "activity"):
            element = names[read(block, "I", 20)[0]]
            updated.append(element)
            start, width, n, idx, cls, style = read(block, "6H", 24)
            assert (start, width, idx, cls, style) == (20, 20, 0, 0, 0)
            attrs = [read(block, "IIIHBBI", 36+i*20) for i in range(n)]
            if element == "manifest":
                attrs = [(*a[:-1], 8) if names[a[1]] == "versionCode" else a for a in attrs]
            else:
                ns = names.index("http://schemas.android.com/apk/res/android")
                attrs = [a for a in attrs if names[a[1]] != "excludeFromRecents"]
                attrs += [(ns, names.index(k), 0xffffffff, 8, 0, typ, val)
                          for k, _, typ, val in extra]
                attrs.sort(key=lambda a: ids[a[1]])
            block = block[:36] + b"".join(pack("IIIHBBI", *a) for a in attrs)
            struct.pack_into("<I", block, 4, len(block))
            struct.pack_into("<H", block, 28, len(attrs))
        result += block
    assert added_internet and updated == ["manifest", "activity"]
    return patch(chunk(3, 8, result), "com.microntek.frontview", "1.1.2", 12)
