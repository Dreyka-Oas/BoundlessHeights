"""Plants, monsters, falls and the void."""
import time

from in_game.stage import set_settings
from lib.launch import mcweb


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
        mcweb("shot", game.pictures / f"plants{y}.png")
        game.rule(3, "randomTickSpeed", "random_tick_speed")
    set_settings(game)


def monsters(game):
    """They never appear within 24 blocks of a player: the room must be much wider. The caves around fill up first."""
    game.say("difficulty normal", "gamemode creative @s", "tp @s 0 -500 0 0 0",
             *(f"fill {x} -500 {z} {x + 39} -497 {z + 39} minecraft:air" for x in (-40, 0) for z in (-40, 0)), "kill @e[type=!player]")
    game.rule("true", "doMobSpawning", "spawn_mobs", "spawn_monsters")
    game.holds("monsters appear by themselves around -500", "if entity @e[type=!player,type=!item,type=!bat,y=-628,dy=256,x=-128,dx=256,z=-128,dz=256]", 120)
    mcweb("shot", game.pictures / "monsters.png")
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
