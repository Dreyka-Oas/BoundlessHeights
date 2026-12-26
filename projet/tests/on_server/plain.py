"""The world opened by the plain game."""
from lib.console import Server
from lib.launch import wait_for_room
from on_server.builds import BUILDS


def free_land(server, check):
    """The plain game refuses to open a world told to keep land loaded past 30 million blocks, and its own "remove all"
    can leave one behind."""
    for _ in range(5):
        server.ask("forceload remove all", "no longer|No chunks|Unmarked")
        if "No force loaded" in (server.ask("forceload query", r"force loaded chunk") or ""):
            return
    check("forceload remove all leaves no chunk", False)


def without_the_mod(command, folder, old, check):
    """Opens the world in the plain game, then with the mod again: nothing built may be lost."""
    jar = next((folder / "mods").glob("boundlesscosmos-*.jar"))
    aside = folder / jar.name

    def visit(name, blocks):
        wait_for_room(250)
        server = Server(command, folder, folder / f"{name.replace(' ', '-')}.log", old)
        try:
            check(f"{name}: starts", server.wait(r"Done \(", 300))
            server.ask("forceload add 0 0 31 31", r"force loaded|Marked")
            for place in blocks:
                check(f"{name}: block at {place[1]}", server.soon(lambda: server.block(place, "minecraft:gold_block"), 20))
        finally:
            server.stop()
        return server.lines

    jar.replace(aside)
    lines = visit("without the mod", [place for place in BUILDS if -64 <= place[1] < 320])
    aside.replace(jar)
    return lines + visit("with the mod again", BUILDS)
