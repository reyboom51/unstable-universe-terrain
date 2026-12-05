"""Smoke test: talks to the dev server over RCON, generates every region and fires test strikes."""
import socket, struct, sys, time

def connect():
    for _ in range(600):
        try:
            s = socket.create_connection(("127.0.0.1", 25575), timeout=600)
            return s
        except OSError:
            time.sleep(2)
    sys.exit("rcon never came up")

def packet(s, rid, typ, body):
    data = struct.pack("<ii", rid, typ) + body.encode() + b"\x00\x00"
    s.sendall(struct.pack("<i", len(data)) + data)
    ln = struct.unpack("<i", recv(s, 4))[0]
    resp = recv(s, ln)
    return resp[8:-2].decode(errors="replace")

def recv(s, n):
    b = b""
    while len(b) < n:
        c = s.recv(n - len(b))
        if not c:
            raise EOFError
        b += c
    return b

s = connect()
packet(s, 1, 3, "test")
n = [10]
def cmd(c):
    n[0] += 1
    out = packet(s, n[0], 2, c)
    print(f"> {c}\n  {out}", flush=True)
    return out

FAR = 12550821
zones = {
 "far_normal": FAR + 200, "far_floating": 12570200, "far_spikes": 12575200, "far_repeating": 12580200,
 "far_cherry": 12600200, "far_grasshills": 12630200, "far_sandhills": 12640200, "far_sand": 12642200,
 "far_grasschunks": 12650200, "far_chunks": 12800200, "far_decay": 12802300, "far_grid": 12803200,
}
for name, x in zones.items():
    cmd(f"forceload add {x} 0 {x + 32} 32")
cmd(f"forceload add 0 {-FAR - 200} 32 {-FAR - 168}")          # spokelands flowerfield
cmd(f"forceload add 0 {-FAR - 50200} 32 {-FAR - 50168}")      # wartsfield
cmd("forceload add 301000 0 301032 32")                       # great sea
cmd("forceload add 65000 0 65032 32")                         # amplified
cmd("forceload add 1000500 0 1000532 32")                     # mist
cmd("forceload add 12551180 -80 12551220 -60")                # orbital station 1
cmd("execute in minecraft:the_nether run forceload add 0 0 32 32")
cmd("execute in unstableuniverse:underworld run forceload add 0 0 64 64")
time.sleep(90)

results = {}
def check(label, c):
    out = cmd(c)
    results[label] = "passed" in out.lower()

check("station core", "execute if block 12551200 241 -72 minecraft:crying_obsidian")
check("station plate", "execute if block 12551200 242 -72 minecraft:oak_pressure_plate")
check("farlands bedrock", f"execute if block {FAR + 200} -64 0 minecraft:bedrock")
check("grid block", "execute unless block 12803200 0 0 minecraft:air")
check("grid gap", "execute if block 12803201 0 0 minecraft:air")
check("nether floor bedrock removed", "execute in minecraft:the_nether unless block 1 0 1 minecraft:bedrock")
check("underworld has no floor", "execute in unstableuniverse:underworld if block 5 0 5 minecraft:air")
for name, x in zones.items():
    cmd(f"execute positioned {x + 8} 0 8 run locate biome #minecraft:is_overworld")
cmd("execute positioned 301016 64 16 run locate biome minecraft:deep_ocean")
cmd("execute positioned 1000516 64 16 run locate biome minecraft:snowy_plains")

# strikes at spawn area
cmd("forceload add -16 -16 80 80")
time.sleep(10)
cmd("unstable strike stab 8 100 8")
cmd("unstable strike nuke 60 100 60")
time.sleep(15)
check("stab shaft reached deep", "execute if block 8 -40 8 minecraft:air")
cmd("execute if block 9 -40 8 minecraft:air")
cmd("execute if block 7 -40 8 minecraft:air")
check("nuke crater", "execute if block 60 50 60 minecraft:air")
cmd("unstable zones")
print("RESULTS", results, flush=True)
cmd("stop")
