"""The night above the air, and who comes out of a spawner there."""
import time

from in_game.stage import set_settings
from lib.picture import brightness

SPAWNER_SECONDS = 40  # a busy machine runs the ticks of the spawner far slower than usual
# A dark stone room around a spawner, once near the ground and once above the air.
ROOMS = [(kind, x, y) for x, kind in ((100, "husk"), (116, "creeper")) for y in (90, 1100)]


def air_and_night(game):
    """Above the air it is night and only creatures without lungs come out of a spawner; near the ground nothing changes."""
    set_settings(game)  # a test stopped half way leaves its own settings in the game folder
    game.say("difficulty normal", "time set noon", "gamemode creative @s")
    older = tuple(map(int, game.version.split("."))) < (1, 21, 9)
    game.say("gamerule doMobSpawning true" if older else "gamerule spawn_mobs true")
    for kind, x, y in ROOMS:
        game.say(f"tp @s {x} {y + 12} 100", f"fill {x - 4} {y} 96 {x + 4} {y + 5} 104 minecraft:stone hollow",
                 f"setblock {x} {y + 1} 100 minecraft:spawner{{SpawnData:{{entity:{{id:\"minecraft:{kind}\"}}}},"
                 "Delay:20,MinSpawnDelay:20,MaxSpawnDelay:40,SpawnCount:4,SpawnRange:4,MaxNearbyEntities:6,RequiredPlayerRange:40} replace")
        time.sleep(SPAWNER_SECONDS)
        near = f"entity @e[type={kind},x={x},y={y + 2},z=100,distance=..8]"
        absent = kind == "creeper" and y > 1000
        game.check(f"{'no ' if absent else ''}{kind} at {y}", f"{'unless' if absent else 'if'} {near}")
        game.say(f"fill {x - 4} {y} 96 {x + 4} {y + 5} 104 minecraft:air", f"kill @e[type={kind}]")
    game.say("gamemode spectator @s", "difficulty peaceful")
    for name, height, right in (("night", 1020, lambda light: light < 30), ("day", 150, lambda light: light > 100)):
        for _ in range(3):  # a key lost on a busy machine leaves the player where they were
            game.view(name, f"tp @s 8 {height} -30 0 -10")
            light = brightness(game.pictures / f"{name}.png")
            if right(light):
                break
        print("OK  " if right(light) else "FAIL", f"{name} sky: brightness {light:.0f}", flush=True)
        right(light) or game.failed.append(f"{name} sky")
