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
    """Bots here and bots expected. A place that is off with nobody left counts (0, 0), an unknown one (0, -1)."""
    out = cmd("unstablebots status")
    m = re.search(r"\b" + name + r" (?:ON|off): (\d+)/(\d+)", out)
    if m:
        return int(m[1]), int(m[2])
    return (0, 0) if re.search(r"Off: .*\b" + name + r"\b", out) else (0, -1)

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

def health():
    m = re.search(r"([\d.]+)f", cmd("data get entity Tester Health"))
    return float(m[1]) if m else 0.0

cmd("difficulty normal")
cmd("gamerule minecraft:spawn_mobs false")
cmd("gamerule minecraft:mob_griefing false")
cmd("gamerule minecraft:natural_health_regeneration false")
cmd("vexbot settings leavewhenempty off")
cmd("vexbot version")
check("unplaced place is refused", "don't know where" in cmd("unstablebots enable mafiacity"))
check("unknown place explains", "make it with" in cmd("unstablebots enable nowhere"))
cmd("unstablebots place spawn 0 -60 0")
time.sleep(3)
check("nothing on by itself", group_count("spawn")[0] == 0)
cmd("unstablebots withers 0")
check("enable", "spawn is on" in cmd("unstablebots enable spawn"))
check("fills with nobody near", until(lambda: group_count("spawn")[0] == 6, 40))
# the wither would really kill some of them, and the headcount checks below need all six
cmd("effect give @a minecraft:resistance infinite 4 true")
cmd("unstablebots withers 1")
check("wither at spawn", until(lambda: passed("execute if entity @e[type=wither,tag=unstablebots_wither]"), 40))
cmd("unstablebots withers 0")
time.sleep(2)
check("withers removed", not passed("execute if entity @e[type=wither]"))

# far away, spelled without the underscore, no chunks loaded there
cmd("unstablebots place mafia_city 3000 -60 0")
check("enable by plain name", "mafia_city is on" in cmd("unstablebots enable mafiacity"))
check("far place fills", until(lambda: group_count("mafia_city")[0] == 4, 60))
time.sleep(3)
check("chunks let go", "No force loaded" in cmd("forceload query"))
tester(3000, 0)
cmd("effect clear Tester")
time.sleep(20)
check("nobody attacks first", health() == 20)
check("spawn bots stayed", group_count("spawn")[0] == 6)
before = pos("MafiaGold")
check("bot walks", until(lambda: pos("MafiaGold") != before, 50))
check("hit one", "Applied" in cmd("damage ashswagg 1 minecraft:player_attack by Tester"))
check("they fight back", until(lambda: health() < 20, 30))
cmd("vexbot kill Tester")
check("disable", "mafia_city is off" in cmd("unstable disable mafiacity"))
check("only that place left", until(lambda: group_count("mafia_city")[0] == 0, 10) and group_count("spawn")[0] == 6)

# a place of our own, in the Nether, placed in mid-air above a closed room's floor
nether = "execute in minecraft:the_nether run "
cmd(nether + "forceload add -16 -16 16 16")
until(lambda: "That position is not loaded" not in cmd(nether + "fill -9 99 -9 9 99 9 stone"), 60)
cmd(nether + "fill -9 100 -9 9 106 9 air")
cmd(nether + "fill -9 107 -9 9 107 9 stone")
check("bad name refused", "Pick another name" in cmd("unstablebots place all 0 0 0"))
check("new place made", "Made my_base at 0 105 0 in the_nether with 4 people" in cmd(nether + "unstablebots place my_base 0 105 0"))
check("size", "up to 6 blocks" in cmd("unstablebots size mybase 6"))
check("fewer people", "has 2 people" in cmd("unstablebots people my_base 2"))
check("add someone", "lives in my_base" in cmd("unstablebots add my_base Rook_7 guard iron"))
check("name taken elsewhere", "already lives in lakerek_temple" in cmd("unstablebots add my_base lakerek"))
cmd("unstablebots enable my_base")
check("new place fills", until(lambda: group_count("my_base") == (3, 3), 40))
time.sleep(3)
check("on the floor in the Nether", passed(nether + "execute positioned 0 100 0 if entity @a[name=Rook_7,distance=..12]")
      and pos("Rook_7")[1] == "100.0")
check("new bot geared", passed("execute if items entity Rook_7 armor.chest minecraft:iron_chestplate"))
cmd("execute in minecraft:overworld run tp Rook_7 0 -60 0")
check("comes home from another dimension", until(lambda: passed(nether + "execute positioned 0 100 0 if entity @a[name=Rook_7,distance=..12]"), 10))
check("remove someone", "left my_base" in cmd("unstablebots remove my_base Rook_7"))
check("gone from the world", until(lambda: not passed("execute if entity Rook_7"), 10) and group_count("my_base") == (2, 2))
check("built-in place kept", "comes with the mod" in cmd("unstablebots delete spawn"))
cmd("unstablebots reload")
check("survives a reload", until(lambda: group_count("my_base") == (2, 2), 40))
check("delete", "my_base is gone" in cmd("unstablebots delete my_base") and group_count("my_base")[1] == -1)
cmd(nether + "forceload remove all")

cmd("unstablebots place lakerek_temple 0 -60 3000")
cmd("unstablebots enable lakerek_temple")
check("temple full", until(lambda: group_count("lakerek_temple")[0] == 2, 40))
cmd("setblock 0 -60 3018 minecraft:bell")
tester(0, 3020)
check("Lakerek geared", until(lambda: passed("execute if items entity Lakerek armor.chest minecraft:netherite_chestplate"), 10))
cmd("vexbot look Tester 0 -59 3018")
time.sleep(1)
cmd("vexbot control Tester use once")
check("bell wakes Lakerek", until(lambda: log_has("who woke me up"), 10))
home = pos("Lakerek")
time.sleep(6)
check("the bell alone starts no fight", home == pos("Lakerek"))
cmd("damage Lakerek 1 minecraft:player_attack by Tester")
check("Lakerek fights back", until(lambda: home != pos("Lakerek"), 15))
cmd("kill Lakerek")
check("thunder line", until(lambda: log_has("you should not have done that"), 10))
time.sleep(12)
check("Lakerek stays dead", group_count("lakerek_temple")[0] <= 1)
cmd("vexbot kill Tester")
cmd("unstable disable")
time.sleep(4)
out = cmd("unstablebots status")
check("disable clears everything", " ON" not in out and "/" not in out and "spawn" in out)
print("RESULTS", results, flush=True)
print("FAILED", [k for k, v in results.items() if not v], flush=True)
cmd("stop")
sys.exit(0 if all(results.values()) else 1)
