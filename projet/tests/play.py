"""Plays survival scenes far above and below through mcweb: plants, monsters, falls, the void, breaking and placing.

usage: play.py [--only <scene>,<scene>...] <cell> <folder for the pictures> [other mods...]      cell = loader-version, for example fabric-26.4.1
Leaves the game running, locked. Exit code 1 when a check or the log of the game fails.
"""
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from in_game.distances import distances
from in_game.hands import edge, hands, liquids
from in_game.sky import astres, planets
from in_game.stage import Play, set_settings
from in_game.survival import falls, monsters, plants
from lib.launch import mcweb


if __name__ == "__main__":
    scenes = {scene.__name__: scene for scene in (plants, monsters, falls, hands, liquids, edge, planets, astres, distances)}
    if sys.argv[1] == "--only":
        scenes = {name: scenes[name] for name in sys.argv[2].split(",")}
        del sys.argv[1:3]
    far = scenes.pop("edge", None)
    game = Play(sys.argv[1], pathlib.Path(sys.argv[2]), sys.argv[3:], "build/example" if "planets" in scenes else "build/jars")
    game.start("--new", "--ram", 2, "--cores", 2)  # many cubes: 1 GB and one core freeze for seconds
    for scene in scenes.values():
        scene(game)
    if far:
        set_settings(game, homeWidth=0, air=False)  # its creatures stand above airTop
        game.alarms()
        game.leave()
        mcweb("stop")
        game.start("--new", "--ram", 2, "--cores", 2)  # many cubes: 1 GB and one core freeze for seconds
        far(game)
        set_settings(game)
    game.alarms()
    print(f"{'FAIL' if game.failed else 'OK'}   {sys.argv[1]}: {', '.join(game.failed) or 'all'}")
    sys.exit(bool(game.failed))
