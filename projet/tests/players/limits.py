"""Pushes a dedicated server past what it should meet: players who see less far than others, a cube with megabytes of
signs, a disk that refuses a cube, damaged files.

usage: limits.py      Fabric 1.21.1, with the simulated players of crowd.py
"""
import asyncio
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from lib.console import Report, Server
from lib.setup import prepare
from players.damage import copies, damage
from players.player import CELL, PORT
from players.watcher import Watcher, enter, until

WIDE, NARROW = 12, 3
HIGH, SIGNS, BLOCKED, CUT = 3000, 5000, 40000, 20000
# The most the game accepts in a message of a mod.
MOST = 1024 * 1024
LETTERS = 300


async def two_distances(s, check):
    """One player who sees far and one who does not, at the same time: the far one must get its far cubes."""
    far = (8 + 16 * (WIDE - 1), HIGH, 8)
    s.ask(f"forceload add {far[0]} 8", "force loaded|Marked")
    s.soon(lambda: s.put(far, "minecraft:gold_block"))
    wide, narrow = Watcher("Wide", WIDE), Watcher("Narrow", NARROW)
    for player in (narrow, wide):
        await enter(player)
        s.say(f"gamemode spectator {player.name}")
        s.say(f"tp {player.name} 8 {HIGH} 8")
    cube = (far[0] >> 4, HIGH >> 4, 0)
    check("a player who sees far gets far cubes beside one who does not", await until(lambda: cube in wide.cubes, 60))
    check("the other does not get them", cube not in narrow.cubes)
    return wide, narrow


async def many_signs(s, check, player):
    line = "'\"" + "w" * LETTERS + "\"'"
    s.ask(f"fill 0 {SIGNS - 1} 0 15 {SIGNS - 1} 15 minecraft:stone", "filled|<--")
    s.ask(f"fill 0 {SIGNS} 0 15 {SIGNS + 7} 15 minecraft:oak_sign{{front_text:{{messages:[{','.join([line] * 4)}]}}}}", "filled|<--")
    player.signs = player.largest = 0
    s.say(f"tp {player.name} 8 {SIGNS + 20} 8")
    check("each sign of a full cube arrives", await until(lambda: player.signs >= 2048, 60))
    await asyncio.sleep(2)
    print(f"     {player.signs} signs, largest message {player.largest / 1024:.0f} KB", flush=True)
    check("no message is too large for the game", 0 < player.largest <= MOST)
    check("the player is still there", player.inside.is_set())


def refused_by_the_disk(s, check, cubes):
    """A file where the folder should be: nothing can be written there. Once it is gone, the next save must do it."""
    folder = cubes / f"y.{BLOCKED >> 4 >> 2}"
    folder.parent.mkdir(parents=True, exist_ok=True)
    folder.write_text("")
    s.put((8, BLOCKED, 8), "minecraft:gold_block")
    s.ask("save-all flush", "Saved the game", 60)
    check("a cube that cannot be saved is said in the log", any("Could not save cube" in line for line in s.lines))
    folder.unlink()
    s.ask("save-all flush", "Saved the game", 60)
    check("it is saved the next time", folder.is_dir())


async def damaged_file(s, check):
    s.ask("forceload add 0 0", "force loaded|Marked")
    check("block of the cube saved late is there", s.soon(lambda: s.block((8, BLOCKED, 8), "minecraft:gold_block"), 30))
    check("a damaged cube is read as an empty one", s.block((0, SIGNS, 0), "minecraft:air"))
    check("the server is still up", s.process.poll() is None)
    player = Watcher("Wide", WIDE)
    await enter(player)
    s.say(f"gamemode spectator {player.name}")
    s.say(f"tp {player.name} 8 {SIGNS + 20} 8")
    await asyncio.sleep(5)
    check("a player near it stays", player.inside.is_set())
    check("the damage is said in the log", any("Could not read cube" in line for line in s.lines))
    check("a new block there is kept", s.put((1, SIGNS + 1, 1), "minecraft:gold_block") and s.block((1, SIGNS + 1, 1), "minecraft:gold_block"))
    s.ask("forceload add 48 0", "force loaded|Marked")
    check("a file cut short still takes new cubes", s.soon(lambda: s.put((56, CUT, 8), "minecraft:gold_block"), 30))
    s.ask("save-all flush", "Saved the game", 60)
    player.task.cancel()


def damage_all(cubes):
    """Damages cubes, a list of cubes and an index. Returns the bytes of each file as they were left."""
    signs, short = (next((cubes / f"y.{y >> 4 >> 2}").glob("*.mca")) for y in (SIGNS, CUT))
    lists = cubes / "columns" / "r.0.0.mca"
    assert damage(signs) and damage(lists), "nothing to damage"
    short.write_bytes(short.read_bytes()[:8192])
    return {file: file.read_bytes() for file in (signs, lists, short)}


async def quiet_visit(s):
    s.ask("forceload add 0 0", "force loaded|Marked")
    s.ticks(100)


async def first_visit(s, check, cubes):
    wide, narrow = await two_distances(s, check)
    await many_signs(s, check, wide)
    for player in (wide, narrow):
        player.task.cancel()
    s.ask("forceload add 0 0", "force loaded|Marked")
    s.ticks(20)
    s.put((8, CUT, 8), "minecraft:gold_block")
    refused_by_the_disk(s, check, cubes)


def visit(ready, name, play):
    command, folder, old = ready
    s = Server(command, folder, folder / f"{name}.log", old)
    try:
        assert s.wait(r"Done \(", 240), "the server did not start"
        asyncio.run(play(s))
    finally:
        s.stop()
    return s.lines


if __name__ == "__main__":
    ready = prepare(CELL, "limits")
    folder = ready[1]
    with open(folder / "server.properties", "a") as properties:
        properties.write(f"server-port={PORT + 1}\nview-distance={WIDE}\nallow-flight=true\n")
    check = Report(loud=True)
    cubes = folder / "world/boundlesscosmos"
    visit(ready, "first", lambda s: first_visit(s, check, cubes))
    damaged = damage_all(cubes)
    lines = visit(ready, "damaged", lambda s: damaged_file(s, check))
    for (file, before), kind in zip(damaged.items(), ("cubes", "list of cubes", "index")):
        check(f"damaged {kind}: written over since", file.read_bytes() != before)
        check(f"damaged {kind}: one copy with the original bytes", copies(file) == [before])
        check(f"damaged {kind}: the copy is said in the log", any("damaged" in line and f"{file.name}.damaged-1" in line and file.parent.name in line for line in lines))
    visit(ready, "again", quiet_visit)
    check("no other copy at the next start", all(len(copies(file)) == 1 for file in damaged))
    crashes = list(folder.glob("crash-reports/*"))
    check("no crash report", not crashes)
    print(f"{'FAIL' if check.bad else 'OK'}", *check.bad, sep="\n     ")
    sys.exit(bool(check.bad))
