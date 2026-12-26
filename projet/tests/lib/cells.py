"""The versions the mod is built for, one per folder of versions/."""
import pathlib

ROOT = pathlib.Path(__file__).resolve().parents[3]
HOME = pathlib.Path.home() if (pathlib.Path.home() / ".local/share/mcweb").exists() else pathlib.Path("/home/dreykaoas")
FIRST_PORT = 26100


def properties(cell):
    loader, version = cell.split("-", 1)
    lines = (ROOT / "gradle.properties").read_text().splitlines()
    lines += (ROOT / "versions" / loader / version / "gradle.properties").read_text().splitlines()
    return {"loader": loader, "minecraft_version": version} | dict(line.split("=", 1) for line in lines if "=" in line)


def all_cells():
    return sorted(f"{file.parts[-3]}-{file.parts[-2]}" for file in (ROOT / "versions").glob("*/*/gradle.properties"))


def port(cell):
    return FIRST_PORT + all_cells().index(cell)
