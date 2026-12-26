"""Fills a dedicated server with simulated players and measures what each one costs.

usage: crowd.py [--without] [players...]      default: 1 10 50 100; --without plays the same server without the mod
The players are real connections that speak the protocol of Minecraft 1.21.1 (offline, this machine only). They walk all
the time, build, die, change dimension, leave and come back. Each step prints the time per tick, the memory of the
server and what one player receives, then checks that each player got its own cubes and nobody else's.
"""
import asyncio
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from lib.console import Server, alarms
from lib.setup import prepare
from players.gang import Crowd
from players.player import CELL, PORT

MEMORY = "4G"


async def visit(game, pid, modded, counts):
    crowd = Crowd(game, pid, modded)
    for count in counts:
        if await crowd.step(count) > 50:
            print(f"     over 50 ms per tick with {count} players: stopped there", flush=True)
            break
    for player in crowd.players:
        player.task.cancel()
    return crowd.bad


if __name__ == "__main__":
    modded = "--without" not in sys.argv
    counts = [int(word) for word in sys.argv[1:] if word.isdigit()] or [1, 10, 50, 100]
    command, folder, old = prepare(CELL, "crowd")
    if not modded:
        for jar in (folder / "mods").glob("boundlesscosmos-*.jar"):
            jar.unlink()
    with open(folder / "server.properties", "a") as properties:
        properties.write(f"server-port={PORT}\nmax-players=200\nallow-flight=true\nspawn-monsters=true\n")
    command = [f"-Xmx{MEMORY}" if word.startswith("-Xmx") else word for word in command]
    game = Server(command, folder, folder / "crowd.log", old)
    try:
        assert game.wait(r"Done \(", 240), "the server did not start"
        bad = asyncio.run(visit(game, game.process.pid, modded, counts))
    finally:
        game.stop()
    bad += alarms(game.lines)
    print(f"{'FAIL' if bad else 'OK'}", *bad[:8], sep="\n     ")
    sys.exit(bool(bad))
