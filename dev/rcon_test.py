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
 "far_hive": 12820200, "far_curtains": 12840200, "far_prism": 12860200, "far_overgrowth": 12880200,
 "far_roots": 12900200, "far_labyrinth": 12920200, "far_shatter": 12940200,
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
cmd("forceload add 2392 -2408 2408 -2392")                    # observatory
cmd("forceload add 12550500 290 12550540 310")                # threshold
cmd("forceload add 300990 490 301010 510")                    # drowned garden
cmd("forceload add 1000590 590 1000610 610")                  # frostspire
cmd("forceload add 12810960 -40 12811040 40")                # last city
cmd("forceload add 12589970 380 12590030 420")               # lakerek's temple
cmd("forceload add 12815590 -10 12815630 30")                # city of gods
cmd("forceload add 0 0 15 15")                               # cindercrest's lava
cmd("execute in unstableuniverse:sky run forceload add -16 -16 64 16")
cmd("execute in unstableuniverse:underworld run forceload add 380 380 420 420")
cmd("forceload add 12580380 -10 12580448 30")
time.sleep(120)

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
check("hive bedrock", "execute if block 12820200 -64 0 minecraft:bedrock")
check("labyrinth floor", "execute unless block 12920200 64 0 minecraft:air")
check("observatory chest has loot", "execute if data block 2404 117 -2396 LootTable")
check("threshold altar", "execute if block 12550521 77 300 minecraft:lodestone")
check("drowned garden is dry", "execute if block 301000 34 492 minecraft:air")
check("drowned garden chest has loot", "execute if data block 301005 34 505 LootTable")
check("frostspire chest has loot", "execute if data block 1000598 132 600 LootTable")
check("last city plaza", "execute if block 12811000 140 0 minecraft:gold_block")
check("sky harbor plaza", "execute in unstableuniverse:sky if block 0 170 0 minecraft:stone_bricks")
check("sky has no floor", "execute in unstableuniverse:sky if block 60 -64 10 minecraft:air")
check("ember keep chest has loot", "execute in unstableuniverse:underworld if data block 396 105 400 LootTable")
check("ember keep guards", "execute in unstableuniverse:underworld positioned 400 97 403 if entity @e[type=wither_skeleton,distance=..20]")
check("temple bell", "execute if block 12590000 75 408 minecraft:bell")
check("temple chest has loot", "execute if data block 12590006 75 382 LootTable")
check("city of gods floor", "execute unless block 12815600 150 20 minecraft:air")
results["lava at spawn"] = "Successfully" in cmd("fill 0 50 0 5 150 5 minecraft:lava replace minecraft:lava strict") or any("passed" in cmd(f"execute if block 2 {y} 2 minecraft:lava").lower() for y in range(55, 150))
cmd("unstable people")
results["option changes"] = "now on" in cmd("unstable set death_roar 1")
results["bad option refused"] = "Unknown" in cmd("unstable set nonsense 1")
cmd("unstable settings")

# build importer, with files written by dev/make_builds.py
for f in ("test build.litematic", "test.schem", "broken.litematic"):
    cmd(f'unstable build place "{f}" 12580408 100 8' if "schem" not in f else f'unstable build place "{f}" 12580440 100 8')
time.sleep(10)
cmd("unstable build list")
def block(label, x, y, z, what): check(label, f"execute if block {x} {y} {z} {what}")
# 40 x 20 x 30 box from a region with negative sizes: corner is centre - size / 2
X, Y, Z = 12580408 - 20, 100, 8 - 15
block("litematic first block", X, Y, Z, "minecraft:gold_block")
block("litematic last block", X + 39, Y + 19, Z + 29, "minecraft:diamond_block")
for i in (1, 7, 13, 20): block(f"litematic packed block {i}", X + i, Y + 3, Z + 5, f"minecraft:{['white','orange','magenta','light_blue','yellow','lime','pink'][i % 7]}_wool")
block("old block name updated", X + 5, Y + 1, Z + 5, "minecraft:short_grass")
block("block direction kept", X + 6, Y + 1, Z + 5, "minecraft:oak_log[axis=x]")
check("chest contents kept", f'execute if items block {X + 7} {Y + 1} {Z + 5} container.4 minecraft:emerald')
block("command block is placed", X + 8, Y + 1, Z + 5, "minecraft:command_block")
results["command block is empty"] = "say" not in cmd(f"data get block {X + 8} {Y + 1} {Z + 5} Command")
block("schem first block", 12580440 - 1, 100, 8 - 1, "minecraft:gold_block")
block("schem log", 12580440, 100, 8 - 1, "minecraft:oak_log[axis=z]")
block("schem last block", 12580440, 101, 8 + 1, "minecraft:diamond_block")
results["missing build refused"] = "no build called" in cmd('unstable build place "nope.schem"')
results["too tall refused"] = "Reading" in cmd('unstable build place "test build.litematic" 0 310 0')

# scarcity options: look at new land with each one off (something is there), then on (nothing is)
import re
def debris(x):
    cmd(f"execute in minecraft:the_nether run forceload add {x} 0 {x + 47} 47")
    time.sleep(8)
    return "Successfully" in cmd(f"execute in minecraft:the_nether run fill {x} 8 0 {x + 47} 21 47 minecraft:netherrack replace minecraft:ancient_debris")
def structure(dim, what, x, z, half):
    m = re.search(r"\[(-?\d+), \S+ (-?\d+)\]", cmd(f"execute in {dim} positioned {x} 70 {z} run locate structure {what}"))
    if not m: return None
    cx, cz = int(m[1]), int(m[2])
    cmd(f"execute in {dim} run forceload add {cx - half} {cz - half} {cx + half} {cz + half}")
    time.sleep(12)
    return cx, cz
def seen(dim, kind, at, extra=""):
    return "passed" in cmd(f"execute in {dim} positioned {at[0]} 70 {at[1]} if entity @e[type={kind},distance=..160{extra}]").lower()
ELYTRA = ',nbt={Item:{id:"minecraft:elytra"}}'
END, OVER = "minecraft:the_end", "minecraft:overworld"
results["debris normally there"] = debris(3200)
cmd("unstable set rare_netherite 10000")
results["debris removed nearby"] = not any([debris(4800), debris(5600), debris(6400)])
results["debris kept far out"] = debris(12800)
v = structure(OVER, "#minecraft:village", 0, 0, 56)
results["villagers normally there"] = bool(v) and seen(OVER, "villager", v)
cmd("unstable set no_villagers 1")
v = structure(OVER, "#minecraft:village", 9000, 9000, 56)
results["no villagers"] = bool(v) and not seen(OVER, "villager", v)
results["elytra normally there"] = any(c and seen(END, "item_frame", c, ELYTRA) for c in (structure(END, "minecraft:end_city", 3000 * i, 3000, 72) for i in range(1, 7)))
cmd("unstable set rare_elytra 100000")
cities = [structure(END, "minecraft:end_city", 3000 * i, -6000, 72) for i in range(1, 7)]
results["no elytra"] = all(cities) and not any(seen(END, "item_frame", c, ELYTRA) for c in cities)
for name, x in zones.items():
    cmd(f"execute positioned {x + 8} 0 8 run locate biome #minecraft:is_overworld")
cmd("execute positioned 301016 64 16 run locate biome minecraft:deep_ocean")
cmd("execute positioned 1000516 64 16 run locate biome minecraft:snowy_plains")

# strikes on the flat repeating-zone plateau (grass at y 70, solid stone below except a tunnel at 40-44)
X = 12580208
cmd(f"forceload add {X} 0 {X + 112} 112")
time.sleep(20)
cmd(f"execute if block {X + 8} 70 8 minecraft:grass_block")
cmd(f"unstable strike stab {X + 8} 71 8")
cmd(f"unstable strike nuke {X + 60} 71 60")
time.sleep(20)
check("stab shaft reached y 0", f"execute if block {X + 8} 0 8 minecraft:air")
holes = 0
for dx, dz in [(10, 0), (-10, 0), (0, 10), (0, -10), (20, 0), (0, 20), (-20, 0), (0, -20)]:
    if "passed" in cmd(f"execute if block {X + 60 + dx} 69 {60 + dz} minecraft:air").lower():
        holes += 1
results["nuke craters (of 8 probes)"] = holes
cmd("unstable zones")
print("RESULTS", results, flush=True)
cmd("stop")
if not all(v for v in results.values()): sys.exit("FAILED: " + ", ".join(k for k, v in results.items() if not v))
