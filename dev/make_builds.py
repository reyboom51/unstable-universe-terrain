"""Writes small test builds: a Litematica file (negative region size, bit-packed data, old block name) and a WorldEdit file."""
import gzip, os, struct, sys

def s(t): b = t.encode(); return struct.pack(">H", len(b)) + b
class T:
    def __init__(self, kind, body): self.kind, self.body = kind, body
def I(v): return T(3, struct.pack(">i", v))
def Sh(v): return T(2, struct.pack(">h", v))
def B(v): return T(1, struct.pack(">b", v))
def S(v): return T(8, s(v))
def LA(v): return T(12, struct.pack(">i", len(v)) + b"".join(struct.pack(">Q", x) for x in v))
def IA(v): return T(11, struct.pack(">i", len(v)) + b"".join(struct.pack(">i", x) for x in v))
def BA(v): return T(7, struct.pack(">i", len(v)) + bytes(v))
def C(d): return T(10, b"".join(bytes([t.kind]) + s(k) + t.body for k, t in d.items()) + b"\0")
def L(v): return T(9, bytes([v[0].kind if v else 0]) + struct.pack(">i", len(v)) + b"".join(t.body for t in v))
def save(path, root):
    with gzip.open(path, "wb") as f: f.write(b"\x0a" + s("") + root.body)

out = sys.argv[1]
os.makedirs(out, exist_ok=True)
state = lambda name, **p: C({"Name": S("minecraft:" + name), **({"Properties": C({k: S(v) for k, v in p.items()})} if p else {})})

# 14 palette entries need 4 bits; pad to 17 so 5-bit entries cross from one long to the next
names = ["air", "gold_block", "diamond_block", "grass", "oak_log", "chest", "command_block"]
wool = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink"]
palette = [state("air"), state("gold_block"), state("diamond_block"), state("grass"), state("oak_log", axis="x"),
           state("chest", facing="north", type="single", waterlogged="false"), state("command_block", facing="up", conditional="false")]
palette += [state(w + "_wool") for w in wool] + [state("stone"), state("dirt"), state("glass")]
W, H, D = 40, 20, 30
cells = [0] * (W * H * D)
def put(x, y, z, i): cells[x + z * W + y * W * D] = i
put(0, 0, 0, 1); put(W - 1, H - 1, D - 1, 2)
put(5, 1, 5, 3); put(6, 1, 5, 4); put(7, 1, 5, 5); put(8, 1, 5, 6)
for x in range(W): put(x, 3, 5, 7 + x % 7)
bits, words = 5, [0] * ((W * H * D * 5 + 63) // 64)
assert 16 < len(palette) <= 32
for i, v in enumerate(cells):
    at = i * bits
    w, sh = at >> 6, at & 63
    words[w] |= (v << sh) & (2 ** 64 - 1)
    if sh + bits > 64: words[w + 1] |= v >> (64 - sh)
vec = lambda x, y, z: C({"x": I(x), "y": I(y), "z": I(z)})
tiles = L([C({"id": S("minecraft:chest"), "x": I(7), "y": I(1), "z": I(5),
              "Items": L([C({"Slot": B(4), "id": S("minecraft:emerald"), "Count": B(3)})])}),
           C({"id": S("minecraft:command_block"), "x": I(8), "y": I(1), "z": I(5), "Command": S("say hello")})])
lite = {"Version": I(6), "MinecraftDataVersion": I(3465),  # 1.20.1
        "Regions": C({"main": C({"Position": vec(50, 9, -3), "Size": vec(-W, H, -D), "BlockStatePalette": L(palette),
                                 "BlockStates": LA(words), "TileEntities": tiles})})}
save(f"{out}/test build.litematic", C(lite))
open(f"{out}/broken.litematic", "wb").write(gzip.compress(b"\x0a\0\0\0"))
# 2 x 2 x 3, x fastest, then z, then y
save(f"{out}/test.schem", C({"Version": I(2), "DataVersion": I(3465), "Width": Sh(2), "Height": Sh(2), "Length": Sh(3),
     "Palette": C({"minecraft:air": I(0), "minecraft:gold_block": I(1), "minecraft:oak_log[axis=z]": I(2), "minecraft:diamond_block": I(200)}),
     "BlockData": BA([1, 2] + [0] * 9 + [0x80 | (200 & 127), 200 >> 7]), "BlockEntities": L([])}))
