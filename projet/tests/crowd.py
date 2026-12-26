"""Fills a dedicated server with simulated players and measures what each one costs.

usage: crowd.py [--without] [players...]      default: 1 10 50 100; --without plays the same server without the mod
The players are real connections that speak the protocol of Minecraft 1.21.1 (offline, this machine only). They walk all
the time, build, die, change dimension, leave and come back. Each step prints the time per tick, the memory of the
server and what one player receives, then checks that each player got its own cubes and nobody else's.
"""
import io
import re
import sys
import math
import time
import uuid
import zlib
import struct
import asyncio
import pathlib
import subprocess

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import server

CELL, PROTOCOL, PORT, MEMORY = "fabric-1.21.1", 767, 26180, "4G"
CHANNELS = ("hello", "home", "column", "cube", "light", "forget")
# How far from a player a cube may be sent, in cubes: view distance of 4, the border chunks and the step it walks.
REACH = 8
HIGH, GROUND, GATHER = 3000, 150, (0, 8000, 0)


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


class Player:
    def __init__(self, name, modded):
        self.modded, self.distance = modded, 4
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
        self.reader, self.writer = await asyncio.open_connection("127.0.0.1", PORT)
        self.send(0, number(PROTOCOL) + text("127.0.0.1") + struct.pack(">H", PORT) + number(2))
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


class Crowd:
    def __init__(self, game, pid, modded):
        self.game, self.pid, self.modded, self.players, self.bad = game, pid, modded, [], []

    def check(self, name, good):
        print(f"{'OK  ' if good else 'FAIL'} {name}", flush=True)
        if not good:
            self.bad.append(name)

    async def ask(self, command, pattern, timeout=60):
        return await asyncio.to_thread(self.game.ask, command, pattern, timeout)

    async def join(self, player):
        player.task = asyncio.create_task(player.play())
        try:
            await asyncio.wait_for(player.inside.wait(), 90)
        except asyncio.TimeoutError:
            print(f"     {player.name}: {player.state} {player.lost}", flush=True)

    async def leave(self, player):
        player.writer.close()
        await asyncio.wait([player.task], timeout=10)

    async def grow(self, count):
        new = [Player(f"Bot{i}", self.modded) for i in range(len(self.players), count)]
        for start in range(0, len(new), 10):
            await asyncio.gather(*(self.join(player) for player in new[start:start + 10]))
        self.players += new
        self.game.say("gamemode creative @a")
        self.check(f"{count} players are in", all(player.inside.is_set() for player in self.players))

    def send_to(self, player, place, world="overworld"):
        self.game.say(f"execute in minecraft:{world} run tp {player.name} {place[0]} {place[1]} {place[2]}")

    async def settle(self):
        """Waits until each player has the land around it, then until nothing more of it comes in."""
        await asyncio.sleep(1)
        began, quiet, seen, missing = time.time(), time.time(), None, []
        while time.time() - began < 400 and (missing or time.time() - quiet < 4):
            missing = [player.name for player in self.players if player.inside.is_set() and not player.has_land()]
            now = [len(player.chunks) + len(player.cubes) for player in self.players]
            if now != seen:
                seen, quiet = now, time.time()
            await asyncio.sleep(0.5)
        print(f"     land in after {quiet - began:.0f} s" + (f", missing for {missing[:5]}" if missing else ""), flush=True)

    async def measure(self, name):
        await self.settle()
        before = [(player.packets, player.bytes) for player in self.players]
        began, ticks = time.time(), []
        for _ in range(3):
            await asyncio.sleep(5.5)
            line = await self.ask("tick query", r"P50")
            ticks.append([float(value) for value in re.findall(r"P\d+: ([\d.]+)", line or "")])
        spent = time.time() - began
        packets = sum(player.packets - old[0] for player, old in zip(self.players, before)) / len(self.players) / spent
        amount = sum(player.bytes - old[1] for player, old in zip(self.players, before)) / len(self.players) / spent
        middle, worst = sorted(tick[0] for tick in ticks)[1], max(tick[-1] for tick in ticks)
        print(f"     {len(self.players)} players, {name}: tick {middle:.1f} ms, worst {worst:.1f} ms, memory {await asyncio.to_thread(self.memory)} MB, "
              f"{packets:.0f} packets/s and {amount / 1024:.1f} KB/s each", flush=True)
        return middle

    def memory(self):
        jcmd = pathlib.Path(self.game.process.args[5]).parent / "jcmd"
        subprocess.run([jcmd, str(self.pid), "GC.run"], capture_output=True)
        said = subprocess.run([jcmd, str(self.pid), "GC.heap_info"], capture_output=True, text=True).stdout
        return int(re.search(r"used (\d+)K", said)[1]) // 1024

    def spot(self, index, height):
        """A place of its own, 400 blocks from the others."""
        return index % 10 * 400 - 1800, height, index // 10 * 400 - 1800

    async def spread(self, height):
        for index, player in enumerate(self.players):
            self.send_to(player, self.spot(index, height))

    async def build(self):
        """Each player gets a block of its own colour next to it, then must have received that cube."""
        colours = ("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black")
        for index, player in enumerate(self.players):
            x, y, z = self.spot(index, HIGH)
            self.game.say(f"setblock {x} {y - 2} {z} {colours[index % 16]}_wool")
        await asyncio.sleep(3)
        kept = 0
        for index, player in enumerate(self.players):
            x, y, z = self.spot(index, HIGH)
            answer = await self.ask(f"execute if block {x} {y - 2} {z} {colours[index % 16]}_wool", r"Test (passed|failed)")
            kept += "passed" in (answer or "")
        self.check(f"{len(self.players)} blocks, each in its colour", kept == len(self.players))
        got = sum((x, y - 2, z) in player.changes or (x >> 4, (y - 2) >> 4, z >> 4) in player.cubes for index, player in enumerate(self.players) for x, y, z in [self.spot(index, HIGH)])
        self.check(f"each player received its own block ({got})", got == len(self.players))

    async def live(self):
        """Some die, some go to the Nether and back, some leave and come back where they were."""
        some = self.players[::5]
        deaths = sum(player.deaths for player in some)
        for player in some:
            self.game.say(f"kill {player.name}")
        await asyncio.sleep(4)
        self.check(f"{len(some)} die and come back to life", sum(player.deaths for player in some) == deaths + len(some))
        for player in some:
            self.send_to(player, (8, 100 if not self.modded else 2000, 8), "the_nether")
        await asyncio.sleep(5)
        answer = await self.ask("execute in minecraft:the_nether if entity @a[distance=0..]", r"Test (passed|failed)")
        self.check(f"{len(some)} go to the Nether", f"count: {len(some)}" in (answer or "") or len(some) == 1 and "passed" in (answer or ""))
        height = HIGH if self.modded else GROUND
        for index, player in enumerate(self.players):
            if player in some:
                self.send_to(player, self.spot(index, height))
        await asyncio.sleep(4)
        await asyncio.gather(*(self.leave(player) for player in some))
        await asyncio.gather(*(self.join(player) for player in some))
        back = sum(math.dist(player.place, self.spot(index, height)) < 12 for index, player in enumerate(self.players) if player in some)
        self.check(f"{len(some)} leave and come back where they were ({back})", back == len(some))

    async def step(self, count):
        await self.grow(count)
        await self.spread(GROUND)
        slowest = await self.measure("spread, on the ground")
        if self.modded:
            await self.spread(HIGH)
            await self.build_after_land()
            slowest = max(slowest, await self.measure("spread, 3000 up"))
        await self.live()
        for player in self.players:
            self.send_to(player, GATHER if self.modded else (0, GROUND, 0))
        slowest = max(slowest, await self.measure("all in one place" + (", 8000 up" if self.modded else "")))
        strays = [(player.name, player.strays[0]) for player in self.players if player.strays]
        self.check("nobody receives the cubes of others" + (f" {strays[:3]}" if strays else ""), not strays)
        self.check("nobody was thrown out", not [print("    ", player.name, player.lost) for player in self.players if not player.inside.is_set()])
        return slowest

    async def build_after_land(self):
        await self.settle()
        await self.build()


async def visit(game, pid, modded, counts):
    crowd = Crowd(game, pid, modded)
    for count in counts:
        if await crowd.step(count) > 50:
            print(f"     over 50 ms per tick with {count} players: stopped there", flush=True)
            break
    for player in crowd.players:
        player.task.cancel()
    return crowd.bad


def java_under(process):
    """The server starts behind taskset and nice, which become it: same number."""
    return process.pid


if __name__ == "__main__":
    modded = "--without" not in sys.argv
    counts = [int(word) for word in sys.argv[1:] if word.isdigit()] or [1, 10, 50, 100]
    server.SERVERS = server.SERVERS.parent / "crowd"
    command, folder, old = server.prepare(CELL, False)
    if not modded:
        for jar in (folder / "mods").glob("boundlesscosmos-*.jar"):
            jar.unlink()
    with open(folder / "server.properties", "a") as properties:
        properties.write(f"server-port={PORT}\nmax-players=200\nallow-flight=true\nspawn-monsters=true\n")
    command = [f"-Xmx{MEMORY}" if word.startswith("-Xmx") else word for word in command]
    game = server.Server(command, folder, folder / "crowd.log", old)
    try:
        assert game.wait(r"Done \(", 240), "the server did not start"
        bad = asyncio.run(visit(game, java_under(game.process), modded, counts))
    finally:
        game.stop()
    bad += server.alarms(game.lines)
    print(f"{'FAIL' if bad else 'OK'}", *bad[:8], sep="\n     ")
    sys.exit(bool(bad))
