"""mcweb, which plays the real game in this box, and the room it needs."""
import pathlib
import re
import subprocess
import sys
import time

NOISE = re.compile(r"realms|credential|authlib|MinecraftClientHttp|profile|narrator|yggdrasil|session|Signature|telemetry|GL ERROR|@ Render|65547|user properties|verify authentication|wrapInCompletionException|key missing: DragonFight|SystemInfoProvider|update information|Expected (a com\.google\.gson\.JsonObject|BEGIN_OBJECT) but was|DnsContextFactory|implAddExportsOrOpens", re.I)
ALARM = re.compile(r"Missing metadata in pack mod:|Connected to a vanilla server|/ERROR\]|/FATAL\]|Exception|InvalidInjection|Mixin apply .*failed", re.I)


def mcweb(*arguments, check=True):
    for attempt in range(30):
        try:
            run = subprocess.run(["mcweb", *map(str, arguments)], capture_output=True, text=True)
            break
        except BlockingIOError:  # no room for one more program right now
            time.sleep(2)
    else:
        raise SystemExit("mcweb: no room to start it for a minute")
    if check and run.returncode:
        raise RuntimeError(f"mcweb {arguments[0]}: {(run.stdout + run.stderr)[-600:]}")
    return run.stdout


def wait_for_room(threads, seconds=900):
    """The box allows a fixed number of threads for everyone; going past it makes every program fail, not only ours."""
    group = pathlib.Path("/sys/fs/cgroup")
    most = (group / "pids.max").read_text().strip() if (group / "pids.max").exists() else "max"
    end = time.time() + seconds
    while most != "max" and int(most) - int((group / "pids.current").read_text()) < threads:
        if time.time() > end:
            sys.exit(f"no room for {threads} more threads in the box")
        time.sleep(3)
