"""Where the running game keeps its worlds."""
import fcntl
import json
import pathlib
import re

from lib.launch import mcweb


class SavedGame:
    def folder(self):
        """Where the running game keeps its settings and worlds."""
        slot = re.search(r"slot(\d+)", json.loads(mcweb("status"))["log"])
        markers = (pathlib.Path.home() / ".local/share/mcweb/instances").glob("*/.mcweb-slot")
        return next(marker.parent for marker in markers if marker.read_text() == (slot[1] if slot else "0"))

    def world(self):
        return max((self.folder() / "saves").glob("*/session.lock"), key=lambda file: file.stat().st_mtime).parent

    def is_closed(self):
        """The game holds a lock on the world until everything is saved; the last line of its log depends on the version."""
        with open(self.world() / "session.lock", "r+b") as lock:
            try:
                fcntl.lockf(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
            except OSError:
                return False
        return True
