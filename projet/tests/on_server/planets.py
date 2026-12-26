"""The edge of the home planet, the test planets, the Sun and the Moon."""
import re

from on_server.lights import light


def rock(s, place, height=16):
    """How many blocks of natural rock a chunk holds between y and y + height - 1. Turns them into smooth stone."""
    x, y, z = place
    answer = s.ask(f"fill {x} {y} {z} {x + 15} {y + height - 1} {z + 15} minecraft:smooth_stone replace #minecraft:base_stone_overworld", r"No blocks|filled|<--|not loaded") or ""
    count = re.search(r"filled (\d+)", answer)
    return int(count[1]) if count else 0 if "No blocks" in answer else -1


def planets_first_visit(s, check):
    for x, z in ((0, 0), (49984, 0), (-50016, 0), (0, 49984), (50400, 0), (50400, 800)):
        s.ask(f"execute in minecraft:overworld run forceload add {x} {z} {x + 31} {z + 15}", r"force loaded|Marked")
    s.ticks(40)
    home_edges(s, check)
    test_planets(s, check)
    falls(s, check)
    check("planet changed by hand", s.put((50400, 2000, 0), "minecraft:gold_block") and s.put((50400, 2121, 0), "minecraft:gold_block"))
    sun_and_moon(s, check)


def home_edges(s, check):
    for side, inside, outside in (("east", (49984, 0), (50000, 0)), ("west", (-50000, 0), (-50016, 0))):
        check(f"ground up to the {side} edge", s.soon(lambda: rock(s, (inside[0], -60, inside[1]), 64) > 3000))
        check(f"deep ground up to the {side} edge", rock(s, (inside[0], -2000, inside[1])) > 1000)
        check(f"nothing past the {side} edge", s.soon(lambda: rock(s, (outside[0], -60, outside[1]), 128) == 0))
        check(f"nothing deep past the {side} edge", rock(s, (outside[0], -2000, outside[1])) == 0)
    check("rock at the bottom of the world", rock(s, (0, -50000, 0)) > 1000)
    check("nothing under the bottom", rock(s, (0, -50016, 0)) == 0)
    check("no water past the edge", "No blocks" in (s.ask("fill 50000 0 0 50015 100 15 minecraft:glass replace minecraft:water", r"No blocks|filled|<--") or ""))

    s.ask("fill 49990 4999 0 50008 4999 15 minecraft:stone", "filled")
    s.put((49999, 5000, 8), "minecraft:water")
    s.ticks(60)
    check("water runs to the edge and stops", s.soon(lambda: s.block((49998, 5000, 8), "minecraft:water")) and s.block((50000, 5000, 8), "minecraft:air"))


def test_planets(s, check):
    check("moon, inside", s.block((50400, 2000, 0), "minecraft:andesite"))
    check("moon, surface", s.block((50400, 2120, 0), "minecraft:gravel") and s.block((50400, 2121, 0), "minecraft:air"))
    check("moon, underside", s.block((50400, 1880, 0), "minecraft:gravel") and s.block((50400, 1879, 0), "minecraft:air"))
    check("planet at normal heights", s.block((50400, 140, 800), "minecraft:snow_block") and s.block((50400, 100, 800), "minecraft:packed_ice") and s.block((50400, 59, 800), "minecraft:air"))
    check("sun on the moon", s.soon(lambda: light(s, (50400, 2121, 0), 15)))
    check("night under the moon", s.soon(lambda: light(s, (50416, 1879, 8), 0)))
    check("night far under the moon", s.soon(lambda: light(s, (50416, 1000, 8), 0)))
    check("sun beside the moon", s.soon(lambda: light(s, (50416, 2200, 8), 15)))
    check("sun on the planet at normal heights", s.soon(lambda: light(s, (50400, 141, 800), 15)))
    for place, x, y, z, biome in (("moon", 50400, 2125, 0, "desert"), ("planet at normal heights", 50400, 150, 800, "snowy_plains"),
                                  ("space", 50400, 5000, 0, "the_void"), ("space beside the edge", 50010, 60, 8, "the_void")):
        check(f"climate, {place}", s.passes(f"if biome {x} {y} {z} minecraft:{biome}"))
    check("climate of home untouched", s.passes("unless biome 8 60 8 minecraft:the_void"))


def falls(s, check):
    s.ask("fill 4 199 4 12 199 12 minecraft:stone", "filled")
    for name, x, y, z in (("heavy", 8, 222, 8), ("light", 50400, 163, 800)):
        s.ask(f"summon minecraft:cow {x}.5 {y} {z}.5 {{Tags:[{name}]}}", "Summoned")
    check("a fall kills at home", s.soon(lambda: s.passes("unless entity @e[tag=heavy]"), 20))
    check("the same fall is harmless where things are light", s.soon(lambda: s.passes("positioned 50400.5 141 800.5 if entity @e[tag=light,distance=..3]"), 30))


def sun_and_moon(s, check):
    """The two bodies every world has."""
    s.ask("forceload add 60000 0 60031 31", r"force loaded|Marked")
    s.ask("forceload add -60000 0 -59969 31", r"force loaded|Marked")
    s.ticks(20)
    check("real moon, inside", s.soon(lambda: s.block((60000, 2000, 0), "minecraft:stone")))
    check("real moon, ends", s.block((60000, 2520, 0), "minecraft:air") and s.block((60000, 1480, 0), "minecraft:air"))
    check("sun, inside", s.soon(lambda: s.block((-60000, 2000, 0), "minecraft:netherrack")))
    check("sun, ends", s.block((-60000, 3510, 0), "minecraft:air") and s.block((-60000, 490, 0), "minecraft:air"))
    check("light of the sun reaches its underside", s.soon(lambda: any(s.block((x, y, 8), "minecraft:air") and light(s, (x, y, 8), 14) for x in (-59996, -59984, -59972) for y in range(490, 508))))


def planets_stay(s, check, when):
    check(f"{when}: changes on the moon", s.block((50400, 2000, 0), "minecraft:gold_block") and s.block((50400, 2121, 0), "minecraft:gold_block"))
    check(f"{when}: rest of the moon", s.block((50401, 2000, 0), "minecraft:andesite") and s.block((50401, 2119, 0), "minecraft:gravel"))
    check(f"{when}: edge", rock(s, (50000, -2000, 0)) == 0 and s.block((49990, -1990, 8), "minecraft:smooth_stone") | s.block((49985, -1995, 3), "minecraft:smooth_stone") | s.block((49995, -1988, 12), "minecraft:smooth_stone"))


def old_world(s, check):
    """Without the file written at its creation, a world is an old one: it must go on where it would have been cut."""
    s.ask("execute in minecraft:overworld run forceload add 50000 6400 50015 6415", r"force loaded|Marked")
    check("world made before the mod: never cut", s.soon(lambda: rock(s, (50000, -60, 6400), 64) > 3000) and rock(s, (50000, -2000, 6400)) > 1000)
