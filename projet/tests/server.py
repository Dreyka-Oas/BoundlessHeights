"""Starts built jars on real dedicated servers and checks the mod through the console.

usage: server.py [-j N] [cell...]      cell = loader-version, for example fabric-26.4.1; none = all
"""
import pathlib
import queue
import re
import shutil
import subprocess
import sys
import threading
import time
import urllib.request
from concurrent.futures import ThreadPoolExecutor

sys.path.insert(0, str(pathlib.Path(__file__).parent))
from client import wait_for_room

ROOT = pathlib.Path(__file__).resolve().parents[2]
HOME = pathlib.Path.home() if (pathlib.Path.home() / ".local/share/mcweb").exists() else pathlib.Path("/home/dreykaoas")
SERVERS = pathlib.Path("/root/.cache/boundlessy/servers")
INSTALLERS = HOME / ".local/share/mcweb/installers"
FABRIC_API = pathlib.Path("/root/.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/fabric-api")
GUARD = HOME / ".claude/skills/resource-guard/scripts/guard.py"
FIRST_PORT = 26100
install_lock = threading.Lock()


def properties(cell):
    loader, version = cell.split("-", 1)
    lines = (ROOT / "gradle.properties").read_text().splitlines()
    lines += (ROOT / "versions" / loader / version / "gradle.properties").read_text().splitlines()
    return {"loader": loader, "minecraft_version": version} | dict(line.split("=", 1) for line in lines if "=" in line)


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
            with install_lock, open(folder / "install.log", "w") as log:
                subprocess.run([java, "-Xmx1g", "-jar", INSTALLERS / f"{name}-installer.jar", "--installServer", folder],
                               cwd=folder, stdout=log, stderr=log, check=True)
        (folder / "installed").touch()
    command = ["taskset", "-c", "0-5", "nice", "-n", "10", java, "-Xmx2G"]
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
        self.process.stdin.write(command + "\n")
        self.process.stdin.flush()

    def ask(self, command, pattern, timeout=30):
        while not self.queue.empty():
            self.queue.get()
        self.say(command)
        return self.wait(pattern, timeout)

    def passes(self, condition):
        return "passed" in (self.ask(f"execute {condition}", r"Test (passed|failed)|<--\[HERE\]|not loaded|Incorrect") or "")

    def block(self, x, y, z, block, world="overworld"):
        return self.passes(f"in minecraft:{world} if block {x} {y} {z} {block}")

    def put(self, x, y, z, block, world="overworld"):
        answer = self.ask(f"execute in minecraft:{world} run setblock {x} {y} {z} {block}", r"Changed the block|Could not set|<--\[HERE\]|not loaded|out of")
        return "Changed" in (answer or "")

    def ticks(self, count):
        """Lets game time pass, as fast as the machine can."""
        if self.old:
            time.sleep(count / 20 + 0.5)
            return
        self.ask(f"tick sprint {count}", r"Sprint completed", 120)

    def soon(self, condition, seconds=60):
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


def light(server, x, y, z, level):
    predicate = f"light:{level}" if server.old else LIT % level
    return server.passes(f"positioned {x} {y} {z} if predicate {predicate}")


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

    check("no bedrock under the world", "No blocks" in (s.ask("fill 0 -64 0 15 -60 15 minecraft:air replace minecraft:bedrock", r"No blocks|Successfully") or ""))
    filled = s.ask("fill 16 -400 16 31 -385 31 minecraft:smooth_stone replace #minecraft:base_stone_overworld", r"No blocks|Successfully") or ""
    count = re.search(r"filled (\d+)", filled)
    check("rock far below", count and int(count[1]) > 1500)

    for x, y, z in BUILDS:
        s.put(x, y, z, "minecraft:gold_block") or check(f"build at {y}", False)
    for x, y, z in BUILDS:
        check(f"block at {y}", s.block(x, y, z, "minecraft:gold_block"))
    check("build past the limit refused", not s.put(8, 1_000_000_100, 8, "minecraft:gold_block"))
    check("fill across the old ceiling", "64" in (s.ask("fill 0 310 0 0 373 0 minecraft:glass", r"filled|<--") or ""))

    s.put(4, 1000, 4, 'minecraft:chest{Items:[{Slot:0b,id:"minecraft:diamond",count:7,Count:7b}]}')
    check("chest keeps its items", "diamond" in (s.ask("data get block 4 1000 4 Items", r"block data|<--|not a block") or ""))

    s.put(10, 1000, 4, "minecraft:stone")
    s.put(11, 1000, 4, "minecraft:stone")
    s.put(10, 1001, 4, "minecraft:repeater[facing=west,delay=4]")
    s.put(11, 1001, 4, "minecraft:redstone_lamp")
    s.put(9, 1001, 4, "minecraft:redstone_block")
    s.ticks(20)
    check("repeater and lamp", s.block(11, 1001, 4, "minecraft:redstone_lamp[lit=true]"))

    for y in (319, 1007, -449):
        s.put(13, y - 1, 13, "minecraft:piston[facing=up]")
        s.ask(f"fill 13 {y} 13 13 {y + 2} 13 minecraft:air", r"filled|No blocks")
        s.put(13, y, 13, "minecraft:iron_block")
        s.put(12, y - 1, 13, "minecraft:redstone_block")
        s.ticks(10)
        check(f"piston through {y}", s.block(13, y + 1, 13, "minecraft:iron_block"))

    s.ask("fill 1 980 10 3 980 12 minecraft:stone", "filled")
    s.put(2, 1010, 11, "minecraft:water")
    s.ticks(300)
    check("water falls through cubes", s.block(2, 981, 11, "minecraft:water"))

    s.ask("fill 20 2000 20 30 2000 30 minecraft:stone", "filled")
    s.put(25, 1998, 25, "minecraft:torch") or s.put(25, 1998, 25, "minecraft:glowstone")
    s.put(25, 1996, 25, "minecraft:glowstone")
    s.ask("fill 2 -430 2 12 -420 12 minecraft:air", "filled")
    s.put(7, -425, 7, "minecraft:glowstone")
    s.ticks(20)
    lights(s, check)
    far_corner(s, check)

    s.say("execute positioned 8 0 8 positioned over motion_blocking run summon minecraft:marker ~ ~ ~ {Tags:[\"top\"]}")
    check("highest block found", "9.99999001E8d" in (s.ask("data get entity @e[tag=top,limit=1] Pos", r"entity data|No entity") or ""))
    s.say("kill @e[tag=top]")

    for world, y in (("the_nether", 3000), ("the_nether", -700), ("the_end", 3000), ("the_end", -700)):
        check(f"{world} at {y}", s.put(5, y, 5, "minecraft:gold_block", world) and s.block(5, y, 5, "minecraft:gold_block", world))
    check("nether ground goes down", not s.block(5, -300, 5, "minecraft:air", "the_nether") or not s.block(9, -310, 9, "minecraft:air", "the_nether"))
    check("nothing under the end", s.block(9, -300, 9, "minecraft:air", "the_end"))


def far_corner(s, check):
    x, z = EDGE
    s.ask(f"execute in minecraft:overworld run forceload add {x} {z} {x + 31} {z + 31}", r"force loaded|Marked|<--")
    s.ticks(60)
    for y in (200, 5000, 990_000_000, -990_000_000):
        s.ask(f"fill {x} {y} {z} {x + 12} {y} {z + 12} minecraft:stone", "filled")
        s.ask(f"fill {x} {y - 12} {z} {x + 12} {y - 1} {z + 12} minecraft:air", "filled|No blocks")
        check(f"far corner, build at {y}", s.put(x + 1, y + 1, z + 1, "minecraft:gold_block"))
        s.put(x + 6, y - 4, z + 6, "minecraft:glowstone")
    s.ask(f"summon minecraft:armor_stand {x + 3}.5 203 {z + 3}.5 {{Tags:[far]}}", "Summoned")
    s.put(x + 9, 5003, z + 9, "minecraft:water")
    for y in (200, 5000, 990_000_000, -990_000_000):
        check(f"far corner, light at {y}", s.soon(lambda: light(s, x + 6, y - 3, z + 6, 14) and light(s, x + 8, y - 4, z + 6, 13)))
    # Higher and lower, creatures wait for a player: play.py checks them.
    check("far corner, falls and stands", s.soon(lambda: s.passes(f"positioned {x + 3}.5 201 {z + 3}.5 if entity @e[tag=far,distance=..0.6]")))
    check("far corner, water runs", s.soon(lambda: s.block(x + 8, 5001, z + 9, "minecraft:water")))
    s.ask("kill @e[tag=far]", "Killed|No entity")


def far_corner_stays(s, check, when):
    x, z = EDGE
    for y in (200, 5000, 990_000_000, -990_000_000):
        check(f"{when}: far corner at {y}", s.block(x + 1, y + 1, z + 1, "minecraft:gold_block"))


def lights(s, check):
    check("full daylight above a roof", light(s, 25, 2001, 25, 15))
    check("lamp under a roof", light(s, 25, 1995, 25, 14))
    check("lamp far below", light(s, 7, -424, 7, 14) and light(s, 9, -425, 7, 13))
    check("dark far below", light(s, 12, -430, 2, 0) or light(s, 12, -430, 2, 1))


def still_there(s, check, when):
    for x, y, z in BUILDS:
        check(f"{when}: block at {y}", s.block(x, y, z, "minecraft:gold_block"))
    check(f"{when}: chest", "diamond" in (s.ask("data get block 4 1000 4 Items", r"block data|<--|not a block") or ""))
    check(f"{when}: lamp", s.block(11, 1001, 4, "minecraft:redstone_lamp[lit=true]"))
    check(f"{when}: nether", s.block(5, -700, 5, "minecraft:gold_block", "the_nether"))
    check(f"{when}: end", s.block(5, 3000, 5, "minecraft:gold_block", "the_end"))
    check(f"{when}: rock changed by hand", "No blocks" in (s.ask("fill 16 -400 16 31 -385 31 minecraft:smooth_stone replace #minecraft:base_stone_overworld", r"No blocks|Successfully") or ""))
    far_corner_stays(s, check, when)
    s.block(25, 2000, 25, "minecraft:stone"), s.block(25, 1996, 25, "minecraft:glowstone"), s.block(7, -425, 7, "minecraft:glowstone")
    s.ticks(5)
    lights(s, lambda name, ok: check(f"{when}: {name}", ok))


def test(cell, port):
    p, folder, done, bad = properties(cell), SERVERS / cell, [], []

    def check(name, ok):
        (done if ok else bad).append(name)

    command = install(p, folder)
    for leftover in ("world", "config", "mods", "logs", "crash-reports"):
        shutil.rmtree(folder / leftover, ignore_errors=True)
    (folder / "mods").mkdir()
    old = p["minecraft_version"] == "1.20.1"
    if old:
        write_light_pack(folder / "world")
    shutil.copy(next((ROOT / "build/jars").glob(f"{p['mod_id']}-{cell}-*.jar")), folder / "mods")
    if p["loader"] == "fabric":
        shutil.copy(next(FABRIC_API.glob(f"{p['fabric_version']}/*/fabric-api-{p['fabric_version']}.jar")), folder / "mods")
    (folder / "eula.txt").write_text("eula=true\n")
    (folder / "server.properties").write_text(
        f"online-mode=false\nserver-ip=127.0.0.1\nserver-port={port}\nlevel-seed=boundless\nview-distance=4\nsimulation-distance=4\n"
        "spawn-protection=0\nuse-native-transport=false\nmax-tick-time=-1\npause-when-empty-seconds=-1\n")
    subprocess.run([sys.executable, "-I", str(GUARD), "wait", "--ram-gb", "3"], stdout=subprocess.DEVNULL, check=True)
    lines = []
    for visit in (1, 2):
        wait_for_room(100)
        server = Server(command, folder, folder / f"visit{visit}.log", old)
        try:
            if not server.wait(r"Done \(", 300):
                bad.append(f"start {visit}: no Done line")
                break
            if visit == 1:
                first_visit(server, check)
                server.ticks(500)
                still_there(server, check, "after unloading")
            else:
                still_there(server, check, "after a restart")
        finally:
            server.stop()
            lines += server.lines
    bad += ["log: " + line.strip()[:220] for line in lines if re.search(r"/(ERROR|FATAL)\]|Exception|Mixin.*fail", line) and "No SystemInfoProvider" not in line][:6]
    if list(folder.glob("crash-reports/*")):
        bad.append("crash report")
    return done, bad


def run(numbered):
    index, cell = numbered
    started = time.time()
    try:
        done, bad = test(cell, FIRST_PORT + index)
    except Exception as error:
        done, bad = [], [repr(error)]
    print(f"{'FAIL' if bad else 'OK  '} {cell}: {len(done)}/{len(done) + len(bad)} in {time.time() - started:.0f} s", *(f"\n     - {name}" for name in bad), flush=True)
    return not bad


def main():
    arguments, jobs = sys.argv[1:], 1
    if arguments[:1] == ["-j"]:
        jobs, arguments = int(arguments[1]), arguments[2:]
    cells = arguments or sorted(f"{file.parts[-3]}-{file.parts[-2]}" for file in (ROOT / "versions").glob("*/*/gradle.properties"))
    with ThreadPoolExecutor(jobs) as pool:
        passed = list(pool.map(run, enumerate(cells)))
    print(f"{sum(passed)}/{len(passed)} cells")
    sys.exit(not all(passed))


if __name__ == "__main__":
    main()
