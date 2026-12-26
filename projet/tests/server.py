"""Starts built jars on real dedicated servers and checks the mod through the console.

usage: server.py [--planets] [cell...]      cell = loader-version, for example fabric-26.4.1; none = all
--planets: checks the edge of the world's own planet and the planets of other mods, with the jars of build/example
(made by ./gradlew build -Pexample), instead of everything else in an endless world.
"""
import pathlib
import sys
import time

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from lib.cells import all_cells
from lib.console import Report, Server, alarms
from lib.launch import wait_for_room
from lib.setup import planet_files, prepare, settings_file
from on_server.air import NEAR_PLAYERS_ONLY
from on_server.builds import first_visit, still_there
from on_server.plain import free_land, without_the_mod
from on_server.planets import old_world, planets_first_visit, planets_stay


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
    command, folder, old = prepare(cell, jars="build/example" if planets else "build/jars")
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
