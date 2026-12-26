"""Breaking and placing with the mouse, liquids, the far corner."""
import time

from lib.launch import mcweb


def hands(game):
    """Looks straight down: breaks the block under the feet, then one placed by hand against the next one."""
    for y in (5000, -700):
        game.say("gamemode creative @s", f"fill 0 {y} -10 10 {y + 5} -1 minecraft:air", f"fill 0 {y} -10 10 {y} -1 minecraft:stone",
                 f"tp @s 5.5 {y + 1} -5.5 0 60", "clear @s", "item replace entity @s hotbar.0 with minecraft:gold_block")
        mcweb("key", "Digit1")
        time.sleep(1)
        mcweb("click", "--button", 2)
        game.holds(f"a block placed by hand at {y}", f"unless block 5 {y + 1} -5 minecraft:air", 12)
        mcweb("shot", game.pictures / f"hand{y}.png")
        time.sleep(0.5)
        mcweb("click")
        game.holds(f"a block broken by hand at {y}", f"if block 5 {y + 1} -5 minecraft:air", 12)


def liquids(game):
    game.say("gamemode spectator @s", "tp @s 8 705 -6 0 35", "fill 0 700 0 16 700 16 minecraft:stone", "setblock 8 701 8 minecraft:lava",
             "setblock 10 701 8 minecraft:water", "setblock 4 701 4 minecraft:sand", "setblock 4 720 4 minecraft:sand")
    game.holds("sand falls on sand at 700", "if block 4 702 4 minecraft:sand", 10)
    game.holds("lava and water make stone at 700", "unless block 9 701 8 minecraft:air", 15)
    mcweb("shot", game.pictures / "liquids.png")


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
        mcweb("shot", game.pictures / f"edge{y}.png")
        game.say("kill @e[tag=edge]")
