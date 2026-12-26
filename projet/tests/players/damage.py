"""Damages the files of a world on purpose."""
import zlib


def damage(file):
    """Cuts in half what is saved at each place of a region file, in a form that still unpacks."""
    data, count = bytearray(file.read_bytes()), 0
    for place in range(0, 4096, 4):
        start = int.from_bytes(data[place:place + 3], "big") * 4096
        if start:
            size = int.from_bytes(data[start:start + 4], "big")
            assert data[start + 4] == 2, "not zlib"
            plain = zlib.decompress(data[start + 5:start + 4 + size])
            half = zlib.compress(plain[:len(plain) // 2])
            data[start:start + 5 + len(half)] = (len(half) + 1).to_bytes(4, "big") + b"\2" + half
            count += 1
    file.write_bytes(data)
    return count


def copies(file):
    return [copy.read_bytes() for copy in file.parent.glob(file.name + ".damaged-*")]
