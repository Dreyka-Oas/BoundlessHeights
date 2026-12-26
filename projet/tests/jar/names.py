import pathlib
import re
import subprocess
import sys
import zipfile

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from lib.cells import ROOT

OLD = re.compile(rb"boundless[ _-]?(heights|y)(?![a-z])", re.I)


def tracked():
    return subprocess.run(["git", "ls-files", "-z"], cwd=ROOT, capture_output=True, check=True).stdout.decode().split("\0")


def main():
    found = []
    for name in filter(None, tracked()):
        path = ROOT / name
        if OLD.search(name.encode()):
            found.append(f"path {name}")
        if path.is_file() and OLD.search(path.read_bytes()):
            found.append(f"text {name}")
    for jar in sorted((ROOT / "build/jars").glob("*.jar")):
        archive = zipfile.ZipFile(jar)
        if OLD.search(jar.name.encode()) or any(OLD.search(n.encode()) or OLD.search(archive.read(n)) for n in archive.namelist()):
            found.append(f"jar {jar.name}")
    print("\n".join(found[:20]))
    print(f"{len(found)} with the old name")
    sys.exit(bool(found))


main()
