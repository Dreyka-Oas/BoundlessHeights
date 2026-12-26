"""Plays on a dedicated server through mcweb: two players, then a player without the mod, then a server without it.

usage: together.py <cell> <folder for the pictures>      cell = loader-version, for example fabric-26.4.1
Exit code 1 when a check or a log fails. Needs room for two games and a server; stops all three.
"""
import os
import pathlib
import re
import sys
import time

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from in_game.guest import Guest
from lib.cells import ROOT
from lib.console import Report, alarms
from lib.picture import brightness
from on_server.guests import server_without_mod, start, widths, without_mod_is_refused

TOP = 6000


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
        check("platform", s.soon(lambda: s.put((8, TOP + 1, 9), "minecraft:gold_block")))
        s.ask(f"fill 0 {TOP} 0 16 {TOP} 16 minecraft:quartz_block", "filled|No blocks")
        s.ask(f"fill 4 {TOP + 1} 12 12 {TOP + 3} 12 minecraft:emerald_block", "filled")
        s.ticks(40)
        time.sleep(3)
        [player.shot("1-both-above") for player in players]
        many_signs(s, players, check)
        away_and_back(s, first, second)
        widths(s, folder, first, check)
        for player in players:
            for line in player.alarms():
                check(line, False)
    finally:
        playing = len(s.lines)
        [player.mcweb("stop") for player in players]
        s.stop()
    for line in alarms(without_hang_ups(s.lines, playing)):
        check(line, False)


def away_and_back(s, first, second):
    """The second one leaves; what changes meanwhile must be there on the way back."""
    s.ask(f"tp {second.name} 8 -600 8", "Teleported")
    s.soon(lambda: s.put((8, -602, 8), "minecraft:glowstone"))
    s.ticks(300)
    s.ask(f"fill 4 {TOP + 1} 12 12 {TOP + 3} 12 minecraft:redstone_block", "filled")
    s.put((8, TOP + 1, 9), "minecraft:glowstone")
    time.sleep(2)
    first.shot("2-changed"), second.shot("2-far-below")
    s.ask(f"tp {second.name} 12 {TOP + 1} 2 0 20", "Teleported")
    time.sleep(4)
    second.shot("3-back")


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


if __name__ == "__main__":
    cell, pictures = sys.argv[1], pathlib.Path(sys.argv[2])
    pictures.mkdir(parents=True, exist_ok=True)
    jar = next((ROOT / "build/jars").glob(f"boundlesscosmos-{cell}-*.jar"))
    slot = int(os.environ.get("MCWEB_SLOT", 61))
    players = [Guest("Testeur", slot, pictures), Guest("Invite", slot + 1, pictures)]
    check = Report(loud=True)
    two_players(cell, players, jar, check)
    without_mod_is_refused(cell, players[0], check)
    server_without_mod(cell, players[0], jar, check)
    sys.exit(bool(check.bad))
