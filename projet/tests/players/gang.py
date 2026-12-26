"""Many simulated players at once: what they do, and what each one costs."""
import asyncio
import math
import pathlib
import re
import subprocess
import time

from players.player import Player

HIGH, GROUND, GATHER = 3000, 150, (0, 8000, 0)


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
