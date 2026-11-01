#!/usr/bin/env python3
"""Writes the GameTest structure template src/gameTest/resources/data/plantfiber/structure/platform.nbt.

A 9x9x9 volume (Minecraft 1.21.1, DataVersion 3955): a stone floor at y=0 and explicit air everywhere
above it, so every test starts from the same clean space and builds its own scenario. Standard library
only; run from the repository root: python3 tools/gametest_template.py
"""
import gzip
import io
import struct
from pathlib import Path

SIZE = 9
DATA_VERSION = 3955
OUT = Path("src/gameTest/resources/data/plantfiber/structure/platform.nbt")

TAG_END, TAG_INT, TAG_STRING, TAG_LIST, TAG_COMPOUND = 0, 3, 8, 9, 10


def name(out, text):
    raw = text.encode("utf-8")
    out.write(struct.pack(">H", len(raw)))
    out.write(raw)


def payload(out, tag, value):
    if tag == TAG_INT:
        out.write(struct.pack(">i", value))
    elif tag == TAG_STRING:
        name(out, value)
    elif tag == TAG_LIST:
        element_tag, items = value
        out.write(struct.pack(">bi", element_tag if items else TAG_END, len(items)))
        for item in items:
            payload(out, element_tag, item)
    elif tag == TAG_COMPOUND:
        for key, (child_tag, child) in value.items():
            out.write(struct.pack(">b", child_tag))
            name(out, key)
            payload(out, child_tag, child)
        out.write(struct.pack(">b", TAG_END))


def int_list(*values):
    return (TAG_LIST, (TAG_INT, list(values)))


def main():
    palette = [
        {"Name": (TAG_STRING, "minecraft:stone")},
        {"Name": (TAG_STRING, "minecraft:air")},
    ]
    blocks = []
    for y in range(SIZE):
        for z in range(SIZE):
            for x in range(SIZE):
                blocks.append({"pos": int_list(x, y, z), "state": (TAG_INT, 0 if y == 0 else 1)})
    root = {
        "DataVersion": (TAG_INT, DATA_VERSION),
        "size": int_list(SIZE, SIZE, SIZE),
        "palette": (TAG_LIST, (TAG_COMPOUND, palette)),
        "blocks": (TAG_LIST, (TAG_COMPOUND, blocks)),
        "entities": (TAG_LIST, (TAG_COMPOUND, [])),
    }
    buffer = io.BytesIO()
    buffer.write(struct.pack(">b", TAG_COMPOUND))
    name(buffer, "")
    payload(buffer, TAG_COMPOUND, root)
    OUT.parent.mkdir(parents=True, exist_ok=True)
    # mtime=0 keeps the output byte-for-byte reproducible.
    with open(OUT, "wb") as handle, gzip.GzipFile(fileobj=handle, mode="wb", mtime=0) as gz:
        gz.write(buffer.getvalue())
    print(f"wrote {OUT} ({OUT.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
