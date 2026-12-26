"""A real player, in a game of its own, who joins a server."""
import json
import os
import pathlib
import subprocess
import sys

from lib.cells import port
from lib.launch import ALARM, NOISE, wait_for_room

MCWEB = pathlib.Path.home() / "projets/oas/outils/mcweb"
# mcweb gives every game the same player name: the second one is renamed before it starts.
RENAMED = "import sys; sys.path.insert(0, sys.argv.pop(1)); import launcher; launcher.PLAYER = sys.argv.pop(1); import mcweb; sys.argv[0] = 'mcweb'; mcweb.main()"


class Guest:
    def __init__(self, name, slot, pictures):
        self.name, self.slot, self.pictures = name, str(slot), pictures

    def mcweb(self, *arguments):
        return subprocess.run([sys.executable, "-c", RENAMED, str(MCWEB), self.name, *map(str, arguments)],
                              env=os.environ | {"MCWEB_SLOT": self.slot}, capture_output=True, text=True)

    def join(self, cell, mods, seconds=240):
        wait_for_room(170)
        loader, version = cell.split("-", 1)
        run = self.mcweb("play", version, loader, *mods, "--lock", "--chunks", 8, "--join", f"127.0.0.1:{port(cell)}", "--wait", seconds)
        if run.returncode or "still starting" in run.stdout:
            print(f"{self.name}:", (run.stdout + run.stderr).strip()[-500:], flush=True)

    def shot(self, name):
        self.mcweb("shot", self.pictures / f"{name}-{self.name}.png")

    def alarms(self):
        log = pathlib.Path(json.loads(self.mcweb("status").stdout)["log"])
        return [f"{self.name}: {line[:220]}" for line in log.read_text(errors="replace").splitlines() if ALARM.search(line) and not NOISE.search(line)][:5]
