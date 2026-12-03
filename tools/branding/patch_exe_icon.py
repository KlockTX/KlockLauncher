#!/usr/bin/env python3
"""Replace the icon group of a Windows PE executable with a KlockLauncher .ico."""
from __future__ import annotations

import ctypes
import struct
import sys
from ctypes import wintypes
from pathlib import Path

RT_ICON = 3
RT_GROUP_ICON = 14
LOAD_LIBRARY_AS_DATAFILE = 0x00000002

kernel32 = ctypes.WinDLL("kernel32", use_last_error=True)
BeginUpdateResourceW = kernel32.BeginUpdateResourceW
BeginUpdateResourceW.argtypes = [wintypes.LPCWSTR, wintypes.BOOL]
BeginUpdateResourceW.restype = wintypes.HANDLE
UpdateResourceW = kernel32.UpdateResourceW
UpdateResourceW.argtypes = [wintypes.HANDLE, wintypes.LPVOID, wintypes.LPVOID, wintypes.WORD, wintypes.LPVOID, wintypes.DWORD]
UpdateResourceW.restype = wintypes.BOOL
EndUpdateResourceW = kernel32.EndUpdateResourceW
EndUpdateResourceW.argtypes = [wintypes.HANDLE, wintypes.BOOL]
EndUpdateResourceW.restype = wintypes.BOOL
LoadLibraryExW = kernel32.LoadLibraryExW
LoadLibraryExW.argtypes = [wintypes.LPCWSTR, wintypes.HANDLE, wintypes.DWORD]
LoadLibraryExW.restype = wintypes.HMODULE
FreeLibrary = kernel32.FreeLibrary
FreeLibrary.argtypes = [wintypes.HMODULE]
FreeLibrary.restype = wintypes.BOOL
EnumResourceNamesW = kernel32.EnumResourceNamesW
ENUMRESNAMEPROCW = ctypes.WINFUNCTYPE(wintypes.BOOL, wintypes.HMODULE, wintypes.LPVOID, ctypes.c_void_p, ctypes.c_void_p)
EnumResourceNamesW.argtypes = [wintypes.HMODULE, wintypes.LPVOID, ENUMRESNAMEPROCW, ctypes.c_void_p]
EnumResourceNamesW.restype = wintypes.BOOL


def read_ico(path: Path):
    data = path.read_bytes()
    if len(data) < 6:
        raise ValueError("not an ICO file")
    reserved, icon_type, count = struct.unpack_from("<HHH", data, 0)
    if reserved != 0 or icon_type != 1:
        raise ValueError("not a valid ICO file")
    entries = []
    offset = 6
    for _ in range(count):
        width, height, colors, reserved_byte, planes, bit_count, size, image_offset = struct.unpack_from("<BBBBHHII", data, offset)
        entries.append({
            "width": width, "height": height, "colors": colors, "reserved": reserved_byte,
            "planes": planes, "bit_count": bit_count, "size": size, "offset": image_offset,
        })
        offset += 16
    return entries, data


def group_icon_name(path: Path):
    module = LoadLibraryExW(str(path), None, LOAD_LIBRARY_AS_DATAFILE)
    if not module:
        return [1]
    names = []

    @ENUMRESNAMEPROCW
    def callback(_module, _type, name, _param):
        if name:
            names.append(int(ctypes.cast(name, ctypes.c_void_p).value or 1))
        return True

    EnumResourceNamesW(module, ctypes.c_void_p(RT_GROUP_ICON), callback, None)
    FreeLibrary(module)
    return names or [1]


def patch(exe: Path, ico: Path) -> None:
    entries, data = read_ico(ico)
    names = group_icon_name(exe)
    handle = BeginUpdateResourceW(str(exe), False)
    if not handle:
        raise OSError(ctypes.get_last_error(), "BeginUpdateResourceW failed")
    try:
        icon_ids = []
        for index, entry in enumerate(entries):
            resource_id = 1000 + index
            blob = data[entry["offset"]:entry["offset"] + entry["size"]]
            buffer = ctypes.create_string_buffer(blob)
            if not UpdateResourceW(handle, ctypes.c_void_p(RT_ICON), ctypes.c_void_p(resource_id), 0, ctypes.cast(buffer, wintypes.LPVOID), len(blob)):
                raise OSError(ctypes.get_last_error(), "UpdateResourceW(RT_ICON) failed")
            icon_ids.append(resource_id)

        group = struct.pack("<HHH", 0, 1, len(entries))
        for entry, resource_id in zip(entries, icon_ids):
            group += struct.pack(
                "<BBBBHHIH",
                entry["width"], entry["height"], entry["colors"], entry["reserved"],
                entry["planes"], entry["bit_count"], entry["size"], resource_id,
            )
        group_buffer = ctypes.create_string_buffer(group)
        for name in names:
            if not UpdateResourceW(handle, ctypes.c_void_p(RT_GROUP_ICON), ctypes.c_void_p(name), 0, ctypes.cast(group_buffer, wintypes.LPVOID), len(group)):
                raise OSError(ctypes.get_last_error(), "UpdateResourceW(RT_GROUP_ICON) failed")
    except Exception:
        EndUpdateResourceW(handle, True)
        raise
    if not EndUpdateResourceW(handle, False):
        raise OSError(ctypes.get_last_error(), "EndUpdateResourceW failed")


def main() -> None:
    if len(sys.argv) not in (3, 4):
        raise SystemExit("usage: patch_exe_icon.py <exe> <ico> [payload-jar]")
    exe = Path(sys.argv[1])
    patch(exe, Path(sys.argv[2]))
    if len(sys.argv) == 4:
        payload = Path(sys.argv[3]).read_bytes()
        with exe.open("ab") as output:
            output.write(payload)
    print(f"patched {exe}")


if __name__ == "__main__":
    main()
