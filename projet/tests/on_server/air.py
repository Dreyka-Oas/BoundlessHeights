"""Snow under the clouds, and what lives or dies where the air ends."""


# Up to these versions the game itself ticks blocks and lets snow settle only near a player: client.py checks it there.
NEAR_PLAYERS_ONLY = ("1.20.1", "1.21.1", "1.21.4")


def weather_under_clouds(s, check):
    """Two snowy fields side by side, one under the clouds and one above them: snow settles on the lower one only.

    Side by side: snow falls on the highest block of a column alone.
    """
    fields = {150: 96, 250: 128}
    for y, x in fields.items():
        s.ask(f"forceload add {x} 96 {x + 15} 111", r"force loaded|Marked")
        s.ask(f"fillbiome {x} {y - 2} 96 {x + 15} {y + 5} 111 minecraft:snowy_plains", r"biome|<--")
        s.ask(f"fill {x} {y} 96 {x + 15} {y} 111 minecraft:stone", "filled")
    s.say("weather rain")
    lies = lambda y: "No blocks" not in (s.ask(f"fill {fields[y]} {y + 1} 96 {fields[y] + 15} {y + 1} 111 minecraft:air replace minecraft:snow", r"No blocks|filled|<--") or "No blocks")
    if not s.near_only:
        check("snow settles under the clouds", s.soon(lambda: lies(150)))
    s.ticks(2000)
    check("no snow above the clouds", not lies(250))
    s.say("weather clear")
    s.say("time set noon")
    s.ticks(200)


def air(s, check):
    """The same things near the ground and above the air: they live below, and die or cannot stay above."""
    low, high = 90, 150
    for rule in ("doDaylightCycle false", "advance_time false", "doWeatherCycle false", "advance_weather false", "weather clear", "time set noon"):
        s.say(("gamerule " if "false" in rule else "") + rule)
    for left in (160, 192):
        s.ask(f"forceload add {left} 96 {left + 15} 111", r"force loaded|Marked")
    s.ticks(60)
    for y, left in ((low, 160), (high, 192)):
        # A closed box: water or sand of the land around would otherwise pour into the low field.
        s.ask(f"fill {left} {y} 96 {left + 15} {y + 13} 111 minecraft:glass hollow", "filled")
        s.ask(f"fill {left} {y - 1} 96 {left + 15} {y} 111 minecraft:stone", "filled")
        s.put((left + 1, y, 97), "minecraft:grass_block")
        s.put((left + 3, y, 99), "minecraft:sand")
        s.put((left + 3, y + 1, 99), "minecraft:cactus")
        s.put((left + 5, y, 97), "minecraft:netherrack")
        s.put((left + 5, y + 1, 97), "minecraft:fire")
        for name, kind, x in (("cow", "cow", 8), ("stand", "armor_stand", 12), ("husk", "husk", 4)):
            s.ask(f"summon minecraft:{kind} {left + x}.5 {y + 1} 104.5 {{Tags:[{name}{y}]}}", "Summoned")
    s.say("gamerule randomTickSpeed 1000")
    s.say("gamerule random_tick_speed 1000")
    if not s.near_only:
        check("air: grass turns to dirt above it", s.soon(lambda: s.block((193, high, 97), "minecraft:dirt"), 60))
    check("air: a plant dies above it", s.soon(lambda: not s.block((195, high + 1, 99), "minecraft:cactus"), 60))
    check("air: a fire goes out above it", s.soon(lambda: s.block((197, high + 1, 97), "minecraft:air"), 60))
    check("air: a creature dies above it", s.soon(lambda: s.passes(f"unless entity @e[tag=cow{high}]"), 60))
    check("air: an armor stand needs none", s.passes(f"if entity @e[tag=stand{high}]"))
    check("air: the undead need none", s.passes(f"if entity @e[tag=husk{high}]"))
    s.say("gamerule randomTickSpeed 3")
    s.say("gamerule random_tick_speed 3")
    check("air: grass stays below", s.block((161, low, 97), "minecraft:grass_block"))
    check("air: a fire burns below", s.block((165, low + 1, 97), "minecraft:fire"))
    check("air: a plant lives below", s.block((163, low + 1, 99), "minecraft:cactus"))
    check("air: a creature lives below", s.passes(f"if entity @e[tag=cow{low}]"))
