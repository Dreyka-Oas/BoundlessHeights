"""Plays on a dedicated server through mcweb: two players, then a player without the mod, then a server without it.

usage: together.py <cell> <folder for the pictures>      cell = loader-version, for example fabric-26.4.1
Exit code 1 when a check or a log fails. Needs room for two games and a server; stops all three.
"""
import json
import os
import pathlib
import re
import subprocess
import sys
import time

import server
from client import ALARM, NOISE, ROOT, wait_for_room
from picture import brightness

MCWEB = pathlib.Path.home() / "projets/oas/outils/mcweb"
# mcweb gives every game the same player name: the second one is renamed before it starts.
RENAMED = "import sys; sys.path.insert(0, sys.argv.pop(1)); import launcher; launcher.PLAYER = sys.argv.pop(1); import mcweb; sys.argv[0] = 'mcweb'; mcweb.main()"
TOP = 6000


class Player:
    def __init__(self, name, slot, pictures):
        self.name, self.slot, self.pictures = name, str(slot), pictures

    def mcweb(self, *arguments):
        return subprocess.run([sys.executable, "-c", RENAMED, str(MCWEB), self.name, *map(str, arguments)],
                              env=os.environ | {"MCWEB_SLOT": self.slot}, capture_output=True, text=True)

    def join(self, cell, mods, seconds=240):
        wait_for_room(170)
        loader, version = cell.split("-", 1)
        run = self.mcweb("play", version, loader, *mods, "--lock", "--chunks", 8, "--join", f"127.0.0.1:{server.port(cell)}", "--wait", seconds)
        if run.returncode or "still starting" in run.stdout:
            print(f"{self.name}:", (run.stdout + run.stderr).strip()[-500:], flush=True)

    def shot(self, name):
        self.mcweb("shot", self.pictures / f"{name}-{self.name}.png")

    def alarms(self):
        log = pathlib.Path(json.loads(self.mcweb("status").stdout)["log"])
        return [f"{self.name}: {line[:220]}" for line in log.read_text(errors="replace").splitlines() if ALARM.search(line) and not NOISE.search(line)][:5]


def start(cell, name, with_mod=True):
    command, folder, old = server.prepare(cell, False)
    if not with_mod:
        for jar in (folder / "mods").glob("boundlesscosmos-*.jar"):
            jar.unlink()
    running = server.Server(command, folder, folder / f"{name}.log", old)
    if not running.wait(r"Done \(", 300):
        running.stop()
        sys.exit(f"{name}: the server does not start")
    return running, folder


def without_hang_ups(lines, playing):
    """A game stopped by the test resets its connection: only that is left out, and only once the games are stopped."""
    return lines[:playing] + [line for line in lines[playing:] if not re.search(r"Exception caught in connection|SocketException: Connection reset", line)]


def two_players(cell, players, jar, check):
    s, folder = start(cell, "together")
    first, second = players
    try:
        for player in players:
            player.join(cell, [jar])
            check(f"{player.name} is in", s.soon(lambda: s.passes(f"if entity {player.name}")))
        s.ask(f"fill 0 {TOP} 0 16 {TOP} 16 minecraft:quartz_block", "filled|<--|not loaded")
        for player, place in (first, f"4 {TOP + 1} 2 0 20"), (second, f"12 {TOP + 1} 2 0 20"):
            s.ask(f"gamemode creative {player.name}", "game mode|<--")
            s.ask(f"tp {player.name} {place}", "Teleported|<--")
        check("both stand far above", s.soon(lambda: all(s.passes(f"if entity @a[name={p.name},x=0,y={TOP},z=0,dx=16,dy=4,dz=16]") for p in players)))
        check("platform", s.soon(lambda: s.put(8, TOP + 1, 9, "minecraft:gold_block")))
        s.ask(f"fill 0 {TOP} 0 16 {TOP} 16 minecraft:quartz_block", "filled|No blocks")
        s.ask(f"fill 4 {TOP + 1} 12 12 {TOP + 3} 12 minecraft:emerald_block", "filled")
        s.ticks(40)
        time.sleep(3)
        [player.shot("1-both-above") for player in players]
        many_signs(s, players, check)
        # The second one leaves; what changes meanwhile must be there on the way back.
        s.ask(f"tp {second.name} 8 -600 8", "Teleported")
        s.soon(lambda: s.put(8, -602, 8, "minecraft:glowstone"))
        s.ticks(300)
        s.ask(f"fill 4 {TOP + 1} 12 12 {TOP + 3} 12 minecraft:redstone_block", "filled")
        s.put(8, TOP + 1, 9, "minecraft:glowstone")
        time.sleep(2)
        first.shot("2-changed"), second.shot("2-far-below")
        s.ask(f"tp {second.name} 12 {TOP + 1} 2 0 20", "Teleported")
        time.sleep(4)
        second.shot("3-back")
        widths(s, folder, first, check)
        for player in players:
            for line in player.alarms():
                check(line, False)
    finally:
        playing = len(s.lines)
        [player.mcweb("stop") for player in players]
        s.stop()
    for line in server.alarms(without_hang_ups(s.lines, playing)):
        check(line, False)


def many_signs(s, players, check):
    """A cube with megabytes of text: a message over 1 MB would throw out whoever comes near it."""
    line = "'\"" + "w" * 300 + "\"'"
    mark = len(s.lines)
    s.ask("forceload add 160 0", "force loaded|Marked")
    s.ask(f"fill 160 {TOP - 1} 0 175 {TOP - 1} 15 minecraft:sea_lantern", "filled|<--|not loaded")
    s.ask(f"fill 160 {TOP + 8} 0 175 {TOP + 8} 15 minecraft:glass", "filled|<--|not loaded")
    answer = s.ask(f"fill 160 {TOP} 0 175 {TOP + 7} 15 minecraft:oak_sign{{front_text:{{messages:[{','.join([line] * 4)}]}}}}", "filled|<--|not loaded")
    check("a cube full of long signs", "2048" in (answer or ""))
    s.ask(f"tp {players[0].name} 168 {TOP + 9} 8 0 90", "Teleported")
    seen, end = False, time.time() + 120
    while not seen and time.time() < end:
        time.sleep(4)
        players[0].shot("1-signs")
        light = brightness(players[0].pictures / f"1-signs-{players[0].name}.png")
        seen = light > 60
    check(f"the signs are on the screen (brightness {light:.0f})", seen)
    s.ticks(20)
    check("they throw nobody out", s.passes(f"if entity {players[0].name}") and not re.search(r"lost connection", "".join(s.lines[mark:])))
    s.ask(f"tp {players[0].name} 4 {TOP + 1} 2 0 20", "Teleported")


def widths(s, folder, player, check):
    """The width in the settings wins over server.properties (4 chunks), both ways, while the server runs."""
    s.ask(f"tp {player.name} 9000 200 9000", "Teleported")
    near, far = "if loaded 9000 200 9032", "if loaded 9000 200 9136"
    check("width of the server by default", s.soon(lambda: s.passes(near)) and not s.passes(far))
    file = server.settings_file(folder)
    values = file.read_text()
    for width, name, wanted in (10, "wider", True), (2, "narrower", False):
        file.write_text(re.sub(r'"viewWidth": *\d+', f'"viewWidth": {width}', values))
        start_time = time.time()
        check(f"{name} from the settings", s.soon(lambda: s.passes(far) == wanted))
        print(f"     {name}: {time.time() - start_time:.0f} s", flush=True)


def without_mod_is_refused(cell, player, check):
    s, _ = start(cell, "refused")
    try:
        for name, kind in ("plain", "vanilla"), ("loader-only", cell.split("-", 1)[0]):
            mark = len(s.lines)
            wait_for_room(170)
            run = player.mcweb("play", cell.split("-", 1)[1], kind, "--lock", "--join", f"127.0.0.1:{server.port(cell)}", "--wait", 60)
            player.shot(f"4-refused-{name}")
            text = "".join(s.lines[mark:])
            refused = re.search(r"lost connection|[Dd]isconnect", text) and "joined the game" not in text
            check(f"{name} game turned away", refused)
            if not refused:
                print((run.stdout + run.stderr).strip()[-500:], flush=True)
            player.mcweb("stop")
    finally:
        player.mcweb("stop")
        s.stop()


def server_without_mod(cell, player, jar, check):
    s, _ = start(cell, "plain-server", with_mod=False)
    try:
        player.join(cell, [jar])
        check("game with the mod joins a server without it", s.soon(lambda: s.passes(f"if entity {player.name}")))
        s.ask(f"gamemode creative {player.name}", "game mode")
        s.ask(f"tp {player.name} 8 200 0 0 20", "Teleported")
        s.ticks(40)
        s.ask("fill 0 199 0 16 199 16 minecraft:quartz_block", "filled")
        s.put(8, 200, 8, "minecraft:gold_block")
        time.sleep(3)
        player.shot("5-plain-server")
        s.ticks(100)
        check("and stays there", s.passes(f"if entity {player.name}"))
        for line in player.alarms():
            if "vanilla server" not in line:
                check(line, False)
    finally:
        player.mcweb("stop")
        s.stop()


if __name__ == "__main__":
    cell, pictures = sys.argv[1], pathlib.Path(sys.argv[2])
    pictures.mkdir(parents=True, exist_ok=True)
    jar = next((ROOT / "build/jars").glob(f"boundlesscosmos-{cell}-*.jar"))
    slot = int(os.environ.get("MCWEB_SLOT", 61))
    players = [Player("Testeur", slot, pictures), Player("Invite", slot + 1, pictures)]
    bad = []

    def check(name, ok):
        print("OK  " if ok else "FAIL", name, flush=True)
        ok or bad.append(name)

    two_players(cell, players, jar, check)
    without_mod_is_refused(cell, players[0], check)
    server_without_mod(cell, players[0], jar, check)
    sys.exit(bool(bad))
