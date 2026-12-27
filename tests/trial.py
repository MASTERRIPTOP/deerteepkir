"""The owner's crash on a real dedicated server, without the fix and with it.   python3 tests/trial.py FOLDER_OF_THE_SERVER FIX.jar"""
import glob
import os
import queue
import re
import shutil
import subprocess
import sys
import threading
import time

D, FIX = sys.argv[1], sys.argv[2]
BAD = []


def ck(name, ok, seen=""):
    print(("ok: " if ok else "WRONG: ") + name + ("" if ok else " | %s" % str(seen)[:1500]), flush=True)
    if not ok:
        BAD.append(name)


class Server:
    def __init__(self, *flags):
        self.p = subprocess.Popen(["java", "-Xmx4G", *flags, "-jar", "fabric-server-launch.jar", "nogui"], cwd=D, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, encoding="utf-8", errors="replace")
        self.q, self.log = queue.Queue(), []
        threading.Thread(target=self._read, daemon=True).start()

    def _read(self):
        for l in self.p.stdout:
            self.log.append(l.rstrip("\n"))
            self.q.put(l)
        self.q.put(None)

    def until(self, what, seconds):
        """The line that has it, or None: the time is up or the server is gone."""
        end = time.time() + seconds
        while time.time() < end:
            try:
                l = self.q.get(timeout=max(0.05, end - time.time()))
            except queue.Empty:
                return None
            if l is None:
                return None
            if re.search(what, l):
                return l.strip()
        return None

    def say(self, line):
        self.p.stdin.write(line + "\n")
        self.p.stdin.flush()

    def ask(self, line, what, seconds=20):
        while not self.q.empty():
            self.q.get()
        self.say(line)
        return self.until(what, seconds)

    def alive(self):
        return self.p.poll() is None and self.ask("list", "There are \\d+ of a max", 25) is not None

    def stop(self):
        if self.p.poll() is None:
            self.say("stop")
            try:
                self.p.wait(60)
            except subprocess.TimeoutExpired:
                self.p.kill()
        return self.p.returncode


def crash():
    f = sorted(glob.glob(D + "/crash-reports/crash-*.txt"), key=os.path.getmtime)
    return open(f[-1], encoding="utf-8").read() if f else ""


def forget():
    shutil.rmtree(D + "/crash-reports", ignore_errors=True)


def fix(on):
    p = D + "/mods/monolith-fix.jar"
    if on:
        shutil.copy(FIX, p)
    elif os.path.exists(p):
        os.remove(p)


JET = "monolith_f35b:f35b"
print("==== as it is on the owner's server: two aircraft side by side", flush=True)
fix(False)
s = Server()
ck("the server is up", s.until(r"Done \(", 240), s.log[-20:])
s.say("forceload add -32 -32 48 48")
time.sleep(5)
s.say("summon %s 0 -60 0 {damage:0.99d}" % JET)
s.say("summon %s 11 -60 0 {damage:1.2d}" % JET)
ck("the server falls", s.until(r"crash report has been saved", 60), s.log[-20:])
s.p.wait(60)
c = crash()
ck("and it is the owner's crash: the same error in the same place", "java.lang.StackOverflowError: Ticking entity" in c and "AircraftEntity.explode" in c and "AircraftEntity.method_64397" in c, c[:1500])
print("\n".join(l for l in c.splitlines() if re.search("Entity Type|Exact location", l)))
forget()
print("==== started again: the world was saved like that", flush=True)
s = Server()
ck("it falls again as soon as the place is loaded", s.until(r"crash report has been saved", 240), s.log[-20:])
s.p.wait(60)
forget()
print("==== with the fix, the same world", flush=True)
fix(True)
s = Server()
ck("the server is up", s.until(r"Done \(", 240), s.log[-20:])
time.sleep(25)
ck("and stays up", s.alive() and not crash(), s.log[-25:])
ck("it says what it has done", any("saved in the middle of its explosion" in l for l in s.log), s.log[-10:])
n = s.ask("execute if entity @e[type=%s]" % JET, "Test passed|Test failed|count")
ck("both aircraft are still there", n and "2" in n, n)
print(n, "|", s.ask("execute as @e[type=%s,limit=1] run data get entity @s damage" % JET, "has the following entity data"), flush=True)
print("==== the circle itself: one is shot down beside the other", flush=True)
s.say("kill @e[type=%s]" % JET)
time.sleep(2)
s.say("summon %s 0 -60 0 {damage:0.99d}" % JET)
s.say("summon %s 11 -60 0 {damage:0.99d}" % JET)
time.sleep(2)
s.say("damage @e[type=%s,limit=1,sort=nearest] 300 minecraft:generic" % JET)
time.sleep(8)
ck("the server lives", s.alive() and not crash(), s.log[-25:])
n = s.ask("execute if entity @e[type=%s]" % JET, "Test passed|Test failed|count")
ck("both have gone up, each once", n and "failed" in n, n)
print("==== five in a row, each badly hurt", flush=True)
for i in range(5):
    s.say("summon %s %d -60 0 {damage:0.995d}" % (JET, i * 9 - 18))
time.sleep(2)
s.say("damage @e[type=%s,limit=1,sort=nearest] 300 minecraft:generic" % JET)
time.sleep(8)
ck("the server lives through a chain", s.alive() and not crash(), s.log[-25:])
print("==== two flags side by side", flush=True)
s.say("summon monolith_f35b:garrison 0 -60 20")
s.say("summon monolith_f35b:garrison 1.7 -60 20")
time.sleep(2)
s.say("damage @e[type=monolith_f35b:garrison,limit=1,sort=nearest] 5000 minecraft:generic")
time.sleep(4)
ck("the server lives", s.alive() and not crash(), s.log[-25:])
ck("nothing had to be held", not any("rests for" in l for l in s.log), [l for l in s.log if "rests for" in l][:3])
ck("it stops as it should", s.stop() == 0, s.log[-5:])
forget()
print("==== the net below: the circle is let loose on purpose", flush=True)
s = Server("-Dmonolith.fix.circle=true")
ck("the server is up", s.until(r"Done \(", 240), s.log[-20:])
s.say("kill @e[type=%s]" % JET)
time.sleep(2)
s.say("summon %s 0 -60 0 {damage:0.9999d}" % JET)
s.say("summon %s 11 -60 0 {damage:0.9999d}" % JET)
time.sleep(1)
s.say("summon minecraft:tnt 5 -60 4 {fuse:10}")
time.sleep(10)
ck("the error is held and the server lives", s.alive() and any("rests for" in l for l in s.log) and not crash(), s.log[-25:])
ck("it is written down", bool(glob.glob(D + "/crash-reports/held-*.txt")), os.listdir(D))
print("\n".join(l for l in s.log if "rests for" in l)[:600])
s.stop()
print("\n%s" % ("TRIAL ALL RIGHT" if not BAD else "TRIAL WRONG: " + "; ".join(BAD)), flush=True)
sys.exit(len(BAD))
