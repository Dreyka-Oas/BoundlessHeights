"""A corner of the world as far as it goes."""
import time

from on_server.lights import light

# A corner of the world as far as it goes: X, Z.
EDGE = (990_000_000, -990_000_000)


def enderman_jumps(s, check):
    """Hurt far above any ground, an enderman looks for a place below: the search must not freeze the server."""
    y = 600_000_000
    s.ask(f"fill 0 {y + 40} 0 31 {y + 40} 31 minecraft:stone", "filled")
    s.ask(f"summon minecraft:enderman 16.5 {y + 41} 16.5 {{Tags:[jumper],PersistenceRequired:1b}}", "Summoned")
    answered = True
    for _ in range(12):
        answered = answered and s.ask("damage @e[tag=jumper,limit=1] 0.5 minecraft:drown", r"Applied|invulnerable|No entity|<--", 4)
        time.sleep(0.55)  # a creature just hurt cannot be hurt again at once
    check("an enderman jumping up there never freezes the server", answered)
    s.ask("kill @e[tag=jumper]", "Killed|No entity")
    s.ask(f"fill 0 {y + 40} 0 31 {y + 40} 31 minecraft:air", "filled")  # or it would shade everything below


def far_corner(s, check):
    x, z = EDGE
    s.ask(f"execute in minecraft:overworld run forceload add {x} {z} {x + 31} {z + 31}", r"force loaded|Marked|<--")
    s.ticks(60)
    for y in (200, 5000, 990_000_000, -990_000_000):
        s.ask(f"fill {x} {y} {z} {x + 12} {y} {z + 12} minecraft:stone", "filled")
        s.ask(f"fill {x} {y - 12} {z} {x + 12} {y - 1} {z + 12} minecraft:air", "filled|No blocks")
        check(f"far corner, build at {y}", s.put((x + 1, y + 1, z + 1), "minecraft:gold_block"))
        s.put((x + 6, y - 4, z + 6), "minecraft:glowstone")
    s.ask(f"summon minecraft:armor_stand {x + 3}.5 203 {z + 3}.5 {{Tags:[far]}}", "Summoned")
    s.put((x + 9, 5003, z + 9), "minecraft:water")
    for y in (200, 5000, 990_000_000, -990_000_000):
        check(f"far corner, light at {y}", s.soon(lambda: light(s, (x + 6, y - 3, z + 6), 14) and light(s, (x + 8, y - 4, z + 6), 13)))
    # Higher and lower, creatures wait for a player: play.py checks them.
    check("far corner, falls and stands", s.soon(lambda: s.passes(f"positioned {x + 3}.5 201 {z + 3}.5 if entity @e[tag=far,distance=..0.6]")))
    check("far corner, water runs", s.soon(lambda: s.block((x + 8, 5001, z + 9), "minecraft:water")))
    s.ask("kill @e[tag=far]", "Killed|No entity")


def far_corner_stays(s, check, when):
    x, z = EDGE
    for y in (200, 5000, 990_000_000, -990_000_000):
        check(f"{when}: far corner at {y}", s.block((x + 1, y + 1, z + 1), "minecraft:gold_block"))
