"""Plays survival scenes far above and below through mcweb: plants, monsters, falls, the void, breaking and placing.

usage: play.py [--only <scene>,<scene>...] <cell> <folder for the pictures> [other mods...]      cell = loader-version, for example fabric-26.4.1
Leaves the game running, locked. Exit code 1 when a check or the log of the game fails.
"""
import json
import pathlib
import re
import sys
import time

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import client
from settings import DEFAULTS
from client import Game, mcweb


class Play(Game):
    read = 0

    def holds(self, name, condition, seconds=20):
        limit = time.monotonic() + seconds
        kept = self.answered(f"execute {condition} run {{}}", 3)
        while not kept and time.monotonic() < limit:
            kept = self.answered(f"execute {condition} run {{}}", 3)
        print(f"{'OK  ' if kept else 'FAIL'} {name}", flush=True)
        if not kept:
            self.failed.append(name)
            mcweb("shot", client.PICTURES / f"fail-{re.sub('[^a-z]+', '-', name.lower())}.png")
            self.say(*(f"data get entity @s {field}" for field in ("Health", "Pos", "Air")))

    def logged(self, name, line, seconds=15):
        """True once the log says it, after the last time this was asked."""
        limit = time.monotonic() + seconds
        while not (found := re.search(line, self.text()[self.read:])) and time.monotonic() < limit:
            time.sleep(0.2)
        print(f"{'OK  ' if found else 'FAIL'} {name}", flush=True)
        if found:
            self.read += found.end()
        else:
            self.failed.append(name)

    def rule(self, value, *names):
        """The names of the rules changed over the versions: all are tried, the game refuses the wrong ones."""
        for _ in range(4):
            mark = len(self.text())
            self.type(*(f"gamerule {name} {value}" for name in names))
            self.answered("{}", 20)
            if re.search(rf"CHAT\] .*(?:{'|'.join(names)}).*{value}(?!.*<--)", self.text()[mark:]):
                return
        self.failed.append(f"rule {names[0]}")


def plants(game):
    """The same field at a normal height is the witness: what grows there must grow far above too.

    The climate is set to plains, up to the top of the normal range: in a snowy place the water freezes at any height.
    """
    set_settings(game, air=False)  # above airTop nothing would grow, by design: air is tested elsewhere
    game.say("gamemode spectator @s", "tp @s 8 206 -4 0 45")
    game.say(*(f"fillbiome -8 {low} -8 24 {low + 19} 24 minecraft:plains" for low in (190, 300)))
    game.say("gamemode creative @s")
    for y in (200, 5000):
        game.say(f"setblock 8 {y + 5} -4 minecraft:barrier", f"tp @s 8 {y + 6} -4 0 45", f"fill 0 {y - 1} 0 16 {y - 1} 16 minecraft:stone",
                 f"fill 0 {y} 0 16 {y} 16 minecraft:farmland[moisture=7]", f"fill 1 {y + 1} 1 12 {y + 1} 12 minecraft:wheat",
                 f"fill 14 {y} 0 14 {y} 16 minecraft:water", f"fill 15 {y} 0 15 {y} 16 minecraft:sand",
                 f"fill 15 {y + 1} 0 15 {y + 1} 16 minecraft:sugar_cane")
        game.rule(400, "randomTickSpeed", "random_tick_speed")
        game.holds(f"wheat ripens at {y}", f"if block 6 {y + 1} 6 minecraft:wheat[age=7]", 180)
        game.holds(f"sugar cane grows at {y}", f"if block 15 {y + 3} 8 minecraft:sugar_cane", 60)
        mcweb("shot", client.PICTURES / f"plants{y}.png")
        game.rule(3, "randomTickSpeed", "random_tick_speed")
    set_settings(game)


def monsters(game):
    """They never appear within 24 blocks of a player: the room must be much wider. The caves around fill up first."""
    game.say("difficulty normal", "gamemode creative @s", "tp @s 0 -500 0 0 0",
             *(f"fill {x} -500 {z} {x + 39} -497 {z + 39} minecraft:air" for x in (-40, 0) for z in (-40, 0)), "kill @e[type=!player]")
    game.rule("true", "doMobSpawning", "spawn_mobs", "spawn_monsters")
    game.holds("monsters appear by themselves around -500", "if entity @e[type=!player,type=!item,type=!bat,y=-628,dy=256,x=-128,dx=256,z=-128,dz=256]", 120)
    mcweb("shot", client.PICTURES / "monsters.png")
    game.rule("false", "doMobSpawning", "spawn_mobs", "spawn_monsters")
    game.say("kill @e[type=!player]")


def falls(game):
    set_settings(game, air=False)  # without air a cow dies by itself, the fall would prove nothing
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
    set_settings(game)


def hands(game):
    """Looks straight down: breaks the block under the feet, then one placed by hand against the next one."""
    for y in (5000, -700):
        game.say("gamemode creative @s", f"fill 0 {y} -10 10 {y + 5} -1 minecraft:air", f"fill 0 {y} -10 10 {y} -1 minecraft:stone",
                 f"tp @s 5.5 {y + 1} -5.5 0 60", "clear @s", "item replace entity @s hotbar.0 with minecraft:gold_block")
        mcweb("key", "Digit1")
        time.sleep(1)
        mcweb("click", "--button", 2)
        game.holds(f"a block placed by hand at {y}", f"unless block 5 {y + 1} -5 minecraft:air", 12)
        mcweb("shot", client.PICTURES / f"hand{y}.png")
        time.sleep(0.5)
        mcweb("click")
        game.holds(f"a block broken by hand at {y}", f"if block 5 {y + 1} -5 minecraft:air", 12)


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
                 f"tp @s {x + 8}.5 {y + 1} {z + 4.5} 0 60", "clear @s", "item replace entity @s hotbar.0 with minecraft:gold_block")
        time.sleep(2)
        game.holds(f"the player stands at {y}", f"positioned {x + 8}.5 {y + 1} {z + 4.5} if entity @s[distance=..0.7]", 5)
        mcweb("key", "Digit1")
        time.sleep(0.5)
        mcweb("click", "--button", 2)
        game.holds(f"a block placed by hand at {y}", f"if block {x + 8} {y + 1} {z + 5} minecraft:gold_block", 5)
        game.say(f"summon minecraft:cow {x + 4}.5 {y + 4} {z + 10.5} {{Tags:[\"edge\"]}}")
        time.sleep(3)
        game.holds(f"a cow stands at {y}", f"if entity @e[tag=edge,x={x},dx=16,z={z},dz=16,y={y},dy=2]", 10)
        game.say("gamemode spectator @s", f"tp @s {x + 8} {y + 5} {z - 3} 0 35")
        time.sleep(2)
        mcweb("shot", client.PICTURES / f"edge{y}.png")
        game.say("kill @e[tag=edge]")


def planets(game):
    """Needs the jar with the test planets: weather, ground and falls of each, and a map drawn on one of them."""
    game.say("gamemode spectator @s", "weather clear", "tp @s 50400 2150 -40 0 40")
    game.holds("the moon is there", "if block 50400 2120 0 minecraft:gravel", 60)
    time.sleep(6)
    mcweb("shot", client.PICTURES / "moon.png")
    game.say("tp @s 50400.5 2136 0.5 0 30", "gamemode survival @s", "effect clear @s")
    game.holds("a player lands unhurt on the moon", "if entity @s[y=2120,dy=2,nbt={Health:20.0f}]", 30)
    mcweb("shot", client.PICTURES / "moon-ground.png")
    game.say("gamemode spectator @s", "tp @s 50400 160 770 0 35")
    game.holds("the snowy planet is there", "if block 50400 140 800 minecraft:snow_block", 60)
    game.say("setblock 50400 159 770 minecraft:barrier", "gamemode creative @s", "tp @s 50400 160 770 0 35")  # nothing ticks around a spectator
    game.rule(1000, "randomTickSpeed", "random_tick_speed")  # only the column at the very top reaches this height
    game.holds("snow piles up there under a clear sky", "unless blocks 50396 141 796 50404 141 804 50396 170 796 all", 240)
    game.rule(3, "randomTickSpeed", "random_tick_speed")
    game.say("gamemode spectator @s")
    mcweb("shot", client.PICTURES / "snowball.png")
    game.say("tp @s 49900 160 8 -90 35")
    time.sleep(8)
    mcweb("shot", client.PICTURES / "edge-of-home.png")


def astres(game):
    """The sun and the moon every world has."""
    set_settings(game, air=False)  # a moon has no air: the landing would end in suffocation, tested elsewhere
    game.say("gamemode spectator @s", "tp @s 60000 2540 -60 0 30")
    game.holds("the real moon is there", "if block 60000 2000 0 minecraft:stone", 60)
    time.sleep(8)
    mcweb("shot", client.PICTURES / "real-moon.png")
    game.say("tp @s 60000.5 2515 0.5 0 20", "gamemode survival @s", "effect clear @s")
    time.sleep(6)
    game.holds("a player stands unhurt on the moon", "if entity @s[y=2480,dy=34,nbt={Health:20.0f,OnGround:1b}]", 30)
    mcweb("shot", client.PICTURES / "real-moon-ground.png")
    game.say("gamemode spectator @s", "tp @s -60000 3590 -200 0 25")
    game.holds("the sun is there", "positioned -60000 3590 -200 if entity @s[distance=..2] if block -60000 2000 -200 minecraft:netherrack", 60)
    time.sleep(8)
    mcweb("shot", client.PICTURES / "sun.png")
    game.say("gamemode creative @s", "tp @s -60000 3530 0", "summon minecraft:cow -60003 3530 3 {Tags:[\"hot\"],NoGravity:1b}", "summon minecraft:blaze -60006 3530 3 {Tags:[\"fireproof\"],NoAI:1b}")
    game.holds("the sun burns a cow", "unless entity @e[tag=hot]", 40)
    game.holds("but not a blaze, nor a creative player", "if entity @e[tag=fireproof] if entity @s[nbt={Health:20.0f}]", 5)
    game.say("kill @e[tag=fireproof]")
    set_settings(game)


def far_from(game, gap):
    """A player that many cubes above a block of sand told to fall, a cow in the air, and a hopper full of gold."""
    game.say("kill @e[type=!player]", "gamemode spectator @s", "tp @s 8 6008 8", "fill 4 6000 4 12 6010 12 minecraft:air",
             "fill 4 6000 4 12 6000 12 minecraft:stone", f"tp @s 8 {6008 + gap * 16} 8 0 90")
    time.sleep(2)
    game.say("setblock 6 6008 6 minecraft:sand", "summon minecraft:cow 10 6008 10 {Tags:[\"distance\"]}", "setblock 6 6001 10 minecraft:barrel",
             "setblock 6 6002 10 minecraft:hopper{Items:[{Slot:0b,id:\"minecraft:gold_ingot\",count:1,Count:1b}]}")
    time.sleep(4)


def distances(game):
    """Width and height of what is shown and of what lives, changed while the world runs. Settings are in chunks and cubes."""
    lives = ("if block 6 6001 6 minecraft:sand", "if entity @e[tag=distance,x=4,dx=8,z=4,dz=8,y=6001,dy=1]", "if data block 6 6001 10 Items[0]")
    rests = ("if block 6 6008 6 minecraft:sand", "if entity @e[tag=distance,x=4,dx=8,z=4,dz=8,y=6007,dy=2]", "unless data block 6 6001 10 Items[0]")

    def check(name, conditions):
        for what, condition in zip(("sand", "cow", "hopper"), conditions):
            game.holds(f"distances, {name}: {what}", condition, 40)  # a loaded machine ticks late

    set_settings(game, air=False)
    far_from(game, 6)
    check("six cubes away lives by default", lives)
    set_settings(game, air=False, simulationHeight=3)
    far_from(game, 6)
    check("six cubes away rests with a simulation of three", rests)
    game.say("tp @s 8 6030 8 0 90")
    check("wakes up once the player is near", lives)
    set_settings(game, air=False, simulationHeight=2, simulationWidth=5, sameHeight=True)
    far_from(game, 4)
    check("same height: four cubes away lives with a width of five", lives)
    far_from(game, 6)
    check("same height: six cubes away rests", rests)
    set_settings(game, air=False, viewWidth=6, simulationWidth=7)
    game.logged("view width of six", r"view distance to 6\b")
    game.logged("simulation width of seven", r"simulation distance to 7\b")
    set_settings(game, air=False, viewWidth=10)
    game.logged("view width of ten", r"view distance to 10\b")
    game.say("tp @s 8 6100 8 0 60")
    time.sleep(3)
    mcweb("shot", client.PICTURES / "distances.png")
    set_settings(game, air=False, viewWidth=8)
    game.logged("view width of eight", r"view distance to 8\b")


def set_settings(game, **values):
    """Writes the settings of the running game, which reads them again by itself. One left out would keep its value."""
    file = game.folder() / "config/oas/boundlesscosmos/boundlesscosmos.json"
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(json.dumps(DEFAULTS | values))
    time.sleep(3)


if __name__ == "__main__":
    scenes = {scene.__name__: scene for scene in (plants, monsters, falls, hands, liquids, edge, planets, astres, distances)}
    if sys.argv[1] == "--only":
        scenes = {name: scenes[name] for name in sys.argv[2].split(",")}
        del sys.argv[1:3]
    client.PICTURES = pathlib.Path(sys.argv[2])
    client.PICTURES.mkdir(parents=True, exist_ok=True)
    far = scenes.pop("edge", None)
    game = Play(sys.argv[1], sys.argv[3:], "build/example" if "planets" in scenes else "build/jars")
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
