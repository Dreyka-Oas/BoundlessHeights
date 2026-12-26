"""A dedicated server driven through its console, and what a run found."""
import queue
import re
import subprocess
import threading
import time


class Server:
    def __init__(self, command, folder, log, old):
        self.old = old  # 1.20.1: no "tick sprint", no condition written inside a command
        self.lines, self.queue = [], queue.Queue()
        self.process = subprocess.Popen(command, cwd=folder, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                        stderr=subprocess.STDOUT, text=True, errors="replace")
        self.log = open(log, "w")
        threading.Thread(target=self.read, daemon=True).start()

    def read(self):
        for line in self.process.stdout:
            self.log.write(line)
            self.log.flush()
            self.lines.append(line)
            self.queue.put(line)
        self.queue.put(None)

    def wait(self, pattern, timeout):
        end = time.time() + timeout
        while time.time() < end:
            try:
                line = self.queue.get(timeout=max(0.01, end - time.time()))
            except queue.Empty:
                return None
            if line is None:
                return None
            if re.search(pattern, line):
                return line
        return None

    def say(self, command):
        self.unread = True
        self.process.stdin.write(command + "\n")
        self.process.stdin.flush()

    def ask(self, command, pattern, timeout=30):
        if getattr(self, "unread", False):
            # The answer of a command said before, an error for example, must not be read as the answer of this one.
            self.say("list")
            self.wait(r"players online", timeout)
        while not self.queue.empty():
            self.queue.get()
        self.say(command)
        self.unread = False
        return self.wait(pattern, timeout)

    def passes(self, condition):
        return "passed" in (self.ask(f"execute {condition}", r"Test (passed|failed)|<--\[HERE\]|not loaded|Incorrect") or "")

    def block(self, place, block, world="overworld"):
        return self.passes(f"in minecraft:{world} if block {' '.join(map(str, place))} {block}")

    def put(self, place, block, world="overworld"):
        answer = self.ask(f"execute in minecraft:{world} run setblock {' '.join(map(str, place))} {block}", r"Changed the block|Could not set|<--\[HERE\]|not loaded|out of")
        return "Changed" in (answer or "")

    def ticks(self, count):
        """Lets game time pass, as fast as the machine can."""
        if self.old:
            time.sleep(count / 20 + 0.5)
            return
        self.ask(f"tick sprint {count}", r"Sprint completed", 120)

    def soon(self, condition, seconds=180):
        """Far land loads in real time, however fast the game time passes: asks again until it holds."""
        end = time.time() + seconds
        while not condition():
            if time.time() > end:
                return False
            self.ticks(20)
            time.sleep(0.2)
        return True

    def stop(self):
        if self.process.poll() is None:
            try:
                self.say("stop")
                self.process.wait(90)
            except Exception:
                self.process.kill()


def alarms(lines):
    return ["log: " + line.strip()[:220] for line in lines if re.search(r"/(ERROR|FATAL)\]|Exception|Mixin.*fail", line) and "No SystemInfoProvider" not in line][:6]


class Report:
    """The checks of a run, those that hold and those that do not; loud = each one printed as it comes."""

    def __init__(self, loud=False):
        self.loud, self.done, self.bad = loud, [], []

    def __call__(self, name, good):
        if self.loud:
            print(f"{'OK  ' if good else 'FAIL'} {name}", flush=True)
        (self.done if good else self.bad).append(name)
