"""The real game played through mcweb: commands typed, answers read in its log."""
import json
import pathlib
import re
import shutil
import sys
import tempfile
import time

from lib.cells import ROOT
from lib.launch import ALARM, NOISE, mcweb, wait_for_room
from lib.saved import SavedGame

REFUSED = re.compile(r"CHAT\].*<--\s?\[")


class Game(SavedGame):
    def __init__(self, cell, pictures, others, jars="build/jars"):
        self.pictures = pictures
        pictures.mkdir(parents=True, exist_ok=True)
        self.loader, self.version = cell.split("-", 1)
        jar = next((ROOT / jars).glob(f"boundlesscosmos-{cell}-*.jar"))
        self.mods = [str(jar), *others]
        self.failed = []

    def start(self, *options):
        wait_for_room(170)
        out = mcweb("play", self.version, self.loader, *self.mods, "--lock", "--chunks", 8, "--world", "normal", *options)
        print(out.strip().splitlines()[-1], flush=True)
        self.log = pathlib.Path(json.loads(mcweb("status"))["log"])
        # The first frames are slow: keys typed then may open another screen, closed before the next try.
        for _ in range(20):
            if self.answered("{}", 3):
                return
            mcweb("key", "Escape")
        sys.exit("the game never answered")

    def text(self):
        return self.log.read_text(errors="replace")

    def say(self, *commands):
        """Keys repeat or get lost when the machine is busy: a batch with a command the game did not understand is typed again."""
        for _ in range(3):
            mark = len(self.text())
            self.type(*commands)
            heard = self.answered("{}", 20)
            if heard and not REFUSED.search(self.text()[mark:]):
                return
            if not heard:
                mcweb("key", "Escape")

    def type(self, *commands):
        for command in commands:
            mcweb("key", "KeyT")
            time.sleep(0.35)
            mcweb("type", "/" + command)
            time.sleep(0.1)
            mcweb("key", "Enter")
            time.sleep(0.15)

    def answered(self, command, seconds):
        """Runs "say" through a command; true once the server has answered, so everything typed before it is done."""
        mark = f"mark-{time.monotonic_ns()}"
        self.type(command.replace("{}", f"say {mark}"))
        limit = time.monotonic() + seconds
        while time.monotonic() < limit:
            if re.search(rf"\] {mark}", self.text()):
                return True
            time.sleep(0.1)
        return False

    def reopen(self):
        """Stops the closed game and opens the same world again, even when another session took the folder it was in."""
        with tempfile.TemporaryDirectory(prefix="boundlesscosmos-") as aside:
            first, name = self.folder(), self.world().name
            kept = shutil.copytree(self.world(), pathlib.Path(aside) / name)
            mcweb("stop")
            for _ in range(5):
                self.start()
                now = self.folder()
                if now == first:
                    return
                mcweb("stop")
                shutil.rmtree(now / "saves" / name, ignore_errors=True)
                shutil.copytree(kept, now / "saves" / name)
                first = now
        sys.exit("the folder of the game kept changing")

    def closes(self, mark):
        """Waits for the world to be saved: 20 seconds to begin, 100 more once it has begun."""
        stopping, limit = False, time.monotonic() + 20
        while time.monotonic() < limit:
            if "Stopping server" in self.text()[mark:]:
                if self.is_closed():
                    return True
                if not stopping:
                    stopping, limit = True, time.monotonic() + 100
            time.sleep(0.2)
        return False

    def leave(self):
        """Save and quit, at the end of the pause menu: closing the game from outside would lose the last scene."""
        mark = len(self.text())
        for tabs in (2, 1, 2, 1):  # the OAS button may come after it; a wrong screen is left by the next Escape
            mcweb("key", "Escape")
            time.sleep(1)
            for _ in range(tabs):
                mcweb("key", "ShiftLeft", "Tab")
            mcweb("key", "Enter")
            if self.closes(mark):
                return
        mcweb("shot", self.pictures / "leave.png")
        print("FAIL leave: the world was not closed", flush=True)
        print(*self.text()[-3000:].splitlines(), sep="\nLOG  ", flush=True)
        self.failed.append("leave")

    def view(self, name, *commands):
        for command in commands:
            self.say(command)
            if command.startswith("tp "):
                time.sleep(3)  # nothing is placed in a cube that is not loaded yet
        if not self.answered("{}", 30):
            print(f"FAIL {name}: no answer", flush=True)
            self.failed.append(name)
        time.sleep(1.5)
        mcweb("shot", self.pictures / f"{name}.png")

    def check(self, name, condition):
        kept = any(self.answered(f"execute {condition} run {{}}", 3) for _ in range(3))
        print(f"{'OK  ' if kept else 'FAIL'} {name}: {condition}", flush=True)
        if not kept:
            self.failed.append(condition)

    def alarms(self):
        lines = [line for line in self.text().splitlines() if ALARM.search(line) and not NOISE.search(line)]
        for line in lines[:8]:
            print("LOG ", line[:260], flush=True)
        if lines:
            self.failed.append("log")
