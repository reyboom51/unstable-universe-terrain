package dev.unstable.universe.gen;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The outer Far Lands past the SkyGrid: seven zones where the world stops making sense. */
final class OddLandsGen {
	private OddLandsGen() {}

	private static BlockState b(Block block) {
		return block.defaultBlockState();
	}

	private static void ground(ChunkWriter w, int lx, int lz, int height, BlockState body, BlockState top) {
		w.set(lx, w.minY, lz, FarlandsGen.BEDROCK);
		for (int y = w.minY + 1; y < height; y++) w.set(lx, y, lz, y < 0 ? FarlandsGen.DEEPSLATE : y < height - 6 ? FarlandsGen.STONE : body);
		w.set(lx, height, lz, top);
	}

	// ---- The Hive: hexagonal cells of honeycomb, each at its own height ----

	private static final double HEX = 9;

	static void hive(ChunkWriter w, long seed, int lx, int lz, int x, int z) {
		double q = (Math.sqrt(3) / 3 * x - z / 3.0) / HEX, r = (2.0 / 3 * z) / HEX;
		double s = -q - r;
		long rq = Math.round(q), rr = Math.round(r), rs = Math.round(s);
		double dq = Math.abs(rq - q), dr = Math.abs(rr - r), ds = Math.abs(rs - s);
		if (dq > dr && dq > ds) rq = -rr - rs;
		else if (dr > ds) rr = -rq - rs;
		double fq = q - rq, fr = r - rr, fs = -fq - fr;
		// 1 at the edge between two cells, 0 in the middle.
		double edge = Math.max(Math.abs(fq - fr), Math.max(Math.abs(fr - fs), Math.abs(fs - fq)));
		double broad = Noise.value2(seed + 201, rq / 6.0, rr / 6.0);
		double own = Noise.rand(seed + 200, rq, 0, rr);
		int h = 50 + (int) (broad * 90 + own * own * 60);
		boolean rim = edge > 0.8;
		ground(w, lx, lz, h, b(Blocks.HONEYCOMB_BLOCK), b(rim ? Blocks.HONEYCOMB_BLOCK : Blocks.YELLOW_TERRACOTTA));
		for (int y = Math.max(40, h - 60); y < h; y++) {
			if (!rim) w.set(lx, y, lz, b(Blocks.ORANGE_TERRACOTTA));
			else if (Math.floorMod(y, 9) == 0) w.set(lx, y, lz, b(Blocks.OCHRE_FROGLIGHT));
			else w.set(lx, y, lz, b(Blocks.HONEYCOMB_BLOCK));
		}
		if (rim) {
			for (int i = 1; i <= 3; i++) w.set(lx, h + i, lz, b(Blocks.HONEYCOMB_BLOCK));
		} else if (Noise.rand(seed + 202, rq, 1, rr) < 0.4) {
			w.set(lx, h, lz, b(Blocks.HONEY_BLOCK));
			w.set(lx, h + 1, lz, b(Blocks.HONEY_BLOCK));
		}
	}

	// ---- The Curtains: folds of coloured glass hanging above dark ground ----

	private static final Block[] SPECTRUM = {
			Blocks.PURPLE_STAINED_GLASS, Blocks.MAGENTA_STAINED_GLASS, Blocks.BLUE_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS,
			Blocks.CYAN_STAINED_GLASS, Blocks.LIME_STAINED_GLASS, Blocks.GREEN_STAINED_GLASS};

	static void curtains(ChunkWriter w, long seed, int lx, int lz, int x, int z) {
		int h = 60 + (int) (Noise.fbm2(seed + 210, x / 70.0, z / 70.0, 2) * 14);
		boolean vein = Math.abs(Noise.value2(seed + 211, x / 24.0, z / 24.0) - 0.5) < 0.02;
		ground(w, lx, lz, h, b(Blocks.TUFF), b(vein ? Blocks.VERDANT_FROGLIGHT : Blocks.BLACK_CONCRETE_POWDER));
		if (vein) w.set(lx, h - 1, lz, b(Blocks.TUFF));
		else w.set(lx, h - 1, lz, b(Blocks.BLACKSTONE));
		double fold = x + 34 * Noise.value2(seed + 212, x / 60.0, z / 45.0) + 9 * Noise.value2(seed + 213, x / 30.0, z / 9.0);
		long sheet = (long) Math.floor(fold / 30);
		if (fold - sheet * 30 > 1.7) return;
		// Each sheet is torn into lengths with gaps to walk through.
		if (Noise.value2(seed + 214 + sheet, z / 40.0, 0) < 0.25) return;
		int bottom = 82 + (int) (Noise.value2(seed + 215 + sheet, z / 14.0, 0) * 26);
		int top = 170 + (int) (Noise.value2(seed + 216 + sheet, z / 25.0, 0) * 60);
		int shift = (int) (Noise.rand(seed + 217, sheet, 0, 0) * SPECTRUM.length);
		for (int y = bottom; y <= top; y++) {
			int c = (int) ((y - bottom) / 18.0 + Noise.value2(seed + 218, z / 20.0, y / 20.0) * 1.5) + shift;
			w.set(lx, y, lz, b(SPECTRUM[c % SPECTRUM.length]));
		}
		w.set(lx, bottom - 1, lz, b(Blocks.SEA_LANTERN));
	}

	// ---- The Prism: leaning crystals as tall as towers ----

	private static final Block[][] CRYSTALS = {
			{Blocks.AMETHYST_BLOCK, Blocks.PURPLE_STAINED_GLASS, Blocks.PEARLESCENT_FROGLIGHT},
			{Blocks.PACKED_ICE, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.SEA_LANTERN},
			{Blocks.PINK_CONCRETE, Blocks.PINK_STAINED_GLASS, Blocks.PEARLESCENT_FROGLIGHT}};

	static void prism(ChunkWriter w, long seed, int lx, int lz, int x, int z) {
		int h = 62 + (int) (Noise.fbm2(seed + 220, x / 60.0, z / 60.0, 3) * 24);
		boolean smooth = Noise.value2(seed + 221, x / 9.0, z / 9.0) > 0.45;
		ground(w, lx, lz, h, b(Blocks.CALCITE), b(smooth ? Blocks.CALCITE : Blocks.SMOOTH_BASALT));
		int cell = 30;
		int cx = Math.floorDiv(x, cell), cz = Math.floorDiv(z, cell);
		for (int i = cx - 2; i <= cx + 2; i++) {
			for (int k = cz - 2; k <= cz + 2; k++) {
				if (Noise.rand(seed + 222, i, 0, k) < 0.3) continue;
				double px = (i + Noise.rand(seed + 223, i, 0, k)) * cell, pz = (k + Noise.rand(seed + 224, i, 0, k)) * cell;
				double size = Noise.rand(seed + 225, i, 0, k);
				double tall = 18 + size * size * 95, radius = 2.2 + size * 4;
				double lean = Noise.rand(seed + 226, i, 0, k) * 0.4, turn = Noise.rand(seed + 227, i, 0, k) * Math.PI * 2;
				double leanX = Math.cos(turn) * lean, leanZ = Math.sin(turn) * lean;
				if (Math.abs(x - px) > radius + tall * lean + 1 || Math.abs(z - pz) > radius + tall * lean + 1) continue;
				Block[] kind = CRYSTALS[(int) (Noise.rand(seed + 228, i, 0, k) * CRYSTALS.length)];
				for (int dy = -8; dy <= tall; dy++) {
					double dx = x - px - leanX * dy, dz = z - pz - leanZ * dy;
					// Straight sides, then a pointed tip over the last quarter.
					double rad = radius * Math.min(1, (tall - dy) / (tall * 0.25));
					// Six flat faces instead of a circle.
					double ax = Math.abs(dx), az = Math.abs(dz);
					double d = Math.max(ax, ax * 0.5 + az * 0.866);
					if (d > rad) continue;
					int y = 62 + 8 + dy;
					w.set(lx, y, lz, b(d < 0.8 ? kind[2] : d > rad - 1.1 ? kind[1] : kind[0]));
				}
			}
		}
	}

	// ---- The Overgrowth: mushrooms bigger than houses ----

	static void overgrowth(ChunkWriter w, long seed, int lx, int lz, int x, int z) {
		int h = 64 + (int) (Noise.fbm2(seed + 230, x / 90.0, z / 90.0, 3) * 26);
		ground(w, lx, lz, h, FarlandsGen.DIRT, b(Blocks.MYCELIUM));
		int cell = 38;
		int cx = Math.floorDiv(x, cell), cz = Math.floorDiv(z, cell);
		for (int i = cx - 1; i <= cx + 1; i++) {
			for (int k = cz - 1; k <= cz + 1; k++) {
				if (Noise.rand(seed + 231, i, 0, k) < 0.25) continue;
				double px = (i + 0.2 + 0.6 * Noise.rand(seed + 232, i, 0, k)) * cell, pz = (k + 0.2 + 0.6 * Noise.rand(seed + 233, i, 0, k)) * cell;
				double size = Noise.rand(seed + 234, i, 0, k);
				double cap = 7 + size * 13;
				int capY = 92 + (int) (size * 50 + Noise.rand(seed + 235, i, 0, k) * 30);
				double d = Math.hypot(x - px, z - pz);
				if (d > cap + 1) continue;
				boolean red = Noise.rand(seed + 236, i, 0, k) < 0.6;
				double stem = 1.6 + size * 2.2;
				int rise = (int) (cap * 0.65 * Math.sqrt(Math.max(0, 1 - d * d / (cap * cap))));
				if (d <= cap) {
					for (int y = capY; y <= capY + rise; y++) {
						boolean shell = y >= capY + rise - 1 || d > cap - 1.6;
						if (!shell && y > capY) continue;
						BlockState s;
						if (!shell) s = b(Math.floorMod(x * 3 + z * 5, 11) == 0 ? Blocks.SHROOMLIGHT : Blocks.MUSHROOM_STEM);
						else if (red && Noise.value3(seed + 237, x / 3.2, y / 3.2, z / 3.2) > 0.72) s = b(Blocks.MUSHROOM_STEM);
						else s = b(red ? Blocks.RED_MUSHROOM_BLOCK : Blocks.BROWN_MUSHROOM_BLOCK).setValue(HugeMushroomBlock.DOWN, false);
						w.set(lx, y, lz, s);
					}
				}
				if (d <= stem) {
					for (int y = h; y < capY; y++) w.set(lx, y, lz, b(Blocks.MUSHROOM_STEM));
				}
			}
		}
	}

	// ---- The Roots: mossy arches looping out of the ground and back in ----

	static void roots(ChunkWriter w, long seed, int lx, int lz, int x, int z) {
		int h = 60 + (int) (Noise.fbm2(seed + 240, x / 80.0, z / 80.0, 3) * 18);
		ground(w, lx, lz, h, b(Blocks.ROOTED_DIRT), b(Noise.value2(seed + 241, x / 12.0, z / 12.0) > 0.4 ? Blocks.MOSS_BLOCK : Blocks.PODZOL));
		int cell = 64;
		int cx = Math.floorDiv(x, cell), cz = Math.floorDiv(z, cell);
		for (int i = cx - 2; i <= cx + 2; i++) {
			for (int k = cz - 2; k <= cz + 2; k++) {
				for (int n = 0; n < 2; n++) {
					double ax = (i + Noise.rand(seed + 242, i, n, k)) * cell, az = (k + Noise.rand(seed + 243, i, n, k)) * cell;
					double len = 45 + Noise.rand(seed + 244, i, n, k) * 70, turn = Noise.rand(seed + 245, i, n, k) * Math.PI * 2;
					double ux = Math.cos(turn), uz = Math.sin(turn);
					double t = ((x - ax) * ux + (z - az) * uz) / len;
					if (t < 0 || t > 1) continue;
					double rad = 2.5 + Noise.rand(seed + 246, i, n, k) * 3.5;
					double side = (x - ax) * -uz + (z - az) * ux + Math.sin(t * 9 + n) * 5;
					if (Math.abs(side) > rad) continue;
					double rise = 40 + Noise.rand(seed + 247, i, n, k) * 90;
					double mid = 52 + rise * 4 * t * (1 - t);
					double slope = rise * 4 * (1 - 2 * t) / len;
					double half = Math.sqrt(rad * rad - side * side) * Math.sqrt(1 + slope * slope);
					int top = (int) (mid + half);
					for (int y = (int) (mid - half); y <= top; y++) {
						boolean bark = Noise.value3(seed + 248, x / 3.0, y / 6.0, z / 3.0) > 0.7;
						w.set(lx, y, lz, b(y == top ? Blocks.MOSS_BLOCK : bark ? Blocks.MUDDY_MANGROVE_ROOTS : Blocks.DARK_OAK_WOOD));
					}
				}
			}
		}
	}

	// ---- The Labyrinth: an endless maze with walls too high to climb ----

	private static final int CORRIDOR = 8;

	static void labyrinth(ChunkWriter w, long seed, int lx, int lz, int x, int z) {
		int floor = 64;
		ground(w, lx, lz, floor, b(Blocks.DEEPSLATE), b((x + z) % 5 == 0 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.DEEPSLATE_TILES));
		int cx = Math.floorDiv(x, CORRIDOR), cz = Math.floorDiv(z, CORRIDOR);
		int ix = Math.floorMod(x, CORRIDOR), iz = Math.floorMod(z, CORRIDOR);
		boolean west = Noise.rand(seed + 250, cx, 0, cz) < 0.5;
		// Every cell opens exactly one of its two walls, so all corridors connect; a few extra gaps make loops.
		boolean loop = Noise.rand(seed + 251, cx, 0, cz) < 0.12;
		boolean wall = ix == 0 && iz == 0 || ix == 0 && !west && !loop || iz == 0 && west && !loop;
		if (!wall) {
			boolean lamp = ix == 1 && iz == 1 && Noise.rand(seed + 252, cx, 0, cz) < 0.35;
			if (lamp) w.set(lx, floor + 1, lz, b(Blocks.SOUL_LANTERN));
			return;
		}
		int top = floor + 26 + (int) (Noise.value2(seed + 253, x / 40.0, z / 40.0) * 30);
		for (int y = floor + 1; y <= top; y++) {
			double r = Noise.rand(seed + 254, x, y, z);
			w.set(lx, y, lz, b(r < 0.12 ? Blocks.CRACKED_DEEPSLATE_BRICKS : r < 0.15 ? Blocks.MOSSY_COBBLESTONE : Blocks.DEEPSLATE_BRICKS));
		}
	}

	// ---- The Shatter: one landscape broken into tilted plates over the void ----

	static void shatter(ChunkWriter w, long seed, int lx, int lz, int x, int z) {
		int cell = 72;
		int cx = Math.floorDiv(x, cell), cz = Math.floorDiv(z, cell);
		double best = Double.MAX_VALUE, second = Double.MAX_VALUE;
		int bi = 0, bk = 0;
		double bx = 0, bz = 0;
		for (int i = cx - 1; i <= cx + 1; i++) {
			for (int k = cz - 1; k <= cz + 1; k++) {
				double px = (i + Noise.rand(seed + 260, i, 0, k)) * cell, pz = (k + Noise.rand(seed + 261, i, 0, k)) * cell;
				double d = Math.hypot(x - px, z - pz);
				if (d < best) {
					second = best;
					best = d;
					bi = i;
					bk = k;
					bx = px;
					bz = pz;
				} else if (d < second) {
					second = d;
				}
			}
		}
		if (second - best < 5) return;
		double tiltX = (Noise.rand(seed + 262, bi, 0, bk) - 0.5) * 1.1, tiltZ = (Noise.rand(seed + 263, bi, 0, bk) - 0.5) * 1.1;
		double mid = 90 + Noise.rand(seed + 264, bi, 0, bk) * 80;
		int top = (int) (mid + (x - bx) * tiltX + (z - bz) * tiltZ + Noise.fbm2(seed + 265, x / 20.0, z / 20.0, 2) * 5);
		int thick = 7 + (int) (Math.min(1, (second - best) / 45) * 26 * (0.6 + 0.4 * Noise.value2(seed + 266, x / 5.0, z / 5.0)));
		for (int y = top - thick; y <= top; y++) {
			int depth = top - y;
			w.set(lx, y, lz, depth == 0 ? FarlandsGen.GRASS : depth < 4 ? FarlandsGen.DIRT
					: b(Math.floorMod(depth, 7) == 0 ? Blocks.ANDESITE : Blocks.STONE));
		}
	}
}
