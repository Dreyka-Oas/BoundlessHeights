"""Plays a built jar in the real game through mcweb: builds a scene far above and below, closes, opens again, checks.

usage: client.py <cell> <folder for the pictures> [other mods...]      cell = loader-version, for example fabric-26.4.1
Leaves the game running, locked. Exit code 1 when a check or the log of the game fails.
"""
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from in_game.night import air_and_night
from in_game.scenes import AGAIN, BUILD, CHECKS, DEEP, FAR, SEAM
from lib.game import Game


if __name__ == "__main__":
    cell = sys.argv[1]
    game = Game(cell, pathlib.Path(sys.argv[2]), sys.argv[3:])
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
