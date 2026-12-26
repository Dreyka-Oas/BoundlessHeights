"""Starts built jars on real dedicated servers and checks the mod through the console.

usage: server.py [--planets] [cell...]      cell = loader-version, for example fabric-26.4.1; none = all
--planets: checks the edge of the world's own planet and the planets of other mods, with the jars of build/example
(made by ./gradlew build -Pexample), instead of everything else in an endless world.
"""
import os
import pathlib
import queue
import re
import shutil
import subprocess
import sys
import threading
import time
import urllib.request

sys.path.insert(0, str(pathlib.Path(__file__).parent))
from client import wait_for_room

ROOT = pathlib.Path(__file__).resolve().parents[2]
HOME = pathlib.Path.home() if (pathlib.Path.home() / ".local/share/mcweb").exists() else pathlib.Path("/home/dreykaoas")
SERVERS = pathlib.Path("/root/.cache/boundlesscosmos/servers")
INSTALLERS = HOME / ".local/share/mcweb/installers"
FABRIC_API = pathlib.Path("/root/.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/fabric-api")
GUARD = HOME / ".claude/skills/resource-guard/scripts/guard.py"
FIRST_PORT = 26100


def properties(cell):
    loader, version = cell.split("-", 1)
    lines = (ROOT / "gradle.properties").read_text().splitlines()
    lines += (ROOT / "versions" / loader / version / "gradle.properties").read_text().splitlines()
    return {"loader": loader, "minecraft_version": version} | dict(line.split("=", 1) for line in lines if "=" in line)


def all_cells():
    return sorted(f"{file.parts[-3]}-{file.parts[-2]}" for file in (ROOT / "versions").glob("*/*/gradle.properties"))


def port(cell):
    return FIRST_PORT + all_cells().index(cell)


def install(p, folder):
    java = f"/usr/lib/jvm/java-{p['java_version']}-openjdk/bin/java"
    version, loader = p["minecraft_version"], p["loader_version"]
    if not (folder / "installed").exists():
        shutil.rmtree(folder, ignore_errors=True)
        folder.mkdir(parents=True)
        if p["loader"] == "fabric":
            urllib.request.urlretrieve(f"https://meta.fabricmc.net/v2/versions/loader/{version}/{loader}/2.0.1/server/jar", folder / "server.jar")
        else:
            name = f"forge-{version}-{loader}" if p["loader"] == "forge" else f"neoforge-{loader}"
            with open(folder / "install.log", "w") as log:
                subprocess.run([java, "-Xmx1g", "-jar", INSTALLERS / f"{name}-installer.jar", "--installServer", folder],
                               cwd=folder, stdout=log, stderr=log, check=True)
        (folder / "installed").touch()
    # CORES=<list> keeps the same ones each time, to compare two speeds.
    cores = os.environ.get("CORES") or subprocess.run(["mcweb", "cores", "2"], capture_output=True, text=True, check=True).stdout.strip()
    command = ["taskset", "-c", cores, "nice", "-n", "10", java, "-Xmx2G"]
    if p["loader"] == "fabric":
        return [*command, "-jar", "server.jar", "nogui"]
    arguments = next(folder.glob("libraries/net/*/*/*/unix_args.txt"), None)
    if arguments:
        return [*command, f"@{arguments.relative_to(folder)}", "nogui"]
    jar = next(folder.glob("*forge*shim*.jar"), None) or next(folder.glob("*forge*.jar"))
    return [*command, "-jar", jar.name, "nogui"]


class Server:
    def __init__(self, command, folder, log, old):
        self.old = old  # 1.20.1: no "tick sprint", no condition written inside a command
        self.lines, self.queue = [], queue.Queue()
        self.process = subprocess.Popen(command, cwd=folder, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                        stderr=subprocess.STDOUT, text=True, errors="replace")
        self.log = open(log, "w")
        threading.Thread(target=self.read, daemon=True).start()

    def read(self):
        for line in self.process.stdout:
            self.log.write(line)
            self.log.flush()
            self.lines.append(line)
            self.queue.put(line)
        self.queue.put(None)

    def wait(self, pattern, timeout):
        end = time.time() + timeout
        while time.time() < end:
            try:
                line = self.queue.get(timeout=max(0.01, end - time.time()))
            except queue.Empty:
                return None
            if line is None:
                return None
            if re.search(pattern, line):
                return line
        return None

    def say(self, command):
        self.unread = True
        self.process.stdin.write(command + "\n")
        self.process.stdin.flush()

    def ask(self, command, pattern, timeout=30):
        if getattr(self, "unread", False):
            # The answer of a command said before, an error for example, must not be read as the answer of this one.
            self.say("list")
            self.wait(r"players online", timeout)
        while not self.queue.empty():
            self.queue.get()
        self.say(command)
        self.unread = False
        return self.wait(pattern, timeout)

    def passes(self, condition):
        return "passed" in (self.ask(f"execute {condition}", r"Test (passed|failed)|<--\[HERE\]|not loaded|Incorrect") or "")

    def block(self, place, block, world="overworld"):
        return self.passes(f"in minecraft:{world} if block {' '.join(map(str, place))} {block}")

    def put(self, place, block, world="overworld"):
        answer = self.ask(f"execute in minecraft:{world} run setblock {' '.join(map(str, place))} {block}", r"Changed the block|Could not set|<--\[HERE\]|not loaded|out of")
        return "Changed" in (answer or "")

    def ticks(self, count):
        """Lets game time pass, as fast as the machine can."""
        if self.old:
            time.sleep(count / 20 + 0.5)
            return
        self.ask(f"tick sprint {count}", r"Sprint completed", 120)

    def soon(self, condition, seconds=180):
        """Far land loads in real time, however fast the game time passes: asks again until it holds."""
        end = time.time() + seconds
        while not condition():
            if time.time() > end:
                return False
            self.ticks(20)
            time.sleep(0.2)
        return True

    def stop(self):
        if self.process.poll() is None:
            try:
                self.say("stop")
                self.process.wait(90)
            except Exception:
                self.process.kill()


FAR = 999_999_000  # close to the last block; must be a multiple of 8 so that a position keeps its decimals
BUILDS = [(8, y, 8) for y in (319, 320, 335, 336, 1000, 5000, 999_000, 600_000_000, FAR, -65, -300, -5000, -999_000, -FAR)]
# A corner of the world as far as it goes: X, Z.
EDGE = (990_000_000, -990_000_000)
# The key naming the kind of a condition changed over the versions: both are given, the game ignores the other.
LIT = '{condition:"minecraft:location_check",type:"minecraft:location_check",predicate:{light:{light:%d}}}'


def light(server, place, level):
    predicate = f"light:{level}" if server.old else LIT % level
    return server.passes(f"positioned {' '.join(map(str, place))} if predicate {predicate}")


def write_light_pack(world):
    """1.20.1 reads conditions from a data pack only."""
    pack = world / "datapacks/light"
    (pack / "data/light/predicates").mkdir(parents=True)
    (pack / "pack.mcmeta").write_text('{"pack":{"pack_format":15,"description":"light"}}')
    for level in range(16):
        (pack / f"data/light/predicates/{level}.json").write_text(
            '{"condition":"minecraft:location_check","predicate":{"light":{"light":%d}}}' % level)


def first_visit(s, check):
    for world in ("overworld", "the_nether", "the_end"):
        s.ask(f"execute in minecraft:{world} run forceload add 0 0 31 31", r"force loaded|Marked")
    s.ticks(40)

    ground(s, check)
    builds(s, check)
    machines(s, check)
    lamps(s)
    lights(s, check)
    far_corner(s, check)
    enderman_jumps(s, check)
    highest_block(s, check)
    other_worlds(s, check)
    weather_under_clouds(s, check)
    air(s, check)


def ground(s, check):
    check("no bedrock under the world", "No blocks" in (s.ask("fill 0 -64 0 15 -60 15 minecraft:air replace minecraft:bedrock", r"No blocks|Successfully") or ""))
    filled = s.ask("fill 16 -400 16 31 -385 31 minecraft:smooth_stone replace #minecraft:base_stone_overworld", r"No blocks|Successfully") or ""
    count = re.search(r"filled (\d+)", filled)
    check("rock far below", count and int(count[1]) > 1500)


def builds(s, check):
    for x, y, z in BUILDS:
        s.put((x, y, z), "minecraft:gold_block") or check(f"build at {y}", False)
    for x, y, z in BUILDS:
        check(f"block at {y}", s.block((x, y, z), "minecraft:gold_block"))
    check("build past the limit refused", not s.put((8, 1_000_000_100, 8), "minecraft:gold_block"))
    check("fill across the old ceiling", "64" in (s.ask("fill 0 310 0 0 373 0 minecraft:glass", r"filled|<--") or ""))

    s.put((4, 1000, 4), 'minecraft:chest{Items:[{Slot:0b,id:"minecraft:diamond",count:7,Count:7b}]}')
    check("chest keeps its items", "diamond" in (s.ask("data get block 4 1000 4 Items", r"block data|<--|not a block") or ""))


def machines(s, check):
    """Redstone, pistons and water, across the limits between cubes."""
    s.put((10, 1000, 4), "minecraft:stone")
    s.put((11, 1000, 4), "minecraft:stone")
    s.put((10, 1001, 4), "minecraft:repeater[facing=west,delay=4]")
    s.put((11, 1001, 4), "minecraft:redstone_lamp")
    s.put((9, 1001, 4), "minecraft:redstone_block")
    s.ticks(20)
    check("repeater and lamp", s.block((11, 1001, 4), "minecraft:redstone_lamp[lit=true]"))

    for y in (319, 1007, -449):
        s.put((13, y - 1, 13), "minecraft:piston[facing=up]")
        s.ask(f"fill 13 {y} 13 13 {y + 2} 13 minecraft:air", r"filled|No blocks")
        s.put((13, y, 13), "minecraft:iron_block")
        s.put((12, y - 1, 13), "minecraft:redstone_block")
        s.ticks(10)
        check(f"piston through {y}", s.block((13, y + 1, 13), "minecraft:iron_block"))

    s.ask("fill 1 980 10 3 980 12 minecraft:stone", "filled")
    s.put((2, 1010, 11), "minecraft:water")
    s.ticks(300)
    check("water falls through cubes", s.block((2, 981, 11), "minecraft:water"))


def lamps(s):
    """The roofs and lamps that lights() measures."""
    s.ask("fill 20 2000 20 30 2000 30 minecraft:stone", "filled")
    s.put((25, 1998, 25), "minecraft:torch") or s.put((25, 1998, 25), "minecraft:glowstone")
    s.put((25, 1996, 25), "minecraft:glowstone")
    s.ask("fill 2 -430 2 12 -420 12 minecraft:air", "filled")
    s.put((7, -425, 7), "minecraft:glowstone")
    s.ask("fill 8 3000 8 24 3000 24 minecraft:stone", "filled")
    s.ticks(20)


def highest_block(s, check):
    s.say("execute positioned 8 0 8 positioned over motion_blocking run summon minecraft:marker ~ ~ ~ {Tags:[\"top\"]}")
    check("highest block found", "9.99999001E8d" in (s.ask("data get entity @e[tag=top,limit=1] Pos", r"entity data|No entity") or ""))
    s.say("kill @e[tag=top]")


def other_worlds(s, check):
    for world, y in (("the_nether", 3000), ("the_nether", -700), ("the_end", 3000), ("the_end", -700)):
        check(f"{world} at {y}", s.put((5, y, 5), "minecraft:gold_block", world) and s.block((5, y, 5), "minecraft:gold_block", world))
    check("nether ground goes down", not s.block((5, -300, 5), "minecraft:air", "the_nether") or not s.block((9, -310, 9), "minecraft:air", "the_nether"))
    check("nothing under the end", s.block((9, -300, 9), "minecraft:air", "the_end"))


def enderman_jumps(s, check):
    """Hurt far above any ground, an enderman looks for a place below: the search must not freeze the server."""
    y = 600_000_000
    s.ask(f"fill 0 {y + 40} 0 31 {y + 40} 31 minecraft:stone", "filled")
    s.ask(f"summon minecraft:enderman 16.5 {y + 41} 16.5 {{Tags:[jumper],PersistenceRequired:1b}}", "Summoned")
    answered = True
    for _ in range(12):
        answered = answered and s.ask("damage @e[tag=jumper,limit=1] 0.5 minecraft:drown", r"Applied|invulnerable|No entity|<--", 4)
        time.sleep(0.55)  # a creature just hurt cannot be hurt again at once
    check("an enderman jumping up there never freezes the server", answered)
    s.ask("kill @e[tag=jumper]", "Killed|No entity")
    s.ask(f"fill 0 {y + 40} 0 31 {y + 40} 31 minecraft:air", "filled")  # or it would shade everything below


def far_corner(s, check):
    x, z = EDGE
    s.ask(f"execute in minecraft:overworld run forceload add {x} {z} {x + 31} {z + 31}", r"force loaded|Marked|<--")
    s.ticks(60)
    for y in (200, 5000, 990_000_000, -990_000_000):
        s.ask(f"fill {x} {y} {z} {x + 12} {y} {z + 12} minecraft:stone", "filled")
        s.ask(f"fill {x} {y - 12} {z} {x + 12} {y - 1} {z + 12} minecraft:air", "filled|No blocks")
        check(f"far corner, build at {y}", s.put((x + 1, y + 1, z + 1), "minecraft:gold_block"))
        s.put((x + 6, y - 4, z + 6), "minecraft:glowstone")
    s.ask(f"summon minecraft:armor_stand {x + 3}.5 203 {z + 3}.5 {{Tags:[far]}}", "Summoned")
    s.put((x + 9, 5003, z + 9), "minecraft:water")
    for y in (200, 5000, 990_000_000, -990_000_000):
        check(f"far corner, light at {y}", s.soon(lambda: light(s, (x + 6, y - 3, z + 6), 14) and light(s, (x + 8, y - 4, z + 6), 13)))
    # Higher and lower, creatures wait for a player: play.py checks them.
    check("far corner, falls and stands", s.soon(lambda: s.passes(f"positioned {x + 3}.5 201 {z + 3}.5 if entity @e[tag=far,distance=..0.6]")))
    check("far corner, water runs", s.soon(lambda: s.block((x + 8, 5001, z + 9), "minecraft:water")))
    s.ask("kill @e[tag=far]", "Killed|No entity")


def far_corner_stays(s, check, when):
    x, z = EDGE
    for y in (200, 5000, 990_000_000, -990_000_000):
        check(f"{when}: far corner at {y}", s.block((x + 1, y + 1, z + 1), "minecraft:gold_block"))


def lights(s, check):
    def lit(x, y, z, *levels):
        return s.soon(lambda: any(light(s, (x, y, z), level) for level in levels), 20)

    check("full daylight above a roof", lit(25, 3001, 25, 15))
    check("lamp under a roof", lit(25, 1995, 25, 14))
    check("lamp far below", lit(7, -424, 7, 14) and lit(9, -425, 7, 13))
    check("dark far below", lit(12, -430, 2, 0, 1))
    for y in (2998, 2990, 2500):
        check(f"daylight fades under a roof, at {y}", lit(25, y, 14, 15) and lit(11, y, 14, 11) and lit(16, y, 14, 8))


def still_there(s, check, when):
    for x, y, z in BUILDS:
        check(f"{when}: block at {y}", s.block((x, y, z), "minecraft:gold_block"))
    check(f"{when}: chest", "diamond" in (s.ask("data get block 4 1000 4 Items", r"block data|<--|not a block") or ""))
    check(f"{when}: lamp", s.block((11, 1001, 4), "minecraft:redstone_lamp[lit=true]"))
    check(f"{when}: nether", s.soon(lambda: s.block((5, -700, 5), "minecraft:gold_block", "the_nether")))
    check(f"{when}: end", s.soon(lambda: s.block((5, 3000, 5), "minecraft:gold_block", "the_end")))
    check(f"{when}: rock changed by hand", "No blocks" in (s.ask("fill 16 -400 16 31 -385 31 minecraft:smooth_stone replace #minecraft:base_stone_overworld", r"No blocks|Successfully") or ""))
    far_corner_stays(s, check, when)
    s.block((25, 2000, 25), "minecraft:stone"), s.block((25, 1996, 25), "minecraft:glowstone"), s.block((7, -425, 7), "minecraft:glowstone")
    for x, z in ((8, 8), (20, 8), (8, 20), (20, 20)):
        check(f"{when}: roof at {x}, {z}", s.block((x, 3000, z), "minecraft:stone"))
    s.ticks(5)
    lights(s, lambda name, ok: check(f"{when}: {name}", ok))


# Up to these versions the game itself ticks blocks and lets snow settle only near a player: client.py checks it there.
NEAR_PLAYERS_ONLY = ("1.20.1", "1.21.1", "1.21.4")


def weather_under_clouds(s, check):
    """Two snowy fields side by side, one under the clouds and one above them: snow settles on the lower one only.

    Side by side: snow falls on the highest block of a column alone.
    """
    fields = {150: 96, 250: 128}
    for y, x in fields.items():
        s.ask(f"forceload add {x} 96 {x + 15} 111", r"force loaded|Marked")
        s.ask(f"fillbiome {x} {y - 2} 96 {x + 15} {y + 5} 111 minecraft:snowy_plains", r"biome|<--")
        s.ask(f"fill {x} {y} 96 {x + 15} {y} 111 minecraft:stone", "filled")
    s.say("weather rain")
    lies = lambda y: "No blocks" not in (s.ask(f"fill {fields[y]} {y + 1} 96 {fields[y] + 15} {y + 1} 111 minecraft:air replace minecraft:snow", r"No blocks|filled|<--") or "No blocks")
    if not s.near_only:
        check("snow settles under the clouds", s.soon(lambda: lies(150)))
    s.ticks(2000)
    check("no snow above the clouds", not lies(250))
    s.say("weather clear")
    s.say("time set noon")
    s.ticks(200)


def air(s, check):
    """The same things near the ground and above the air: they live below, and die or cannot stay above."""
    low, high = 90, 150
    for rule in ("doDaylightCycle false", "advance_time false", "doWeatherCycle false", "advance_weather false", "weather clear", "time set noon"):
        s.say(("gamerule " if "false" in rule else "") + rule)
    for left in (160, 192):
        s.ask(f"forceload add {left} 96 {left + 15} 111", r"force loaded|Marked")
    s.ticks(60)
    for y, left in ((low, 160), (high, 192)):
        # A closed box: water or sand of the land around would otherwise pour into the low field.
        s.ask(f"fill {left} {y} 96 {left + 15} {y + 13} 111 minecraft:glass hollow", "filled")
        s.ask(f"fill {left} {y - 1} 96 {left + 15} {y} 111 minecraft:stone", "filled")
        s.put((left + 1, y, 97), "minecraft:grass_block")
        s.put((left + 3, y, 99), "minecraft:sand")
        s.put((left + 3, y + 1, 99), "minecraft:cactus")
        s.put((left + 5, y, 97), "minecraft:netherrack")
        s.put((left + 5, y + 1, 97), "minecraft:fire")
        for name, kind, x in (("cow", "cow", 8), ("stand", "armor_stand", 12), ("husk", "husk", 4)):
            s.ask(f"summon minecraft:{kind} {left + x}.5 {y + 1} 104.5 {{Tags:[{name}{y}]}}", "Summoned")
    s.say("gamerule randomTickSpeed 1000")
    s.say("gamerule random_tick_speed 1000")
    if not s.near_only:
        check("air: grass turns to dirt above it", s.soon(lambda: s.block((193, high, 97), "minecraft:dirt"), 60))
    check("air: a plant dies above it", s.soon(lambda: not s.block((195, high + 1, 99), "minecraft:cactus"), 60))
    check("air: a fire goes out above it", s.soon(lambda: s.block((197, high + 1, 97), "minecraft:air"), 60))
    check("air: a creature dies above it", s.soon(lambda: s.passes(f"unless entity @e[tag=cow{high}]"), 60))
    check("air: an armor stand needs none", s.passes(f"if entity @e[tag=stand{high}]"))
    check("air: the undead need none", s.passes(f"if entity @e[tag=husk{high}]"))
    s.say("gamerule randomTickSpeed 3")
    s.say("gamerule random_tick_speed 3")
    check("air: grass stays below", s.block((161, low, 97), "minecraft:grass_block"))
    check("air: a fire burns below", s.block((165, low + 1, 97), "minecraft:fire"))
    check("air: a plant lives below", s.block((163, low + 1, 99), "minecraft:cactus"))
    check("air: a creature lives below", s.passes(f"if entity @e[tag=cow{low}]"))


def rock(s, place, height=16):
    """How many blocks of natural rock a chunk holds between y and y + height - 1. Turns them into smooth stone."""
    x, y, z = place
    answer = s.ask(f"fill {x} {y} {z} {x + 15} {y + height - 1} {z + 15} minecraft:smooth_stone replace #minecraft:base_stone_overworld", r"No blocks|filled|<--|not loaded") or ""
    count = re.search(r"filled (\d+)", answer)
    return int(count[1]) if count else 0 if "No blocks" in answer else -1


def planets_first_visit(s, check):
    for x, z in ((0, 0), (49984, 0), (-50016, 0), (0, 49984), (50400, 0), (50400, 800)):
        s.ask(f"execute in minecraft:overworld run forceload add {x} {z} {x + 31} {z + 15}", r"force loaded|Marked")
    s.ticks(40)
    for side, inside, outside in (("east", (49984, 0), (50000, 0)), ("west", (-50000, 0), (-50016, 0))):
        check(f"ground up to the {side} edge", s.soon(lambda: rock(s, (inside[0], -60, inside[1]), 64) > 3000))
        check(f"deep ground up to the {side} edge", rock(s, (inside[0], -2000, inside[1])) > 1000)
        check(f"nothing past the {side} edge", s.soon(lambda: rock(s, (outside[0], -60, outside[1]), 128) == 0))
        check(f"nothing deep past the {side} edge", rock(s, (outside[0], -2000, outside[1])) == 0)
    check("rock at the bottom of the world", rock(s, (0, -50000, 0)) > 1000)
    check("nothing under the bottom", rock(s, (0, -50016, 0)) == 0)
    check("no water past the edge", "No blocks" in (s.ask("fill 50000 0 0 50015 100 15 minecraft:glass replace minecraft:water", r"No blocks|filled|<--") or ""))

    s.ask("fill 49990 4999 0 50008 4999 15 minecraft:stone", "filled")
    s.put((49999, 5000, 8), "minecraft:water")
    s.ticks(60)
    check("water runs to the edge and stops", s.soon(lambda: s.block((49998, 5000, 8), "minecraft:water")) and s.block((50000, 5000, 8), "minecraft:air"))

    check("moon, inside", s.block((50400, 2000, 0), "minecraft:andesite"))
    check("moon, surface", s.block((50400, 2120, 0), "minecraft:gravel") and s.block((50400, 2121, 0), "minecraft:air"))
    check("moon, underside", s.block((50400, 1880, 0), "minecraft:gravel") and s.block((50400, 1879, 0), "minecraft:air"))
    check("planet at normal heights", s.block((50400, 140, 800), "minecraft:snow_block") and s.block((50400, 100, 800), "minecraft:packed_ice") and s.block((50400, 59, 800), "minecraft:air"))
    check("sun on the moon", s.soon(lambda: light(s, (50400, 2121, 0), 15)))
    check("night under the moon", s.soon(lambda: light(s, (50416, 1879, 8), 0)))
    check("night far under the moon", s.soon(lambda: light(s, (50416, 1000, 8), 0)))
    check("sun beside the moon", s.soon(lambda: light(s, (50416, 2200, 8), 15)))
    check("sun on the planet at normal heights", s.soon(lambda: light(s, (50400, 141, 800), 15)))
    for place, x, y, z, biome in (("moon", 50400, 2125, 0, "desert"), ("planet at normal heights", 50400, 150, 800, "snowy_plains"),
                                  ("space", 50400, 5000, 0, "the_void"), ("space beside the edge", 50010, 60, 8, "the_void")):
        check(f"climate, {place}", s.passes(f"if biome {x} {y} {z} minecraft:{biome}"))
    check("climate of home untouched", s.passes("unless biome 8 60 8 minecraft:the_void"))

    s.ask("fill 4 199 4 12 199 12 minecraft:stone", "filled")
    for name, x, y, z in (("heavy", 8, 222, 8), ("light", 50400, 163, 800)):
        s.ask(f"summon minecraft:cow {x}.5 {y} {z}.5 {{Tags:[{name}]}}", "Summoned")
    check("a fall kills at home", s.soon(lambda: s.passes("unless entity @e[tag=heavy]"), 20))
    check("the same fall is harmless where things are light", s.soon(lambda: s.passes("positioned 50400.5 141 800.5 if entity @e[tag=light,distance=..3]"), 30))
    check("planet changed by hand", s.put((50400, 2000, 0), "minecraft:gold_block") and s.put((50400, 2121, 0), "minecraft:gold_block"))
    sun_and_moon(s, check)


def sun_and_moon(s, check):
    """The two bodies every world has."""
    s.ask("forceload add 60000 0 60031 31", r"force loaded|Marked")
    s.ask("forceload add -60000 0 -59969 31", r"force loaded|Marked")
    s.ticks(20)
    check("real moon, inside", s.soon(lambda: s.block((60000, 2000, 0), "minecraft:stone")))
    check("real moon, ends", s.block((60000, 2520, 0), "minecraft:air") and s.block((60000, 1480, 0), "minecraft:air"))
    check("sun, inside", s.soon(lambda: s.block((-60000, 2000, 0), "minecraft:netherrack")))
    check("sun, ends", s.block((-60000, 3510, 0), "minecraft:air") and s.block((-60000, 490, 0), "minecraft:air"))
    check("light of the sun reaches its underside", s.soon(lambda: any(s.block((x, y, 8), "minecraft:air") and light(s, (x, y, 8), 14) for x in (-59996, -59984, -59972) for y in range(490, 508))))


def planets_stay(s, check, when):
    check(f"{when}: changes on the moon", s.block((50400, 2000, 0), "minecraft:gold_block") and s.block((50400, 2121, 0), "minecraft:gold_block"))
    check(f"{when}: rest of the moon", s.block((50401, 2000, 0), "minecraft:andesite") and s.block((50401, 2119, 0), "minecraft:gravel"))
    check(f"{when}: edge", rock(s, (50000, -2000, 0)) == 0 and s.block((49990, -1990, 8), "minecraft:smooth_stone") | s.block((49985, -1995, 3), "minecraft:smooth_stone") | s.block((49995, -1988, 12), "minecraft:smooth_stone"))


def old_world(s, check):
    """Without the file written at its creation, a world is an old one: it must go on where it would have been cut."""
    s.ask("execute in minecraft:overworld run forceload add 50000 6400 50015 6415", r"force loaded|Marked")
    check("world made before the mod: never cut", s.soon(lambda: rock(s, (50000, -60, 6400), 64) > 3000) and rock(s, (50000, -2000, 6400)) > 1000)


def prepare(cell, planets):
    """An empty server folder holding the jar to test."""
    p, folder = properties(cell), SERVERS / cell
    command = install(p, folder)
    for leftover in ("world", "config", "mods", "logs", "crash-reports"):
        shutil.rmtree(folder / leftover, ignore_errors=True)
    (folder / "mods").mkdir()
    old = p["minecraft_version"] == "1.20.1"
    if old:
        write_light_pack(folder / "world")
    shutil.copy(next((ROOT / ("build/example" if planets else "build/jars")).glob(f"{p['mod_id']}-{cell}-*.jar")), folder / "mods")
    if p["loader"] == "fabric":
        shutil.copy(next(FABRIC_API.glob(f"{p['fabric_version']}/*/fabric-api-{p['fabric_version']}.jar")), folder / "mods")
    for other in os.environ.get("OTHER_MODS", "").split():
        shutil.copy(other, folder / "mods")
    if p["loader"] != "fabric":
        (folder / "config").mkdir()
        (folder / "config/fml.toml").write_text("versionCheck = false\n")  # no news to ask for: the pages of the libraries may be down
    (folder / "eula.txt").write_text("eula=true\n")
    (folder / "server.properties").write_text(
        f"online-mode=false\nserver-ip=127.0.0.1\nserver-port={port(cell)}\nlevel-seed=boundless\nwhite-list=false\nview-distance=4\nsimulation-distance=4\n"
        "spawn-protection=0\nuse-native-transport=false\nmax-tick-time=-1\npause-when-empty-seconds=-1\n")
    subprocess.run([sys.executable, "-I", str(GUARD), "wait", "--ram-gb", "3", "--timeout", "1800"], stdout=subprocess.DEVNULL, check=True)
    return command, folder, old


def settings_file(folder):
    return folder / "config/oas/boundlesscosmos/boundlesscosmos.json"


def planet_files(folder):
    """Where the size of the planet is remembered: the folder changed with 26.1."""
    return [folder / "world" / path / "boundlesscosmos/planet.properties" for path in (".", "dimensions/minecraft/overworld")]


def alarms(lines):
    return ["log: " + line.strip()[:220] for line in lines if re.search(r"/(ERROR|FATAL)\]|Exception|Mixin.*fail", line) and "No SystemInfoProvider" not in line][:6]


def without_the_mod(command, folder, old, check):
    """Opens the world in the plain game, then with the mod again: nothing built may be lost."""
    jar = next((folder / "mods").glob("boundlesscosmos-*.jar"))
    aside = folder / jar.name

    def visit(name, blocks):
        wait_for_room(250)
        server = Server(command, folder, folder / f"{name.replace(' ', '-')}.log", old)
        try:
            check(f"{name}: starts", server.wait(r"Done \(", 300))
            server.ask("forceload add 0 0 31 31", r"force loaded|Marked")
            for place in blocks:
                check(f"{name}: block at {place[1]}", server.soon(lambda: server.block(place, "minecraft:gold_block"), 20))
        finally:
            server.stop()
        return server.lines

    jar.replace(aside)
    lines = visit("without the mod", [place for place in BUILDS if -64 <= place[1] < 320])
    aside.replace(jar)
    return lines + visit("with the mod again", BUILDS)


class Report:
    """The checks of a run, those that hold and those that do not; loud = each one printed as it comes."""

    def __init__(self, loud=False):
        self.loud, self.done, self.bad = loud, [], []

    def __call__(self, name, good):
        if self.loud:
            print(f"{'OK  ' if good else 'FAIL'} {name}", flush=True)
        (self.done if good else self.bad).append(name)


def free_land(server, check):
    """The plain game refuses to open a world told to keep land loaded past 30 million blocks, and its own "remove all"
    can leave one behind."""
    for _ in range(5):
        server.ask("forceload remove all", "no longer|No chunks|Unmarked")
        if "No force loaded" in (server.ask("forceload query", r"force loaded chunk") or ""):
            return
    check("forceload remove all leaves no chunk", False)


def play(server, check, planets, visit):
    """What one start of the server is for: build, look again after a restart, then an old world."""
    if visit == 3:
        old_world(server, check)
        return
    begin, stays = (planets_first_visit, planets_stay) if planets else (first_visit, still_there)
    if visit == 1:
        begin(server, check)
        server.ticks(500)
    stays(server, check, "after unloading" if visit == 1 else "after a restart")
    if visit == 2:
        free_land(server, check)


def forget_size(folder, check):
    """Takes away the file written when a world is created: what is left looks like an old world."""
    size = [file for file in planet_files(folder) if file.exists()]
    check("size of the planet remembered", [file.read_text().split()[-1] for file in size] == ["half=50000"])
    for file in size:
        file.unlink()


def test(cell, planets, check):
    command, folder, old = prepare(cell, planets)
    if not planets:
        settings_file(folder).parent.mkdir(parents=True)
        settings_file(folder).write_text('{"homeWidth": 0, "airTop": 100}')
    lines = []
    for visit in (1, 2, 3) if planets else (1, 2):
        if visit == 3:
            forget_size(folder, check)
        wait_for_room(250)
        server = Server(command, folder, folder / f"visit{visit}.log", old)
        server.near_only = cell.split("-")[1] in NEAR_PLAYERS_ONLY
        try:
            if not server.wait(r"Done \(", 300):
                check(f"start {visit}: no Done line", False)
                break
            play(server, check, planets, visit)
        finally:
            server.stop()
            lines += server.lines
    if not planets and not check.bad:
        lines += without_the_mod(command, folder, old, check)
    check.bad += alarms(lines)
    if list(folder.glob("crash-reports/*")):
        check("no crash report", False)


def run(cell, planets):
    started, check = time.time(), Report()
    try:
        test(cell, planets, check)
    except Exception as error:
        check(repr(error), False)
    print(f"{'FAIL' if check.bad else 'OK  '} {cell}: {len(check.done)}/{len(check.done) + len(check.bad)} in {time.time() - started:.0f} s", *(f"\n     - {name}" for name in check.bad), flush=True)
    return not check.bad


def main():
    planets = sys.argv[1:2] == ["--planets"]
    cells = sys.argv[1 + planets:] or all_cells()
    passed = [run(cell, planets) for cell in cells]
    print(f"{sum(passed)}/{len(passed)} cells")
    sys.exit(not all(passed))


if __name__ == "__main__":
    main()
