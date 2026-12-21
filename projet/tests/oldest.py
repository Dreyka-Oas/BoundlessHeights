"""Starts the Fabric jars with the oldest loader they claim to accept, then without Fabric API. usage: oldest.py [cell...]"""
import sys

import server

SERVERS = server.SERVERS.parent / "oldest"
properties = server.properties


def on_oldest_loader(cell):
    p = properties(cell)
    return p | {"loader_version": p["loader_minimum"]}


def start(command, folder, old, pattern, log):
    server.wait_for_room(250)
    game = server.Server(command, folder, folder / log, old)
    try:
        return game.wait(pattern, 300), game.lines
    finally:
        game.stop()


def faults(cell):
    command, folder, old = server.prepare(cell, False)
    found, lines = start(command, folder, old, r"Done \(", "oldest.log")
    bad = server.alarms(lines) if found else ["does not start on the oldest loader", *(line.strip()[:250] for line in lines if "Caused by" in line)]
    next((folder / "mods").glob("fabric-api-*.jar")).unlink()
    # The loader must name what is missing; a crash would tell the player nothing.
    if not start(command, folder, old, r"boundlessheights.*fabric-api|fabric-api.*missing", "no-api.log")[0]:
        bad.append("Fabric API is missing and nothing says it")
    return bad


def main():
    server.SERVERS, server.properties = SERVERS, on_oldest_loader
    cells = sys.argv[1:] or [cell for cell in server.all_cells() if cell.startswith("fabric-")]
    wrong = 0
    for cell in cells:
        bad = faults(cell)
        wrong += bool(bad)
        print("FAIL" if bad else "OK  ", cell, *(f"\n     - {line}" for line in bad), flush=True)
    print(f"{len(cells) - wrong}/{len(cells)} cells")
    sys.exit(bool(wrong))


if __name__ == "__main__":
    main()
