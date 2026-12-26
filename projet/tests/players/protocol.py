"""The numbers and texts of the protocol of Minecraft."""



def number(value):
    out = bytearray()
    value &= 0xFFFFFFFF
    while value > 127:
        out.append(value & 127 | 128)
        value >>= 7
    return bytes([*out, value])


def text(value):
    return number(len(value.encode())) + value.encode()


def read_signed(stream):
    value = read_number(stream) & 0xFFFFFFFF
    return value >> 1 ^ -(value & 1)


def read_number(stream):
    value = shift = 0
    while True:
        byte = stream.read(1)[0]
        value |= (byte & 127) << shift
        shift += 7
        if byte < 128:
            return value - (1 << 32) if value >> 31 else value
