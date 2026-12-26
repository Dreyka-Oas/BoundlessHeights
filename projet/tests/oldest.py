"""Starts the Fabric jars with the oldest loader they claim to accept, then without Fabric API. usage: oldest.py [cell...]"""
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from lib.cells import all_cells, properties
from lib.console import Server, alarms
from lib.launch import wait_for_room
from lib.setup import prepare


def start(ready, pattern, log):
    command, folder, old = ready
    wait_for_room(250)
    game = Server(command, folder, folder / log, old)
    try:
        return game.wait(pattern, 300), game.lines
    finally:
        game.stop()


def faults(cell):
    p = properties(cell)
    ready = prepare(cell, "oldest", p=p | {"loader_version": p["loader_minimum"]})
    found, lines = start(ready, r"Done \(", "oldest.log")
    bad = alarms(lines) if found else ["does not start on the oldest loader", *(line.strip()[:250] for line in lines if "Caused by" in line)]
    next((ready[1] / "mods").glob("fabric-api-*.jar")).unlink()
    # The loader must name what is missing; a crash would tell the player nothing.
    if not start(ready, r"boundlesscosmos.*fabric-api|fabric-api.*missing", "no-api.log")[0]:
        bad.append("Fabric API is missing and nothing says it")
    return bad


def main():
    cells = sys.argv[1:] or [cell for cell in all_cells() if cell.startswith("fabric-")]
    wrong = 0
    for cell in cells:
        bad = faults(cell)
        wrong += bool(bad)
        print("FAIL" if bad else "OK  ", cell, *(f"\n     - {line}" for line in bad), flush=True)
    print(f"{len(cells) - wrong}/{len(cells)} cells")
    sys.exit(bool(wrong))


if __name__ == "__main__":
    main()
