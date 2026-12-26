"""A dedicated server that the games of real players join."""
import re
import sys
import time

from lib.cells import port
from lib.console import Server
from lib.launch import wait_for_room
from lib.setup import prepare, settings_file


def start(cell, name, with_mod=True):
    command, folder, old = prepare(cell)
    if not with_mod:
        for jar in (folder / "mods").glob("boundlesscosmos-*.jar"):
            jar.unlink()
    running = Server(command, folder, folder / f"{name}.log", old)
    if not running.wait(r"Done \(", 300):
        running.stop()
        sys.exit(f"{name}: the server does not start")
    return running, folder


def widths(s, folder, player, check):
    """The width in the settings wins over server.properties (4 chunks), both ways, while the server runs."""
    s.ask(f"tp {player.name} 9000 200 9000", "Teleported")
    near, far = "if loaded 9000 200 9032", "if loaded 9000 200 9136"
    check("width of the server by default", s.soon(lambda: s.passes(near)) and not s.passes(far))
    file = settings_file(folder)
    values = file.read_text()
    for width, name, wanted in (10, "wider", True), (2, "narrower", False):
        file.write_text(re.sub(r'"viewWidth": *\d+', f'"viewWidth": {width}', values))
        start_time = time.time()
        check(f"{name} from the settings", s.soon(lambda: s.passes(far) == wanted))
        print(f"     {name}: {time.time() - start_time:.0f} s", flush=True)


def without_mod_is_refused(cell, player, check):
    s, _ = start(cell, "refused")
    try:
        for name, kind in ("plain", "vanilla"), ("loader-only", cell.split("-", 1)[0]):
            mark = len(s.lines)
            wait_for_room(170)
            run = player.mcweb("play", cell.split("-", 1)[1], kind, "--lock", "--join", f"127.0.0.1:{port(cell)}", "--wait", 60)
            player.shot(f"4-refused-{name}")
            text = "".join(s.lines[mark:])
            refused = re.search(r"lost connection|[Dd]isconnect", text) and "joined the game" not in text
            check(f"{name} game turned away", refused)
            if not refused:
                print((run.stdout + run.stderr).strip()[-500:], flush=True)
            player.mcweb("stop")
    finally:
        player.mcweb("stop")
        s.stop()


def server_without_mod(cell, player, jar, check):
    s, _ = start(cell, "plain-server", with_mod=False)
    try:
        player.join(cell, [jar])
        check("game with the mod joins a server without it", s.soon(lambda: s.passes(f"if entity {player.name}")))
        s.ask(f"gamemode creative {player.name}", "game mode")
        s.ask(f"tp {player.name} 8 200 0 0 20", "Teleported")
        s.ticks(40)
        s.ask("fill 0 199 0 16 199 16 minecraft:quartz_block", "filled")
        s.put((8, 200, 8), "minecraft:gold_block")
        time.sleep(3)
        player.shot("5-plain-server")
        s.ticks(100)
        check("and stays there", s.passes(f"if entity {player.name}"))
        for line in player.alarms():
            if "vanilla server" not in line:
                check(line, False)
    finally:
        player.mcweb("stop")
        s.stop()
