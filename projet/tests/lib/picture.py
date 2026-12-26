"""Mean brightness, 0 to 255, of the upper part of a screenshot, where the sky is. Standard library only."""
import struct
import zlib


def brightness(path, rows=200):
    data = path.read_bytes()
    width, _, depth, colour = struct.unpack(">IIBB", data[16:26])
    assert depth == 8 and colour in (2, 6), f"{path}: not an RGB or RGBA picture"
    size = 3 if colour == 2 else 4
    packed, at = b"", 8
    while at < len(data):
        length, kind = struct.unpack(">I4s", data[at:at + 8])
        if kind == b"IDAT":
            packed += data[at + 8:at + 8 + length]
        at += length + 12
    raw, line = zlib.decompress(packed), width * size
    above, total = bytearray(line), 0
    for row in range(rows):
        start = row * (line + 1)
        kind, now = raw[start], bytearray(raw[start + 1:start + 1 + line])
        for i in range(line):
            left, up = now[i - size] if i >= size else 0, above[i]
            corner = above[i - size] if i >= size else 0
            if kind == 4:
                guess = left + up - corner
                add = min((left, up, corner), key=lambda value: abs(guess - value))
            else:
                add = (0, left, up, (left + up) // 2)[kind]
            now[i] = (now[i] + add) & 255
        above = now
        total += sum(sum(now[c::size]) for c in range(3))
    return total / (width * rows * 3)
