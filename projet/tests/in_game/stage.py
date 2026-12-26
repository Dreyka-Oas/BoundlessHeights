"""The game with checks that wait, and its settings."""
import json
import re
import time

from lib.game import Game
from lib.launch import mcweb
from lib.setup import DEFAULTS


class Play(Game):
    read = 0

    def holds(self, name, condition, seconds=20):
        limit = time.monotonic() + seconds
        kept = self.answered(f"execute {condition} run {{}}", 3)
        while not kept and time.monotonic() < limit:
            kept = self.answered(f"execute {condition} run {{}}", 3)
        print(f"{'OK  ' if kept else 'FAIL'} {name}", flush=True)
        if not kept:
            self.failed.append(name)
            mcweb("shot", self.pictures / f"fail-{re.sub('[^a-z]+', '-', name.lower())}.png")
            self.say(*(f"data get entity @s {field}" for field in ("Health", "Pos", "Air")))

    def logged(self, name, line, seconds=15):
        """True once the log says it, after the last time this was asked."""
        limit = time.monotonic() + seconds
        while not (found := re.search(line, self.text()[self.read:])) and time.monotonic() < limit:
            time.sleep(0.2)
        print(f"{'OK  ' if found else 'FAIL'} {name}", flush=True)
        if found:
            self.read += found.end()
        else:
            self.failed.append(name)

    def rule(self, value, *names):
        """The names of the rules changed over the versions: all are tried, the game refuses the wrong ones."""
        for _ in range(4):
            mark = len(self.text())
            self.type(*(f"gamerule {name} {value}" for name in names))
            self.answered("{}", 20)
            if re.search(rf"CHAT\] .*(?:{'|'.join(names)}).*{value}(?!.*<--)", self.text()[mark:]):
                return
        self.failed.append(f"rule {names[0]}")


def set_settings(game, **values):
    """Writes the settings of the running game, which reads them again by itself. One left out would keep its value."""
    file = game.folder() / "config/oas/boundlesscosmos/boundlesscosmos.json"
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(json.dumps(DEFAULTS | values))
    time.sleep(3)
