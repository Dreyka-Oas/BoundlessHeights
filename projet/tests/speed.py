"""Measures what the mod costs, next to the same game without it.

usage: speed.py <cell> <folder for the pictures> [--without]      cell = loader-version, 1.21.1 or later ("tick query")
CORES=<list> keeps the same cores each time, to compare two jars.
Prints the time to enter the world, then the time per tick of the server: at rest, going up and down, at rest far above.
"""
import os
import re
import sys
import time
import pathlib

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import client
from client import Game


class Speed(Game):
    def ticks(self, name):
        """The game answers with the average and the slowest of its last 100 ticks."""
        mark = len(self.text())
        self.say("tick query")
        self.answered("{}", 20)
        said = " ".join(re.findall(r"CHAT\] (.*(?:ms|P50).*)", self.text()[mark:]))
        print(f"{name}: {said}", flush=True)

    def rest(self, name, place, seconds=25):
        self.say(f"tp @s {place}")
        time.sleep(seconds)
        self.ticks(name)


if __name__ == "__main__":
    without = "--without" in sys.argv
    cell, client.PICTURES = sys.argv[1], pathlib.Path(sys.argv[2])
    client.PICTURES.mkdir(parents=True, exist_ok=True)
    game = Speed(cell, [])
    if without:
        game.mods = ["fabric-api"] if cell.startswith("fabric") else []
    began = time.monotonic()
    game.start("--new", *(["--on", os.environ["CORES"]] if "CORES" in os.environ else []))
    print(f"first answer after {time.monotonic() - began:.0f} s", flush=True)
    game.say("gamemode spectator @s")
    game.rest("at rest, normal height", "0 150 0", 40)
    if not without:
        game.rest("at rest, 5000", "0 5000 0")
        game.rest("at rest, -700", "0 -700 0")
        for step in range(40):
            game.say(f"tp @s 0 {-700 - 60 * step} 0")
        game.ticks("going down through new ground")
    for step in range(20):
        game.say(f"tp @s {60 * step} 150 0")
    game.ticks("going sideways over new ground")
    game.alarms()
