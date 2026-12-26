"""Planets of other mods, then the Sun and the Moon."""
import time

from in_game.stage import set_settings
from lib.launch import mcweb


def planets(game):
    """Needs the jar with the test planets: weather, ground and falls of each, and a map drawn on one of them."""
    game.say("gamemode spectator @s", "weather clear", "tp @s 50400 2150 -40 0 40")
    game.holds("the moon is there", "if block 50400 2120 0 minecraft:gravel", 60)
    time.sleep(6)
    mcweb("shot", game.pictures / "moon.png")
    game.say("tp @s 50400.5 2136 0.5 0 30", "gamemode survival @s", "effect clear @s")
    game.holds("a player lands unhurt on the moon", "if entity @s[y=2120,dy=2,nbt={Health:20.0f}]", 30)
    mcweb("shot", game.pictures / "moon-ground.png")
    game.say("gamemode spectator @s", "tp @s 50400 160 770 0 35")
    game.holds("the snowy planet is there", "if block 50400 140 800 minecraft:snow_block", 60)
    game.say("setblock 50400 159 770 minecraft:barrier", "gamemode creative @s", "tp @s 50400 160 770 0 35")  # nothing ticks around a spectator
    game.rule(1000, "randomTickSpeed", "random_tick_speed")  # only the column at the very top reaches this height
    game.holds("snow piles up there under a clear sky", "unless blocks 50396 141 796 50404 141 804 50396 170 796 all", 240)
    game.rule(3, "randomTickSpeed", "random_tick_speed")
    game.say("gamemode spectator @s")
    mcweb("shot", game.pictures / "snowball.png")
    game.say("tp @s 49900 160 8 -90 35")
    time.sleep(8)
    mcweb("shot", game.pictures / "edge-of-home.png")


def astres(game):
    """The sun and the moon every world has."""
    set_settings(game, air=False)  # a moon has no air: the landing would end in suffocation, tested elsewhere
    game.say("gamemode spectator @s", "tp @s 60000 2540 -60 0 30")
    game.holds("the real moon is there", "if block 60000 2000 0 minecraft:stone", 60)
    time.sleep(8)
    mcweb("shot", game.pictures / "real-moon.png")
    game.say("tp @s 60000.5 2515 0.5 0 20", "gamemode survival @s", "effect clear @s")
    time.sleep(6)
    game.holds("a player stands unhurt on the moon", "if entity @s[y=2480,dy=34,nbt={Health:20.0f,OnGround:1b}]", 30)
    mcweb("shot", game.pictures / "real-moon-ground.png")
    game.say("gamemode spectator @s", "tp @s -60000 3590 -200 0 25")
    game.holds("the sun is there", "positioned -60000 3590 -200 if entity @s[distance=..2] if block -60000 2000 -200 minecraft:netherrack", 60)
    time.sleep(8)
    mcweb("shot", game.pictures / "sun.png")
    game.say("gamemode creative @s", "tp @s -60000 3530 0", "summon minecraft:cow -60003 3530 3 {Tags:[\"hot\"],NoGravity:1b}", "summon minecraft:blaze -60006 3530 3 {Tags:[\"fireproof\"],NoAI:1b}")
    game.holds("the sun burns a cow", "unless entity @e[tag=hot]", 40)
    game.holds("but not a blaze, nor a creative player", "if entity @e[tag=fireproof] if entity @s[nbt={Health:20.0f}]", 5)
    game.say("kill @e[tag=fireproof]")
    set_settings(game)
