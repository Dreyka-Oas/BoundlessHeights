"""Plays a built jar in the real game through mcweb: builds a scene far above and below, closes, opens again, checks.

usage: client.py <cell> <folder for the pictures> [other mods...]      cell = loader-version, for example fabric-26.4.1
Leaves the game running, locked. Exit code 1 when a check or the log of the game fails.
"""
import fcntl
import json
import pathlib
import re
import shutil
import subprocess
import sys
import tempfile
import time

from picture import brightness

ROOT = pathlib.Path(__file__).resolve().parents[2]
NOISE = re.compile(r"realms|credential|authlib|MinecraftClientHttp|profile|narrator|yggdrasil|session|Signature|telemetry|GL ERROR|@ Render|65547|user properties|verify authentication|wrapInCompletionException|key missing: DragonFight|SystemInfoProvider|update information|Expected (a com\.google\.gson\.JsonObject|BEGIN_OBJECT) but was|DnsContextFactory|implAddExportsOrOpens", re.I)
ALARM = re.compile(r"Missing metadata in pack mod:|Connected to a vanilla server|/ERROR\]|/FATAL\]|Exception|InvalidInjection|Mixin apply .*failed", re.I)
REFUSED = re.compile(r"CHAT\].*<--\s?\[")

BUILD = [
    "gamerule sendCommandFeedback true", "gamemode spectator @s",
    "tp @s 8 1006 -6 0 40",
    "fill 0 1000 0 16 1000 16 minecraft:stone", "setblock 8 1001 8 minecraft:torch",
    "setblock 4 1001 4 minecraft:chest{Items:[{Slot:0b,id:\"minecraft:diamond\",count:7,Count:7b}]}",
    "setblock 12 1001 4 minecraft:emerald_block", "setblock 12 1001 12 minecraft:water",
    "fill 4 1004 10 10 1004 14 minecraft:oak_planks",
]
DEEP = ["tp @s 8 -296 -3 0 25", "fill 0 -300 -6 16 -290 10 minecraft:air", "setblock 8 -299 4 minecraft:glowstone",
        "setblock 5 -299 4 minecraft:gold_block"]
SEAM = ["tp @s 8 326 -10 0 35", "fill 0 316 0 6 316 12 minecraft:bricks", "fill 8 322 0 14 322 12 minecraft:gold_block",
        "fill 16 310 6 16 332 6 minecraft:glass"]
FAR = ["tp @s 8 60006 -6 0 40", "fill 0 60000 0 16 60000 16 minecraft:quartz_block", "setblock 8 60001 8 minecraft:lantern"]
AGAIN = {
    "high": "tp @s 8 1006 -6 0 40", "deep": "tp @s 8 -296 -3 0 25",
    "seam": "tp @s 8 326 -10 0 35", "far": "tp @s 8 60006 -6 0 40",
}
CHECKS = {
    "high": ["if block 4 1001 4 minecraft:chest{Items:[{Slot:0b,id:\"minecraft:diamond\"}]}", "if block 12 1001 4 minecraft:emerald_block",
             "if block 8 1000 8 minecraft:stone"],
    "deep": ["if block 5 -299 4 minecraft:gold_block", "unless block 20 -280 20 minecraft:bedrock"],
    "seam": ["if block 10 322 5 minecraft:gold_block", "if block 3 316 3 minecraft:bricks"],
    "far": ["if block 3 60000 3 minecraft:quartz_block"],
}
SPAWNER_SECONDS = 40  # a busy machine runs the ticks of the spawner far slower than usual
# A dark stone room around a spawner, once near the ground and once above the air.
ROOMS = [(kind, x, y) for x, kind in ((100, "husk"), (116, "creeper")) for y in (90, 1100)]


def mcweb(*arguments, check=True):
    for attempt in range(30):
        try:
            run = subprocess.run(["mcweb", *map(str, arguments)], capture_output=True, text=True)
            break
        except BlockingIOError:  # no room for one more program right now
            time.sleep(2)
    else:
        raise SystemExit("mcweb: no room to start it for a minute")
    if check and run.returncode:
        raise RuntimeError(f"mcweb {arguments[0]}: {(run.stdout + run.stderr)[-600:]}")
    return run.stdout


def wait_for_room(threads, seconds=900):
    """The box allows a fixed number of threads for everyone; going past it makes every program fail, not only ours."""
    group = pathlib.Path("/sys/fs/cgroup")
    most = (group / "pids.max").read_text().strip() if (group / "pids.max").exists() else "max"
    end = time.time() + seconds
    while most != "max" and int(most) - int((group / "pids.current").read_text()) < threads:
        if time.time() > end:
            sys.exit(f"no room for {threads} more threads in the box")
        time.sleep(3)


class Game:
    def __init__(self, cell, others, jars="build/jars"):
        self.loader, self.version = cell.split("-", 1)
        jar = next((ROOT / jars).glob(f"boundlesscosmos-{cell}-*.jar"))
        self.mods = [str(jar), *others]
        self.failed = []

    def start(self, *options):
        wait_for_room(170)
        out = mcweb("play", self.version, self.loader, *self.mods, "--lock", "--chunks", 8, "--world", "normal", *options)
        print(out.strip().splitlines()[-1], flush=True)
        self.log = pathlib.Path(json.loads(mcweb("status"))["log"])
        # The first frames are slow: keys typed then may open another screen, closed before the next try.
        for _ in range(20):
            if self.answered("{}", 3):
                return
            mcweb("key", "Escape")
        sys.exit("the game never answered")

    def text(self):
        return self.log.read_text(errors="replace")

    def say(self, *commands):
        """Keys repeat or get lost when the machine is busy: a batch with a command the game did not understand is typed again."""
        for _ in range(3):
            mark = len(self.text())
            self.type(*commands)
            heard = self.answered("{}", 20)
            if heard and not REFUSED.search(self.text()[mark:]):
                return
            if not heard:
                mcweb("key", "Escape")

    def type(self, *commands):
        for command in commands:
            mcweb("key", "KeyT")
            time.sleep(0.35)
            mcweb("type", "/" + command)
            time.sleep(0.1)
            mcweb("key", "Enter")
            time.sleep(0.15)

    def answered(self, command, seconds):
        """Runs "say" through a command; true once the server has answered, so everything typed before it is done."""
        mark = f"mark-{time.monotonic_ns()}"
        self.type(command.replace("{}", f"say {mark}"))
        limit = time.monotonic() + seconds
        while time.monotonic() < limit:
            if re.search(rf"\] {mark}", self.text()):
                return True
            time.sleep(0.1)
        return False

    def folder(self):
        """Where the running game keeps its settings and worlds."""
        slot = re.search(r"slot(\d+)", json.loads(mcweb("status"))["log"])
        markers = (pathlib.Path.home() / ".local/share/mcweb/instances").glob("*/.mcweb-slot")
        return next(marker.parent for marker in markers if marker.read_text() == (slot[1] if slot else "0"))

    def world(self):
        return max((self.folder() / "saves").glob("*/session.lock"), key=lambda file: file.stat().st_mtime).parent

    def reopen(self):
        """Stops the closed game and opens the same world again, even when another session took the folder it was in."""
        with tempfile.TemporaryDirectory(prefix="boundlesscosmos-") as aside:
            first, name = self.folder(), self.world().name
            kept = shutil.copytree(self.world(), pathlib.Path(aside) / name)
            mcweb("stop")
            for _ in range(5):
                self.start()
                now = self.folder()
                if now == first:
                    return
                mcweb("stop")
                shutil.rmtree(now / "saves" / name, ignore_errors=True)
                shutil.copytree(kept, now / "saves" / name)
                first = now
        sys.exit("the folder of the game kept changing")

    def is_closed(self):
        """The game holds a lock on the world until everything is saved; the last line of its log depends on the version."""
        with open(self.world() / "session.lock", "r+b") as lock:
            try:
                fcntl.lockf(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
            except OSError:
                return False
        return True

    def closes(self, mark):
        """Waits for the world to be saved: 20 seconds to begin, 100 more once it has begun."""
        stopping, limit = False, time.monotonic() + 20
        while time.monotonic() < limit:
            if "Stopping server" in self.text()[mark:]:
                if self.is_closed():
                    return True
                if not stopping:
                    stopping, limit = True, time.monotonic() + 100
            time.sleep(0.2)
        return False

    def leave(self):
        """Save and quit, at the end of the pause menu: closing the game from outside would lose the last scene."""
        mark = len(self.text())
        for tabs in (2, 1, 2, 1):  # the OAS button may come after it; a wrong screen is left by the next Escape
            mcweb("key", "Escape")
            time.sleep(1)
            for _ in range(tabs):
                mcweb("key", "ShiftLeft", "Tab")
            mcweb("key", "Enter")
            if self.closes(mark):
                return
        mcweb("shot", PICTURES / "leave.png")
        print("FAIL leave: the world was not closed", flush=True)
        print(*self.text()[-3000:].splitlines(), sep="\nLOG  ", flush=True)
        self.failed.append("leave")

    def view(self, name, *commands):
        for command in commands:
            self.say(command)
            if command.startswith("tp "):
                time.sleep(3)  # nothing is placed in a cube that is not loaded yet
        if not self.answered("{}", 30):
            print(f"FAIL {name}: no answer", flush=True)
            self.failed.append(name)
        time.sleep(1.5)
        mcweb("shot", PICTURES / f"{name}.png")

    def check(self, name, condition):
        kept = any(self.answered(f"execute {condition} run {{}}", 3) for _ in range(3))
        print(f"{'OK  ' if kept else 'FAIL'} {name}: {condition}", flush=True)
        if not kept:
            self.failed.append(condition)

    def alarms(self):
        lines = [line for line in self.text().splitlines() if ALARM.search(line) and not NOISE.search(line)]
        for line in lines[:8]:
            print("LOG ", line[:260], flush=True)
        if lines:
            self.failed.append("log")


def air_and_night(game):
    """Above the air it is night and only creatures without lungs come out of a spawner; near the ground nothing changes."""
    from settings import DEFAULTS  # a test stopped half way leaves its own settings in the game folder
    file = game.folder() / "config/oas/boundlesscosmos/boundlesscosmos.json"
    file.write_text(json.dumps(DEFAULTS))
    time.sleep(3)
    game.say("difficulty normal", "time set noon", "gamemode creative @s")
    older = tuple(map(int, game.version.split("."))) < (1, 21, 9)
    game.say("gamerule doMobSpawning true" if older else "gamerule spawn_mobs true")
    for kind, x, y in ROOMS:
        game.say(f"tp @s {x} {y + 12} 100", f"fill {x - 4} {y} 96 {x + 4} {y + 5} 104 minecraft:stone hollow",
                 f"setblock {x} {y + 1} 100 minecraft:spawner{{SpawnData:{{entity:{{id:\"minecraft:{kind}\"}}}},"
                 "Delay:20,MinSpawnDelay:20,MaxSpawnDelay:40,SpawnCount:4,SpawnRange:4,MaxNearbyEntities:6,RequiredPlayerRange:40} replace")
        time.sleep(SPAWNER_SECONDS)
        near = f"entity @e[type={kind},x={x},y={y + 2},z=100,distance=..8]"
        absent = kind == "creeper" and y > 1000
        game.check(f"{'no ' if absent else ''}{kind} at {y}", f"{'unless' if absent else 'if'} {near}")
        game.say(f"fill {x - 4} {y} 96 {x + 4} {y + 5} 104 minecraft:air", f"kill @e[type={kind}]")
    game.say("gamemode spectator @s", "difficulty peaceful")
    for name, height, right in (("night", 1020, lambda light: light < 30), ("day", 150, lambda light: light > 100)):
        for _ in range(3):  # a key lost on a busy machine leaves the player where they were
            game.view(name, f"tp @s 8 {height} -30 0 -10")
            light = brightness(PICTURES / f"{name}.png")
            if right(light):
                break
        print("OK  " if right(light) else "FAIL", f"{name} sky: brightness {light:.0f}", flush=True)
        right(light) or game.failed.append(f"{name} sky")


if __name__ == "__main__":
    cell, PICTURES = sys.argv[1], pathlib.Path(sys.argv[2])
    PICTURES.mkdir(parents=True, exist_ok=True)
    game = Game(cell, sys.argv[3:])
    game.start("--new")
    game.view("high", *BUILD)
    game.view("deep", *DEEP)
    game.view("seam", *SEAM)
    game.view("far", *FAR)
    air_and_night(game)
    game.alarms()
    game.leave()
    game.reopen()
    game.say("gamemode spectator @s")
    for name, place in AGAIN.items():
        game.view(f"{name}-again", place)
        for condition in CHECKS[name]:
            game.check(name, condition)
    game.alarms()
    print(f"{'FAIL' if game.failed else 'OK'}   {cell}: {', '.join(game.failed) or 'all'}")
    sys.exit(bool(game.failed))
