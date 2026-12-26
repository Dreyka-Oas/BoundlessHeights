"""Light far above and far below, read with a condition of the game."""
# The key naming the kind of a condition changed over the versions: both are given, the game ignores the other.
LIT = '{condition:"minecraft:location_check",type:"minecraft:location_check",predicate:{light:{light:%d}}}'


def light(server, place, level):
    predicate = f"light:{level}" if server.old else LIT % level
    return server.passes(f"positioned {' '.join(map(str, place))} if predicate {predicate}")


def lamps(s):
    """The roofs and lamps that lights() measures."""
    s.ask("fill 20 2000 20 30 2000 30 minecraft:stone", "filled")
    s.put((25, 1998, 25), "minecraft:torch") or s.put((25, 1998, 25), "minecraft:glowstone")
    s.put((25, 1996, 25), "minecraft:glowstone")
    s.ask("fill 2 -430 2 12 -420 12 minecraft:air", "filled")
    s.put((7, -425, 7), "minecraft:glowstone")
    s.ask("fill 8 3000 8 24 3000 24 minecraft:stone", "filled")
    s.ticks(20)


def lights(s, check):
    def lit(x, y, z, *levels):
        return s.soon(lambda: any(light(s, (x, y, z), level) for level in levels), 20)

    check("full daylight above a roof", lit(25, 3001, 25, 15))
    check("lamp under a roof", lit(25, 1995, 25, 14))
    check("lamp far below", lit(7, -424, 7, 14) and lit(9, -425, 7, 13))
    check("dark far below", lit(12, -430, 2, 0, 1))
    for y in (2998, 2990, 2500):
        check(f"daylight fades under a roof, at {y}", lit(25, y, 14, 15) and lit(11, y, 14, 11) and lit(16, y, 14, 8))
