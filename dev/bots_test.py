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

cmd("difficulty normal")
cmd("forceload add -64 -64 64 64")
cmd("forceload add 2950 -50 3050 50")
time.sleep(10)
cmd("vexbot version")
check("start", "Bots are on" in cmd("execute positioned 0 -60 0 run unstablebots start"))
cmd("unstablebots withers 2")
time.sleep(5)
check("nobody near means no bots", group_count("spawn")[0] == 0)
# A VexBot bot the add-on does not own counts as a real player.
cmd("vexbot spawn Tester 0 -60 0")
cmd("effect give Tester minecraft:resistance infinite 4 true")
time.sleep(12)
check("spawn has bots", group_count("spawn")[0] >= 3)
time.sleep(32)
check("wither at spawn", passed("execute if entity @e[type=wither,tag=unstablebots_wither]"))
cmd("unstablebots withers 0")
time.sleep(2)
check("withers removed", not passed("execute if entity @e[type=wither]"))
cmd("execute positioned 3000 -60 0 run unstablebots place lakerek_temple")
cmd("tp Tester 3000 -60 6")
time.sleep(15)
check("spawn bots left", group_count("spawn")[0] == 0)
g = group_count("lakerek_temple")
check("temple full", g[0] == g[1])
check("Lakerek geared", passed("execute if items entity Lakerek armor.chest minecraft:netherite_chestplate"))
cmd("execute as Lakerek at @s run tp @s ~ ~ ~")
cmd("execute positioned 3000 -60 0 run unstablebots place bandits")
cmd("effect clear Tester")
cmd("data get entity Tester Health")
time.sleep(30)
g = group_count("bandits")
check("bandits present", g[0] >= 3)
hurt = cmd("data get entity Tester Health")
m = re.search(r"([\d.]+)f", hurt)
check("bandits hurt or killed the player", m is None or float(m[1]) < 20)
cmd("vexbot kill Tester")
cmd("unstablebots stop")
time.sleep(3)
check("stop clears bots", all(int(n) == 0 for n in re.findall(r": (\d+)/", cmd("unstablebots status"))))
print("RESULTS", results, flush=True)
cmd("stop")
sys.exit(0 if all(results.values()) else 1)
