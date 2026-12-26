"""Prepares the folder of a dedicated server holding the jar to test."""
import os
import pathlib
import re
import shutil
import subprocess
import sys
import urllib.request

from lib.cells import HOME, ROOT, port, properties

SERVERS = pathlib.Path("/root/.cache/boundlesscosmos")
INSTALLERS = HOME / ".local/share/mcweb/installers"
FABRIC_API = pathlib.Path("/root/.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/fabric-api")
GUARD = HOME / ".claude/skills/resource-guard/scripts/guard.py"
DEFAULTS = {"homeWidth": 100000, "generateBelow": True, "openBedrock": True, "deepCaves": True, "deepOres": True,
            "caveSize": 100, "deepLava": True, "oreAmount": 100, "earth": True, "spaceGravity": 100,
            "sun": True, "sunX": -60000, "sunY": 2000, "sunZ": 0, "sunRadius": 1500, "sunGravity": 100, "sunBurns": True,
            "moon": True, "moonX": 60000, "moonY": 2000, "moonZ": 0, "moonRadius": 500, "moonGravity": 16, "moonSnows": False, "sunSnows": False, "weatherTop": 192, "air": True, "airTop": 1000, "airSeconds": 30, "airDamage": 2, "playersSuffocate": True, "creaturesSuffocate": True, "plantsNeedAir": True, "fireNeedsAir": True, "keepSeconds": 10,
            "sameHeight": False, "viewWidth": 0, "viewHeight": 8, "simulationWidth": 0, "simulationHeight": 8, "cubesPerTick": 48}


def install(p, folder):
    java = f"/usr/lib/jvm/java-{p['java_version']}-openjdk/bin/java"
    version, loader = p["minecraft_version"], p["loader_version"]
    if not (folder / "installed").exists():
        shutil.rmtree(folder, ignore_errors=True)
        folder.mkdir(parents=True)
        if p["loader"] == "fabric":
            urllib.request.urlretrieve(f"https://meta.fabricmc.net/v2/versions/loader/{version}/{loader}/2.0.1/server/jar", folder / "server.jar")
        else:
            name = f"forge-{version}-{loader}" if p["loader"] == "forge" else f"neoforge-{loader}"
            with open(folder / "install.log", "w") as log:
                subprocess.run([java, "-Xmx1g", "-jar", INSTALLERS / f"{name}-installer.jar", "--installServer", folder],
                               cwd=folder, stdout=log, stderr=log, check=True)
        (folder / "installed").touch()
    # CORES=<list> keeps the same ones each time, to compare two speeds.
    cores = os.environ.get("CORES") or subprocess.run(["mcweb", "cores", "2"], capture_output=True, text=True, check=True).stdout.strip()
    command = ["taskset", "-c", cores, "nice", "-n", "10", java, "-Xmx2G"]
    if p["loader"] == "fabric":
        return [*command, "-jar", "server.jar", "nogui"]
    arguments = next(folder.glob("libraries/net/*/*/*/unix_args.txt"), None)
    if arguments:
        return [*command, f"@{arguments.relative_to(folder)}", "nogui"]
    jar = next(folder.glob("*forge*shim*.jar"), None) or next(folder.glob("*forge*.jar"))
    return [*command, "-jar", jar.name, "nogui"]


def write_light_pack(world):
    """1.20.1 reads conditions from a data pack only."""
    pack = world / "datapacks/light"
    (pack / "data/light/predicates").mkdir(parents=True)
    (pack / "pack.mcmeta").write_text('{"pack":{"pack_format":15,"description":"light"}}')
    for level in range(16):
        (pack / f"data/light/predicates/{level}.json").write_text(
            '{"condition":"minecraft:location_check","predicate":{"light":{"light":%d}}}' % level)


def prepare(cell, place="servers", jars="build/jars", p=None):
    """An empty server folder holding the jar to test. p = the properties of the cell, when some are changed."""
    p, folder = p or properties(cell), SERVERS / place / cell
    command = install(p, folder)
    for leftover in ("world", "config", "mods", "logs", "crash-reports"):
        shutil.rmtree(folder / leftover, ignore_errors=True)
    (folder / "mods").mkdir()
    old = p["minecraft_version"] == "1.20.1"
    if old:
        write_light_pack(folder / "world")
    shutil.copy(next((ROOT / jars).glob(f"{p['mod_id']}-{cell}-*.jar")), folder / "mods")
    if p["loader"] == "fabric":
        shutil.copy(next(FABRIC_API.glob(f"{p['fabric_version']}/*/fabric-api-{p['fabric_version']}.jar")), folder / "mods")
    for other in os.environ.get("OTHER_MODS", "").split():
        shutil.copy(other, folder / "mods")
    if p["loader"] != "fabric":
        (folder / "config").mkdir()
        (folder / "config/fml.toml").write_text("versionCheck = false\n")  # no news to ask for: the pages of the libraries may be down
    (folder / "eula.txt").write_text("eula=true\n")
    (folder / "server.properties").write_text(
        f"online-mode=false\nserver-ip=127.0.0.1\nserver-port={port(cell)}\nlevel-seed=boundless\nwhite-list=false\nview-distance=4\nsimulation-distance=4\n"
        "spawn-protection=0\nuse-native-transport=false\nmax-tick-time=-1\npause-when-empty-seconds=-1\n")
    subprocess.run([sys.executable, "-I", str(GUARD), "wait", "--ram-gb", "3", "--timeout", "1800"], stdout=subprocess.DEVNULL, check=True)
    return command, folder, old


def settings_file(folder):
    return folder / "config/oas/boundlesscosmos/boundlesscosmos.json"


def planet_files(folder):
    """Where the size of the planet is remembered: the folder changed with 26.1."""
    return [folder / "world" / path / "boundlesscosmos/planet.properties" for path in (".", "dimensions/minecraft/overworld")]


def half(folder):
    """Half the width of the planet, as remembered; 0 when nothing is."""
    for file in planet_files(folder):
        if file.exists():
            return int(re.search(r"half=(-?\d+)", file.read_text())[1])
    return 0
