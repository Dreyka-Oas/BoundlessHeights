"""Plays survival scenes far above and below through mcweb: plants, monsters, falls, the void, breaking and placing.

usage: play.py [--only <scene>,<scene>...] <cell> <folder for the pictures> [other mods...]      cell = loader-version, for example fabric-26.4.1
Leaves the game running, locked. Exit code 1 when a check or the log of the game fails.
"""
import pathlib
import re
import sys
import time

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import client
from client import Game, mcweb


class Play(Game):
    def holds(self, name, condition, seconds=20):
        limit = time.monotonic() + seconds
        kept = self.answered(f"execute {condition} run {{}}", 3)
        while not kept and time.monotonic() < limit:
            kept = self.answered(f"execute {condition} run {{}}", 3)
        print(f"{'OK  ' if kept else 'FAIL'} {name}", flush=True)
        if not kept:
            self.failed.append(name)
            mcweb("shot", client.PICTURES / f"fail-{re.sub('[^a-z]+', '-', name.lower())}.png")

    def rule(self, value, *names):
        """The names of the rules changed over the versions: all are tried, the game refuses the wrong ones."""
        self.say(*(f"gamerule {name} {value}" for name in names))


def plants(game):
    """The same field at a normal height is the witness: what grows there must grow far above too.

    The climate is set to plains, up to the top of the normal range: in a snowy place the water freezes at any height.
    """
    game.say("gamemode spectator @s", "tp @s 8 206 -4 0 45")
    game.say(*(f"fillbiome -8 {low} -8 24 {low + 19} 24 minecraft:plains" for low in (190, 300)))
    for y in (200, 5000):
        game.say("gamemode spectator @s", f"tp @s 8 {y + 6} -4 0 45", f"fill 0 {y - 1} 0 16 {y - 1} 16 minecraft:stone",
                 f"fill 0 {y} 0 16 {y} 16 minecraft:farmland[moisture=7]", f"fill 1 {y + 1} 1 12 {y + 1} 12 minecraft:wheat",
                 f"fill 14 {y} 0 14 {y} 16 minecraft:water", f"fill 15 {y} 0 15 {y} 16 minecraft:sand",
                 f"fill 15 {y + 1} 0 15 {y + 1} 16 minecraft:sugar_cane")
        game.rule(400, "randomTickSpeed", "random_tick_speed")
        game.holds(f"wheat ripens at {y}", f"if block 6 {y + 1} 6 minecraft:wheat[age=7]", 60)
        game.holds(f"sugar cane grows at {y}", f"if block 15 {y + 3} 8 minecraft:sugar_cane", 60)
        mcweb("shot", client.PICTURES / f"plants{y}.png")
        game.rule(3, "randomTickSpeed", "random_tick_speed")


def monsters(game):
    """They never appear within 24 blocks of a player: the room must be much wider."""
    game.say("difficulty normal", "gamemode creative @s", "tp @s 0 -500 0 0 0",
             *(f"fill {x} -500 {z} {x + 39} -497 {z + 39} minecraft:air" for x in (-40, 0) for z in (-40, 0)), "kill @e[type=!player]")
    game.rule("true", "doMobSpawning", "spawn_mobs", "spawn_monsters")
    game.holds("monsters appear by themselves at -500", "if entity @e[type=!player,type=!item,type=!bat,y=-501,dy=6,x=-40,dx=80,z=-40,dz=80]", 120)
    mcweb("shot", client.PICTURES / "monsters.png")
    game.rule("false", "doMobSpawning", "spawn_mobs", "spawn_monsters")
    game.say("kill @e[type=!player]")


def falls(game):
    game.say("summon minecraft:cow 5.5 5060 -5.5 {Tags:[\"faller\"]}", "fill 0 5000 -10 10 5000 -1 minecraft:stone", "tp @s 8 5001 -8 45 -10",
             "summon minecraft:cow 5.5 5060 -5.5 {Tags:[\"faller\"]}")
    time.sleep(5)
    game.holds("a fall kills at 5000", "unless entity @e[tag=faller]", 10)
    game.say("gamemode survival @s", "effect clear @s", "tp @s 3 5001 -5", "setblock 3 5000 -5 minecraft:stone")
    game.holds("the player stands at 5000", "if entity @s[y=5000,dy=2]", 5)
    game.say("gamemode creative @s", "execute in minecraft:the_end run tp @s 300 -40 300")
    time.sleep(1)
    game.say("execute in minecraft:the_end run summon minecraft:cow 300 -20 300 {Tags:[\"lost\"]}", "gamemode spectator @s")
    time.sleep(8)
    game.holds("the void of the end still kills", "unless entity @e[tag=lost]", 15)
    game.say("execute in minecraft:overworld run tp @s 8 5001 -8")


def hands(game):
    """Looks straight down: breaks the block under the feet, then one placed by hand against the next one."""
    for y in (5000, -700):
        game.say("gamemode creative @s", f"fill 0 {y} -10 10 {y + 5} -1 minecraft:air", f"fill 0 {y} -10 10 {y} -1 minecraft:stone",
                 f"tp @s 5.5 {y + 1} -5.5 0 60", "clear @s", "item replace entity @s hotbar.0 with minecraft:gold_block")
        mcweb("key", "Digit1")
        time.sleep(1)
        mcweb("click", "--button", 2)
        game.holds(f"a block placed by hand at {y}", f"unless block 5 {y + 1} -5 minecraft:air", 4)
        mcweb("shot", client.PICTURES / f"hand{y}.png")
        time.sleep(0.5)
        mcweb("click")
        game.holds(f"a block broken by hand at {y}", f"if block 5 {y + 1} -5 minecraft:air", 4)


def liquids(game):
    game.say("gamemode spectator @s", "tp @s 8 705 -6 0 35", "fill 0 700 0 16 700 16 minecraft:stone", "setblock 8 701 8 minecraft:lava",
             "setblock 10 701 8 minecraft:water", "setblock 4 701 4 minecraft:sand", "setblock 4 720 4 minecraft:sand")
    game.holds("sand falls on sand at 700", "if block 4 702 4 minecraft:sand", 10)
    game.holds("lava and water make stone at 700", "unless block 9 701 8 minecraft:air", 15)
    mcweb("shot", client.PICTURES / "liquids.png")


def edge(game):
    """A corner of the world, 990 million blocks away on the three axes: standing, walking, building, light."""
    x, z = 990_000_000, -990_000_000
    for y in (200, 5000, 990_000_000, -990_000_000):
        game.say("gamemode spectator @s", f"tp @s {x + 8} {y + 3} {z + 4}")
        game.holds(f"land is there at {y}", f"positioned {x} {y} {z} if loaded ~ ~ ~", 60)
        game.say(f"fill {x} {y} {z} {x + 16} {y + 6} {z + 16} minecraft:air", f"fill {x} {y} {z} {x + 16} {y} {z + 16} minecraft:stone",
                 f"setblock {x + 12} {y + 1} {z + 12} minecraft:glowstone", "gamemode survival @s",
                 f"tp @s {x + 8}.5 {y + 1} {z + 4}.5 0 60", "clear @s", "item replace entity @s hotbar.0 with minecraft:gold_block")
        time.sleep(2)
        game.holds(f"the player stands at {y}", f"positioned {x + 8}.5 {y + 1} {z + 4}.5 if entity @s[distance=..0.7]", 5)
        mcweb("key", "Digit1")
        time.sleep(0.5)
        mcweb("click", "--button", 2)
        game.holds(f"a block placed by hand at {y}", f"if block {x + 8} {y + 1} {z + 5} minecraft:gold_block", 5)
        game.say(f"summon minecraft:cow {x + 4}.5 {y + 4} {z + 10}.5 {{Tags:[\"edge\"]}}")
        time.sleep(3)
        game.holds(f"a cow stands at {y}", f"if entity @e[tag=edge,x={x},dx=16,z={z},dz=16,y={y},dy=2]", 10)
        game.say("gamemode spectator @s", f"tp @s {x + 8} {y + 5} {z - 3} 0 35")
        time.sleep(2)
        mcweb("shot", client.PICTURES / f"edge{y}.png")
        game.say("kill @e[tag=edge]")


if __name__ == "__main__":
    scenes = {scene.__name__: scene for scene in (plants, monsters, falls, hands, liquids, edge)}
    if sys.argv[1] == "--only":
        scenes = {name: scenes[name] for name in sys.argv[2].split(",")}
        del sys.argv[1:3]
    client.PICTURES = pathlib.Path(sys.argv[2])
    client.PICTURES.mkdir(parents=True, exist_ok=True)
    game = Play(sys.argv[1], sys.argv[3:])
    game.start("--new")
    for scene in scenes.values():
        scene(game)
    game.alarms()
    print(f"{'FAIL' if game.failed else 'OK'}   {sys.argv[1]}: {', '.join(game.failed) or 'all'}")
    sys.exit(bool(game.failed))
