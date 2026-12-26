"""Reads what each built jar holds: the mod, OasCore, the icon, complete metadata. usage: jars.py [cell...]"""
import io
import json
import pathlib
import sys
import tomllib
import zipfile

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from lib.cells import ROOT, all_cells, properties

METADATA = {"fabric": "fabric.mod.json", "neoforge": "META-INF/neoforge.mods.toml", "forge": "META-INF/mods.toml"}


def faults(cell):
    p = properties(cell)
    loader = p["loader"]
    jar = zipfile.ZipFile(ROOT / f"build/jars/boundlesscosmos-{cell}-{p['mod_version']}.jar")
    names = set(jar.namelist())
    found = [f"no {name}" for name in ("logo.png", "LICENSE", METADATA[loader]) if name not in names]
    text = jar.read(METADATA[loader]).decode()
    found += [f"{word} missing in the metadata" for word in (p["mod_version"], "Dreyka Oas", "MIT", "/issues", "oascore") if word not in text]
    if "${" in text:
        found.append("metadata not filled")
    inside = f"META-INF/{'jars' if loader == 'fabric' else 'jarjar'}/oascore-{cell}-{p['oascore_version']}.jar"
    if inside not in names:
        return [*found, "no OasCore"]
    if zipfile.ZipFile(io.BytesIO(jar.read(inside))).testzip():
        found.append("OasCore is damaged")
    if loader == "fabric":
        depends = json.loads(text)["depends"]
        # Without this line a player who lacks Fabric API gets a crash instead of a sentence that names it.
        if "fabric-api" not in depends:
            found.append("Fabric API not required")
        if depends["fabricloader"] != f">={p['loader_minimum']}":
            found.append("oldest loader not the one of the cell")
    else:
        tomllib.loads(text)
    english, french = (json.loads(jar.read(f"assets/boundlesscosmos/lang/{name}.json")) for name in ("en_us", "fr_fr"))
    if english.keys() != french.keys() or not all([*english.values(), *french.values()]):
        found.append(f"texts missing: {sorted(english.keys() ^ french.keys())}")
    return found


def main():
    cells = sys.argv[1:] or all_cells()
    wrong = 0
    for cell in cells:
        found = faults(cell)
        wrong += bool(found)
        print("FAIL" if found else "OK  ", cell, "; ".join(found))
    print(f"{len(cells) - wrong}/{len(cells)} cells")
    sys.exit(bool(wrong))


if __name__ == "__main__":
    main()
