"""Blocks at every height, the machines across cubes, and whether they are still there."""
import re

from on_server.air import air, weather_under_clouds
from on_server.corner import enderman_jumps, far_corner, far_corner_stays
from on_server.lights import lamps, lights

FAR = 999_999_000  # close to the last block; must be a multiple of 8 so that a position keeps its decimals
BUILDS = [(8, y, 8) for y in (319, 320, 335, 336, 1000, 5000, 999_000, 600_000_000, FAR, -65, -300, -5000, -999_000, -FAR)]


def first_visit(s, check):
    for world in ("overworld", "the_nether", "the_end"):
        s.ask(f"execute in minecraft:{world} run forceload add 0 0 31 31", r"force loaded|Marked")
    s.ticks(40)

    ground(s, check)
    builds(s, check)
    machines(s, check)
    lamps(s)
    lights(s, check)
    far_corner(s, check)
    enderman_jumps(s, check)
    highest_block(s, check)
    other_worlds(s, check)
    weather_under_clouds(s, check)
    air(s, check)


def ground(s, check):
    check("no bedrock under the world", "No blocks" in (s.ask("fill 0 -64 0 15 -60 15 minecraft:air replace minecraft:bedrock", r"No blocks|Successfully") or ""))
    filled = s.ask("fill 16 -400 16 31 -385 31 minecraft:smooth_stone replace #minecraft:base_stone_overworld", r"No blocks|Successfully") or ""
    count = re.search(r"filled (\d+)", filled)
    check("rock far below", count and int(count[1]) > 1500)


def builds(s, check):
    for x, y, z in BUILDS:
        s.put((x, y, z), "minecraft:gold_block") or check(f"build at {y}", False)
    for x, y, z in BUILDS:
        check(f"block at {y}", s.block((x, y, z), "minecraft:gold_block"))
    check("build past the limit refused", not s.put((8, 1_000_000_100, 8), "minecraft:gold_block"))
    check("fill across the old ceiling", "64" in (s.ask("fill 0 310 0 0 373 0 minecraft:glass", r"filled|<--") or ""))

    s.put((4, 1000, 4), 'minecraft:chest{Items:[{Slot:0b,id:"minecraft:diamond",count:7,Count:7b}]}')
    check("chest keeps its items", "diamond" in (s.ask("data get block 4 1000 4 Items", r"block data|<--|not a block") or ""))


def machines(s, check):
    """Redstone, pistons and water, across the limits between cubes."""
    s.put((10, 1000, 4), "minecraft:stone")
    s.put((11, 1000, 4), "minecraft:stone")
    s.put((10, 1001, 4), "minecraft:repeater[facing=west,delay=4]")
    s.put((11, 1001, 4), "minecraft:redstone_lamp")
    s.put((9, 1001, 4), "minecraft:redstone_block")
    s.ticks(20)
    check("repeater and lamp", s.block((11, 1001, 4), "minecraft:redstone_lamp[lit=true]"))

    for y in (319, 1007, -449):
        s.put((13, y - 1, 13), "minecraft:piston[facing=up]")
        s.ask(f"fill 13 {y} 13 13 {y + 2} 13 minecraft:air", r"filled|No blocks")
        s.put((13, y, 13), "minecraft:iron_block")
        s.put((12, y - 1, 13), "minecraft:redstone_block")
        s.ticks(10)
        check(f"piston through {y}", s.block((13, y + 1, 13), "minecraft:iron_block"))

    s.ask("fill 1 980 10 3 980 12 minecraft:stone", "filled")
    s.put((2, 1010, 11), "minecraft:water")
    s.ticks(300)
    check("water falls through cubes", s.block((2, 981, 11), "minecraft:water"))


def highest_block(s, check):
    s.say("execute positioned 8 0 8 positioned over motion_blocking run summon minecraft:marker ~ ~ ~ {Tags:[\"top\"]}")
    check("highest block found", "9.99999001E8d" in (s.ask("data get entity @e[tag=top,limit=1] Pos", r"entity data|No entity") or ""))
    s.say("kill @e[tag=top]")


def other_worlds(s, check):
    for world, y in (("the_nether", 3000), ("the_nether", -700), ("the_end", 3000), ("the_end", -700)):
        check(f"{world} at {y}", s.put((5, y, 5), "minecraft:gold_block", world) and s.block((5, y, 5), "minecraft:gold_block", world))
    check("nether ground goes down", not s.block((5, -300, 5), "minecraft:air", "the_nether") or not s.block((9, -310, 9), "minecraft:air", "the_nether"))
    check("nothing under the end", s.block((9, -300, 9), "minecraft:air", "the_end"))


def still_there(s, check, when):
    for x, y, z in BUILDS:
        check(f"{when}: block at {y}", s.block((x, y, z), "minecraft:gold_block"))
    check(f"{when}: chest", "diamond" in (s.ask("data get block 4 1000 4 Items", r"block data|<--|not a block") or ""))
    check(f"{when}: lamp", s.block((11, 1001, 4), "minecraft:redstone_lamp[lit=true]"))
    check(f"{when}: nether", s.soon(lambda: s.block((5, -700, 5), "minecraft:gold_block", "the_nether")))
    check(f"{when}: end", s.soon(lambda: s.block((5, 3000, 5), "minecraft:gold_block", "the_end")))
    check(f"{when}: rock changed by hand", "No blocks" in (s.ask("fill 16 -400 16 31 -385 31 minecraft:smooth_stone replace #minecraft:base_stone_overworld", r"No blocks|Successfully") or ""))
    far_corner_stays(s, check, when)
    s.block((25, 2000, 25), "minecraft:stone"), s.block((25, 1996, 25), "minecraft:glowstone"), s.block((7, -425, 7), "minecraft:glowstone")
    for x, z in ((8, 8), (20, 8), (8, 20), (20, 20)):
        check(f"{when}: roof at {x}, {z}", s.block((x, 3000, z), "minecraft:stone"))
    s.ticks(5)
    lights(s, lambda name, ok: check(f"{when}: {name}", ok))
