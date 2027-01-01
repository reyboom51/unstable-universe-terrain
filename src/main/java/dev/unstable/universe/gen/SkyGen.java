package dev.unstable.universe.gen;

import net.minecraft.world.level.block.Blocks;

/** The Sky: islands with hanging stone roots, over nothing at all. */
public final class SkyGen {
	private SkyGen() {}

	private static final int BIG = 170;
	private static final int SMALL = 52;

	private record Island(double x, double z, double y, double r) {}

	private static Island island(long seed, int i, int k, int cell) {
		boolean big = cell == BIG;
		long s = seed + (big ? 300 : 320);
		if (Noise.rand(s, i, 0, k) < (big ? 0.2 : 0.55)) return null;
		double r = big ? 32 + Noise.rand(s + 1, i, 0, k) * 42 : 4 + Noise.rand(s + 1, i, 0, k) * 8;
		double x = (i + 0.3 + 0.4 * Noise.rand(s + 2, i, 0, k)) * cell, z = (k + 0.3 + 0.4 * Noise.rand(s + 3, i, 0, k)) * cell;
		double y = 90 + Noise.rand(s + 4, i, 0, k) * (big ? 90 : 130);
		// Keep the middle of the Sky clear for the Sky Harbor.
		if (Math.hypot(x, z) < 90 + r) return null;
		return new Island(x, z, y, r);
	}

	static void generate(ChunkWriter w, long seed) {
		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				int x = w.baseX + lx, z = w.baseZ + lz;
				layer(w, seed, lx, lz, x, z, SMALL);
				layer(w, seed, lx, lz, x, z, BIG);
			}
		}
	}

	private static void layer(ChunkWriter w, long seed, int lx, int lz, int x, int z, int cell) {
		int ci = Math.floorDiv(x, cell), ck = Math.floorDiv(z, cell);
		for (int i = ci - 1; i <= ci + 1; i++) {
			for (int k = ck - 1; k <= ck + 1; k++) {
				Island is = island(seed, i, k, cell);
				if (is == null) continue;
				double wobble = 0.75 + 0.5 * Noise.fbm2(seed + 310, x / 18.0, z / 18.0, 2);
				double d = Math.hypot(x - is.x, z - is.z) / (is.r * wobble);
				if (d >= 1) continue;
				double in = 1 - d * d;
				double hill = Noise.fbm2(seed + 311, x / 30.0, z / 30.0, 3) * is.r * 0.45 * in;
				double drip = 0.55 + 0.9 * Noise.value2(seed + 312, x / 5.0, z / 5.0);
				int bottom = (int) (is.y - 2 - is.r * 0.75 * Math.pow(in, 1.4) * drip);
				boolean pondIsland = cell == BIG && Noise.rand(seed + 313, i, 0, k) < 0.6;
				boolean pond = pondIsland && d < 0.22;
				int level = (int) is.y;
				// Ponds sit in a gentle bowl, not a pit.
				if (pondIsland) hill *= Math.max(0, Math.min(1, (d - 0.2) / 0.4));
				int top = (int) (is.y + hill);
				for (int y = bottom; y <= top; y++) {
					int depth = top - y;
					if (pond && y > level - 3) {
						if (y <= level) w.set(lx, y, lz, FarlandsGen.WATER);
						continue;
					}
					w.set(lx, y, lz, pond && y == level - 3 ? Blocks.CLAY.defaultBlockState()
							: depth == 0 ? FarlandsGen.GRASS : depth < 4 ? FarlandsGen.DIRT : FarlandsGen.STONE);
				}
			}
		}
	}

	/** The closest big island to a position, as {x, z} of a dry spot on it. */
	public static int[] nearestIsland(long seed, int x, int z) {
		int ci = Math.floorDiv(x, BIG), ck = Math.floorDiv(z, BIG);
		Island best = null;
		double bestD = Double.MAX_VALUE;
		for (int i = ci - 3; i <= ci + 3; i++) {
			for (int k = ck - 3; k <= ck + 3; k++) {
				Island is = island(seed, i, k, BIG);
				if (is == null) continue;
				double d = Math.hypot(is.x - x, is.z - z);
				if (d < bestD) {
					bestD = d;
					best = is;
				}
			}
		}
		if (best == null) return new int[] {0, 12};
		return new int[] {(int) (best.x + best.r * 0.45), (int) best.z};
	}
}
