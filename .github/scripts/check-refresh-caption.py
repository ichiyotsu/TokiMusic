"""Extract the actual visible refresh caption from the fixture screenshot.

Coordinates derive from the real idle list row height and the fixture's 186dp
body inset + upstream 20dp ring / 6dp text gap. No accessibility status text
or bounds is used to choose the OCR region.
"""
from pathlib import Path
import re
import struct
import sys
import xml.etree.ElementTree as ET
import zlib

idle, image, output = map(Path, sys.argv[1:])

def row_top(label):
    node = next(n for n in ET.parse(idle).iter("node") if n.get("text") == label)
    return int(re.findall(r"\d+", node.get("bounds"))[1])

density = (row_top("Fixture row 2") - row_top("Fixture row 1")) / 60.0
assert 1 <= density <= 5
# Crop the 14sp caption and a small margin; ring is in the preceding band.
y0 = round((186 + 26 - 2) * density)
y1 = round((186 + 26 + 24 + 2) * density)
png = image.read_bytes()
assert png[:8] == b"\x89PNG\r\n\x1a\n"
i, chunks = 8, []
while i + 12 <= len(png):
    n, kind = struct.unpack(">I4s", png[i:i+8])
    data = png[i+8:i+8+n]
    i += n + 12
    if kind == b"IHDR":
        w, h, bits, color, compression, filtering, interlace = struct.unpack(">IIBBBBB", data)
        assert bits == 8 and color in (2, 6) and interlace == compression == filtering == 0
    elif kind == b"IDAT":
        chunks.append(data)
    elif kind == b"IEND":
        break
assert 0 <= y0 < y1 < h
channels = 3 if color == 2 else 4
stride = w * channels
raw = zlib.decompress(b"".join(chunks))
assert len(raw) == h * (stride + 1)
prev = bytearray(stride)
cropped = []

def paeth(a, b, c):
    p = a+b-c
    pa, pb, pc = abs(p-a), abs(p-b), abs(p-c)
    return a if pa <= pb and pa <= pc else b if pb <= pc else c

for y in range(y1):
    start = y * (stride + 1)
    f = raw[start]
    row = bytearray(raw[start+1:start+1+stride])
    assert f in (0, 1, 2, 3, 4)
    if f:
        for x in range(stride):
            a = row[x-channels] if x >= channels else 0
            b = prev[x]
            c = prev[x-channels] if x >= channels else 0
            v = a if f == 1 else b if f == 2 else (a+b)//2 if f == 3 else paeth(a, b, c)
            row[x] = (row[x] + v) & 255
    if y >= y0:
        # Upscale 2x nearest-neighbor to aid OCR, preserve actual grayscale pixels.
        gray = bytes((row[x] + row[x+1] + row[x+2])//3 for x in range(0, stride, channels))
        expanded = b"".join(bytes([g, g]) for g in gray)
        cropped.extend((expanded, expanded))
    prev = row
ink = sum(g < 180 for row in cropped for g in row)
assert ink > 200, "No visible caption-sized foreground ink in screenshot"
output.write_bytes(f"P5\n{2*w} {2*(y1-y0)}\n255\n".encode() + b"".join(cropped))
print(f"Extracted real screenshot caption, y={y0}:{y1}, ink={ink}.")
