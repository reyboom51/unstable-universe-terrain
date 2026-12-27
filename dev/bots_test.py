"""Smoke test for the bots add-on, run against a dev server that has the real VexBot installed."""
import os, re, socket, struct, sys, time

def recv(s, n):
    b = b""
    while len(b) < n:
        c = s.recv(n - len(b))
        if not c:
            raise EOFError
        b += c
    return b

def packet(s, rid, typ, body):
    data = struct.pack("<ii", rid, typ) + body.encode() + b"\0\0"
    s.sendall(struct.pack("<i", len(data)) + data)
    return recv(s, struct.unpack("<i", recv(s, 4))[0])[8:-2].decode(errors="replace")

for _ in range(300):
    try:
        s = socket.create_connection(("127.0.0.1", 25576), timeout=120)
        break
    except OSError:
        if os.path.exists("bots-server.exited"):
            sys.exit("the server stopped before it was ready")
        time.sleep(2)
else:
    sys.exit("rcon never came up")
packet(s, 1, 3, "test")

def cmd(c):
    out = packet(s, 2, 2, c)
    print(f"> {c}\n  {out}", flush=True)
    return out

results = {}
def check(label, value):
    results[label] = bool(value)

def group_count(name):
    m = re.search(name + r": (\d+)/(\d+)", cmd("unstablebots status"))
    return (int(m[1]), int(m[2])) if m else (0, -1)

def passed(c):
    return "passed" in cmd(c).lower()

def until(f, seconds):
    for _ in range(seconds // 2):
        if f():
            return True
        time.sleep(2)
    return bool(f())

def log_has(text):
    return text in open("bots-server.log", errors="replace").read()

def pos(name):
    return re.findall(r"(-?[\d.]+)d", cmd(f"data get entity {name} Pos"))

def tester(x, z):
    # A VexBot bot the add-on does not own counts as a real player.
    if not passed("execute if entity Tester"):
        cmd(f"vexbot spawn Tester {x} -60 {z}")
        until(lambda: passed("execute if entity Tester"), 20)
    cmd("effect give Tester minecraft:resistance infinite 4 true")
    cmd(f"tp Tester {x} -60 {z} 180 40")

cmd("difficulty normal")
check("spawn_mobs rule", "false" in cmd("gamerule minecraft:spawn_mobs false"))
check("mob_griefing rule in README", "false" in cmd("gamerule minecraft:mob_griefing false"))
cmd("vexbot settings leavewhenempty off")
cmd("forceload add -64 -64 64 64")
cmd("forceload add 2950 -50 3050 50")
time.sleep(5)
cmd("vexbot version")
check("start", "Bots are on" in cmd("execute positioned 0 -60 0 run unstablebots start"))
cmd("unstablebots withers 2")
time.sleep(4)
check("nobody near means no bots", group_count("spawn")[0] == 0)
tester(0, 0)
check("spawn has bots", until(lambda: group_count("spawn")[0] >= 4, 30))
before = pos("Tomas_")
check("wither at spawn", until(lambda: passed("execute if entity @e[type=wither,tag=unstablebots_wither]"), 40))
check("bot walks", until(lambda: len(pos("PimPim")) == 3 and log_has("PimPim") and pos("Tomas_") != before, 30))
cmd("unstablebots withers 0")
time.sleep(2)
check("withers removed", not passed("execute if entity @e[type=wither]"))

cmd("execute positioned 3000 -60 0 run unstablebots place lakerek_temple")
cmd("setblock 3000 -60 18 minecraft:bell")
tester(3000, 20)
check("spawn bots left", until(lambda: group_count("spawn")[0] == 0, 20))
check("temple full", until(lambda: group_count("lakerek_temple")[0] == 2, 30))
check("Lakerek geared", until(lambda: passed("execute if items entity Lakerek armor.chest minecraft:netherite_chestplate"), 10))
home = pos("Lakerek")
time.sleep(5)
check("Lakerek waits", home == pos("Lakerek"))
cmd("vexbot look Tester 3000 -59 18")
time.sleep(1)
cmd("vexbot control Tester use once")
cmd("vexbot control Tester use")
check("bell wakes Lakerek", until(lambda: log_has("who woke me up"), 10))
time.sleep(8)
check("Lakerek goes for the ringer", home != pos("Lakerek"))
cmd("kill Lakerek")
check("thunder line", until(lambda: log_has("you should not have done that"), 10))
time.sleep(12)
check("Lakerek stays dead", group_count("lakerek_temple")[0] <= 1)

cmd("unstablebots place bandits 3000 200 0")
tester(3000, 0)
cmd("effect clear Tester")
check("bandits present", until(lambda: group_count("bandits")[0] >= 3, 30))
def hurt():
    m = re.search(r"([\d.]+)f", cmd("data get entity Tester Health"))
    return (m and float(m[1]) < 20) or log_has("Tester was slain")
check("bandits hurt the player", until(hurt, 40))
cmd("vexbot kill Tester")
cmd("unstablebots place bandits 0 -60 3000")
cmd("unstablebots place pirate_city 3000 200 0")
time.sleep(3)
tester(3000, 0)
check("pirates present", until(lambda: group_count("pirate_city")[0] >= 4, 30))
cmd("vexbot kill Tester")
cmd("unstablebots stop")
time.sleep(4)
check("stop clears bots", all(int(n) == 0 for n in re.findall(r": (\d+)/", cmd("unstablebots status"))))
print("RESULTS", results, flush=True)
cmd("stop")
sys.exit(0 if all(results.values()) else 1)
