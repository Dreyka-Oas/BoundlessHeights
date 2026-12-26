"""A simulated player: a real connection that speaks the protocol of Minecraft 1.21.1, without a game."""
import asyncio
import io
import math
import struct
import uuid
import zlib

from players.protocol import number, read_number, read_signed, text

CELL, PROTOCOL, PORT = "fabric-1.21.1", 767, 26180
CHANNELS = ("hello", "home", "column", "cube", "light", "forget")
# How far from a player a cube may be sent, in cubes: view distance of 4, the border chunks and the step it walks.
REACH = 8


class Player:
    def __init__(self, name, modded, port=PORT):
        self.modded, self.distance, self.port = modded, 4, port
        self.name, self.state, self.compressed = name, "login", False
        self.place, self.heading, self.angle = None, (0, 0, 0), 0.0
        self.packets = self.bytes = self.deaths = 0
        self.chunks, self.cubes, self.changes, self.strays, self.lost = set(), set(), set(), [], None
        self.homes = []
        self.inside = asyncio.Event()

    def send(self, packet, body=b""):
        data = number(packet) + body
        if self.compressed:
            data = number(0) + data
        self.writer.write(number(len(data)) + data)

    async def read_size(self):
        value = shift = 0
        while True:
            byte = (await self.reader.readexactly(1))[0]
            value |= (byte & 127) << shift
            shift += 7
            if byte < 128:
                return value

    async def play(self):
        self.state, self.compressed, self.lost = "login", False, None
        self.inside.clear()
        self.chunks.clear()
        self.reader, self.writer = await asyncio.open_connection("127.0.0.1", self.port)
        self.send(0, number(PROTOCOL) + text("127.0.0.1") + struct.pack(">H", self.port) + number(2))
        self.send(0, text(self.name) + uuid.uuid3(uuid.NAMESPACE_DNS, self.name).bytes)
        walk = asyncio.create_task(self.walk())
        try:
            while True:
                size = await self.read_size()
                data = await self.reader.readexactly(size)
                self.packets += 1
                self.bytes += size
                self.take(data)
        except (asyncio.IncompleteReadError, ConnectionError) as error:
            self.lost = self.lost or repr(error)
        finally:
            walk.cancel()
            self.inside.clear()
            self.writer.close()

    def take(self, data):
        stream = io.BytesIO(data)
        if self.compressed and read_number(stream):
            # Only the beginning of the large ones is of use: their kind, and where a cube is.
            start = zlib.decompressobj().decompress(data[stream.tell():], 4096)
            stream = io.BytesIO(start)
        packet = read_number(stream)
        getattr(self, "in_" + self.state)(packet, stream)

    def in_login(self, packet, body):
        if packet == 3:
            self.compressed = read_number(body) >= 0
        elif packet == 4:
            self.send(2, number(read_number(body)) + b"\0")
        elif packet == 2:
            self.send(3)
            self.state = "configuration"
            self.send(2, text("minecraft:register") + b"\0".join(f"boundlesscosmos:{name}".encode() for name in CHANNELS))
            self.send(0, text("fr_fr") + bytes([self.distance]) + number(0) + b"\1\x7f" + number(1) + b"\0\1")
        elif packet == 0:
            self.lost = body.read().decode(errors="replace")

    def in_configuration(self, packet, body):
        if packet == 14:
            self.send(7, body.read())
        elif packet in (4, 5):
            self.send(packet, body.read())
        elif packet == 3:
            self.send(3)
            self.state = "play"
        elif packet == 2:
            self.lost = body.read().decode(errors="replace")

    def in_play(self, packet, body):
        if packet == 38:
            self.send(24, body.read(8))
        elif packet == 53:
            self.send(39, body.read(4))
        elif packet == 12:
            self.send(8, struct.pack(">f", 20))
        elif packet == 39:
            self.chunks.add(struct.unpack(">ii", body.read(8)))
        elif packet == 33:
            # One packed number: z in the high half, x in the low one.
            z, x = struct.unpack(">ii", body.read(8))
            self.chunks.discard((x, z))
        elif packet == 71:
            self.chunks.clear()
        elif packet == 9 and self.modded:
            self.changes.add(tuple(read_signed(body) for _ in range(3)))
        elif packet == 64:
            x, y, z, _, _, relative = struct.unpack(">dddffb", body.read(33))
            old = self.place or (0, 0, 0)
            self.place = [value + (before if relative >> axis & 1 else 0) for axis, (value, before) in enumerate(zip((x, y, z), old))]
            self.homes.append(tuple(self.place))
            self.send(0, number(read_number(body)))
            self.inside.set()
        elif packet == 60:
            self.deaths += 1
            self.send(9, number(0))
        elif packet == 25:
            self.message(body)
        elif packet == 29:
            self.lost = body.read().decode(errors="replace")

    def message(self, body):
        if body.read(read_number(body)) != b"boundlesscosmos:cube":
            return
        cube = tuple(read_number(body) for _ in range(3))
        self.cubes.add(cube)
        if not any(abs(cube[0] - home[0] / 16) <= REACH and abs(cube[2] - home[2] / 16) <= REACH for home in self.homes):
            self.strays.append(cube)

    def has_land(self):
        x, z = int(self.place[0] // 16), int(self.place[2] // 16)
        return all((x + i, z + j) in self.chunks for i in range(-3, 4) for j in range(-3, 4))

    async def walk(self):
        """Walks in a circle of a few blocks, one step per tick, as a moving game does."""
        while True:
            await asyncio.sleep(0.05)
            if self.inside.is_set():
                self.angle += 0.1
                self.place[0] += 0.2 * math.cos(self.angle)
                self.place[2] += 0.2 * math.sin(self.angle)
                self.send(26, struct.pack(">dddb", *self.place, 0))
