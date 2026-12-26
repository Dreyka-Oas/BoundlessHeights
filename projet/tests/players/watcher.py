"""A simulated player that reads its cubes to the end."""
import asyncio
import io
import time
import zlib

from players.player import PORT, Player
from players.protocol import read_number


class Watcher(Player):
    """Reads its cubes to the end: how large they are, and how many signs came with them or after them."""

    def __init__(self, name, distance):
        super().__init__(name, True, PORT + 1)
        self.distance = distance
        self.largest = self.signs = 0

    def take(self, data):
        stream = io.BytesIO(data)
        if self.compressed:
            stream = io.BytesIO(zlib.decompress(data[stream.tell():]) if read_number(stream) else data[stream.tell():])
        size, start = len(stream.getvalue()), stream.tell()
        packet = read_number(stream)
        if self.state == "play" and packet == 7:
            self.signs += 1
        if self.state == "play" and packet == 25 and stream.read(read_number(stream)) == b"boundlesscosmos:cube":
            self.largest = max(self.largest, size)
            for _ in range(3):
                read_number(stream)
            for _ in range(3):  # blocks, light of the sky, light of the lamps
                stream.read(read_number(stream))
            self.signs += read_number(stream)
        stream.seek(start)
        getattr(self, "in_" + self.state)(read_number(stream), stream)


async def enter(player):
    player.task = asyncio.create_task(player.play())
    await asyncio.wait_for(player.inside.wait(), 90)


async def until(condition, seconds):
    end = time.time() + seconds
    while not condition() and time.time() < end:
        await asyncio.sleep(0.2)
    return condition()
