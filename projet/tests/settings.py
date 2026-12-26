"""Starts a dedicated server with the settings untouched, changed, then wrong, and checks what each one does.

usage: settings.py [cell...]      cell = loader-version, for example fabric-26.4.1; none = all
"""
import json
import re
import sys
import time

import server
from client import wait_for_room

DEFAULTS = {"homeWidth": 100000, "generateBelow": True, "openBedrock": True, "deepCaves": True, "deepOres": True,
            "caveSize": 100, "deepLava": True, "oreAmount": 100, "earth": True, "spaceGravity": 100,
            "sun": True, "sunX": -60000, "sunY": 2000, "sunZ": 0, "sunRadius": 1500, "sunGravity": 100, "sunBurns": True,
            "moon": True, "moonX": 60000, "moonY": 2000, "moonZ": 0, "moonRadius": 500, "moonGravity": 16, "moonSnows": False, "sunSnows": False, "weatherTop": 192, "air": True, "airTop": 1000, "airSeconds": 30, "airDamage": 2, "playersSuffocate": True, "creaturesSuffocate": True, "plantsNeedAir": True, "fireNeedsAir": True, "keepSeconds": 10,
            "sameHeight": False, "viewWidth": 0, "viewHeight": 8, "simulationWidth": 0, "simulationHeight": 8, "cubesPerTick": 48}
ORES = ("coal", "iron", "copper", "gold", "redstone", "lapis", "diamond", "emerald")


def values(folder):
    """Every setting of the file, whatever the categories it is sorted in."""
    found = {}

    def walk(part):
        for key, value in part.items():
            walk(value) if isinstance(value, dict) else found.__setitem__(key, value)
    walk(json.loads(server.settings_file(folder).read_text()))
    return {key: found.get(key) for key in DEFAULTS}


def is_there(s, place, block):
    """Turns that block into glass in a whole section: true when there was some."""
    x, y, z = place
    return "Successfully" in (s.ask(f"fill {x} {y} {z} {x + 15} {y + 15} {z + 15} minecraft:glass replace {block}", r"No blocks|Successfully|<--") or "")


def visit(cell, setup, look, check):
    command, folder, old = server.prepare(cell, False)
    file = server.settings_file(folder)
    file.parent.mkdir(parents=True)
    if setup is not None:
        file.write_text(setup)
    wait_for_room(250)
    s = server.Server(command, folder, folder / f"settings-{look.__name__}.log", old)
    try:
        if not s.wait(r"Done \(", 300):
            check(f"{look.__name__}: the server does not start", False)
            return
        s.ask("forceload add 0 0 47 47", r"force loaded|Marked")
        s.soon(lambda: s.passes("if loaded 40 0 40"))
        s.ticks(40)
        look(s, check, folder)
    finally:
        s.stop()
    check.bad += [f"{look.__name__}: {line}" for line in server.alarms(s.lines) if "oascore" not in line.lower()]


def untouched(s, check, folder):
    check("file written with the defaults", values(folder) == DEFAULTS)
    check("explanation written", "homeWidth" in server.settings_file(folder).with_suffix(".md").read_text())
    check("no raw name in the explanation", "boundlesscosmos.config" not in server.settings_file(folder).with_suffix(".md").read_text())
    check("default: planet 100,000 wide", half(folder) == 50000)
    check("default: no bedrock", not is_there(s, (0, -64, 0), "minecraft:bedrock"))
    check("default: ores below", any(is_there(s, (x, -320, z), f"minecraft:deepslate_{ore}_ore") for x in (0, 16, 32) for z in (0, 16, 32) for ore in ORES))
    check("default: caves below", any(is_there(s, (x, y, z), "minecraft:air") for y in (-400, -304, -208) for x in (0, 16, 32) for z in (0, 16, 32)))


def changed(s, check, folder):
    check("changed: narrow planet", half(folder) == 1024)
    check("changed: bedrock stays", is_there(s, (0, -64, 0), "minecraft:bedrock"))
    check("changed: no ore below", not any(is_there(s, (x, -320, z), f"minecraft:deepslate_{ore}_ore") for x in (0, 16, 32) for z in (0, 16, 32) for ore in ORES))
    check("changed: no cave below", not any(is_there(s, (x, y, z), "minecraft:air") for y in (-400, -304, -208) for x in (0, 16, 32) for z in (0, 16, 32)))
    check("moon without snow", s.soon(lambda: s.passes("if biome 8 3000 8 minecraft:the_void")))
    check("sun without snow", s.soon(lambda: s.passes("if biome 8 6000 8 minecraft:the_void")))


def void(s, check, folder):
    check("no ground: nothing below", s.passes("if block 8 -80 8 minecraft:air") and s.passes("if block 8 -900 8 minecraft:air"))
    check("tiny width raised to 1,024", half(folder) == 512)


def empty(s, check, folder):
    for x in (-60000, 0, 60000):
        s.ask(f"forceload add {x} 0 {x + 15} 15", r"force loaded|Marked")
    s.ticks(40)
    check("no earth: nothing at all", not any(is_there(s, (0, y, 0), "#minecraft:base_stone_overworld") for y in (-320, -64, 0, 32, 64)))
    check("no earth: remembered", half(folder) == -16)
    check("no sun", s.passes("if block -60000 2000 0 minecraft:air"))
    check("no moon", s.passes("if block 60000 2000 0 minecraft:air"))


def moved(s, check, folder):
    s.ask("forceload add 0 0 47 47", r"force loaded|Marked")
    s.ticks(40)
    check("moon moved", s.soon(lambda: s.passes("if block 8 3000 8 minecraft:stone")))
    check("moon made smaller", s.passes("if block 8 3080 8 minecraft:air") and s.passes("if block 8 2920 8 minecraft:air"))
    check("snow allowed on the moon", s.soon(lambda: s.passes("if biome 8 3000 8 minecraft:snowy_plains")))
    check("snow allowed on the sun", s.soon(lambda: s.passes("if biome 8 6000 8 minecraft:snowy_plains")))
    check("huge caves", any(is_there(s, (x, y, z), "minecraft:air") for y in (-400, -304) for x in (0, 16, 32) for z in (0, 16, 32)))
    check("no lava below", not any(is_there(s, (x, y, z), "minecraft:lava") for y in range(-448, -319, 16) for x in (0, 16, 32) for z in (0, 16, 32)))


def wrong(s, check, folder):
    kept = values(folder)
    check("wrong: types and limits repaired", kept == DEFAULTS | {"homeWidth": 0, "viewHeight": 24, "cubesPerTick": 1, "deepOres": False})
    check("wrong: endless world", half(folder) == 0)


def broken(s, check, folder):
    check("broken: defaults back", values(folder) == DEFAULTS)
    check("broken: old file kept aside", any((folder / "config/oas/boundlesscosmos/backup").glob("*")))


def half(folder):
    for file in server.planet_files(folder):
        if file.exists():
            return int(re.search(r"half=(-?\d+)", file.read_text())[1])
    return 0


NEAR_BALLS = {"moonX": 0, "moonY": 3000, "moonRadius": 60, "sunX": 0, "sunY": 6000, "sunRadius": 60}
VISITS = [
    (None, untouched),
    (json.dumps({"homeWidth": 2048, "openBedrock": False, "deepOres": False, "deepCaves": False, **NEAR_BALLS}), changed),
    (json.dumps({"generateBelow": False, "homeWidth": 5}), void),
    (json.dumps({"earth": False, "sun": False, "moon": False}), empty),
    (json.dumps(NEAR_BALLS | {"moonSnows": True, "sunSnows": True, "caveSize": 300, "deepLava": False}), moved),
    (json.dumps({"homeWidth": -5, "generateBelow": "perhaps", "viewHeight": 9999, "cubesPerTick": 0, "deepOres": False}), wrong),
    ("{ this is not json", broken),
]


def main():
    cells = sys.argv[1:] or server.all_cells()
    failed = 0
    for cell in cells:
        started, check = time.time(), server.Report()
        for setup, look in VISITS:
            try:
                visit(cell, setup, look, check)
            except Exception as error:
                check(f"{look.__name__}: {error!r}", False)
        done, bad = check.done, check.bad
        print(f"{'FAIL' if bad else 'OK  '} {cell}: {len(done)}/{len(done) + len(bad)} in {time.time() - started:.0f} s", *(f"\n     - {name}" for name in bad), flush=True)
        failed += bool(bad)
    print(f"{len(cells) - failed}/{len(cells)} cells")
    sys.exit(failed > 0)


if __name__ == "__main__":
    main()
