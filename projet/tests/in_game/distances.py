"""Width and height of what is shown and of what lives."""
import time

from in_game.stage import set_settings
from lib.launch import mcweb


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
    mcweb("shot", game.pictures / "distances.png")
    set_settings(game, air=False, viewWidth=8)
    game.logged("view width of eight", r"view distance to 8\b")
