package dev.unstable.universe.gen;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Changes made on top of vanilla terrain: the amplified belt, the Great Sea and the Mist. */
final class OverworldMods {
	private OverworldMods() {}

	private static final int SEA = 62;

	/** Stretches the land above sea level upwards, like Amplified worlds. */
	static void amplify(ChunkWriter w, int lx, int lz, double factor) {
		if (factor <= 1.001) return;
		int top = w.top(lx, lz);
		if (top <= SEA + 1) return;
		int newTop = Math.min(w.topY - 1, SEA + 1 + (int) ((top - SEA - 1) * factor));
		for (int y = newTop; y > SEA + 1; y--) {
			int src = SEA + 1 + (int) ((y - SEA - 1) / factor);
			w.set(lx, y, lz, w.get(lx, src, lz));
		}
	}

	/** The Great Sea: a deep ocean ring with sloping beaches on both shores. */
	static void sea(ChunkWriter w, long seed, int lx, int lz, int x, int z) {
		double f = Regions.seaDepthFactor(x, z);
		int top = w.top(lx, lz);
		int deep = 18 + (int) (Noise.fbm2(seed + 90, x / 80.0, z / 80.0, 2) * 14);
		int floor = (int) Math.round(top + (deep - top) * f);
		if (f < 1 && floor > SEA - 2 && top > SEA) floor = Math.min(top, SEA + (int) ((1 - f) * 3)); // beach
		for (int y = w.topY - 1; y > floor; y--) {
			w.set(lx, y, lz, y <= SEA ? Blocks.WATER.defaultBlockState() : ChunkWriter.AIR);
		}
		for (int y = floor; y > floor - 4 && y > w.minY; y--) {
			if (!w.get(lx, y, lz).isAir()) w.set(lx, y, lz, f < 0.5 ? Blocks.SAND.defaultBlockState() : Blocks.GRAVEL.defaultBlockState());
		}
	}

	/** The Mist: everything frozen over, with snow on every surface and packed-ice spires. */
	static void mist(ChunkWriter w, long seed, Toggles toggles) {
		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				int x = w.baseX + lx, z = w.baseZ + lz;
				if (Regions.zoneAt(x, z, toggles) != Zone.MIST) continue;
				int top = w.top(lx, lz);
				BlockState s = w.get(lx, top, lz);
				if (s.is(Blocks.WATER)) {
					w.set(lx, top, lz, Blocks.ICE.defaultBlockState());
					continue;
				}
				if (s.is(Blocks.SHORT_GRASS) || s.is(Blocks.TALL_GRASS) || s.is(Blocks.FERN)) {
					w.set(lx, top, lz, ChunkWriter.AIR);
					top--;
				}
				double spire = Noise.value2(seed + 95, x / 5.0, z / 5.0);
				if (spire > 0.86 && w.get(lx, top, lz).is(Blocks.GRASS_BLOCK) || spire > 0.86 && w.get(lx, top, lz).is(Blocks.SNOW_BLOCK)) {
					int h = (int) ((spire - 0.86) / 0.14 * 28) + 3;
					for (int i = 1; i <= h; i++) w.set(lx, top + i, lz, Blocks.PACKED_ICE.defaultBlockState());
					continue;
				}
				if (w.get(lx, top, lz).is(Blocks.GRASS_BLOCK)) w.set(lx, top, lz, Blocks.SNOW_BLOCK.defaultBlockState());
				if (top + 1 < w.topY && w.get(lx, top + 1, lz).isAir()) {
					int layers = 1 + (int) (Noise.value2(seed + 96, x / 8.0, z / 8.0) * 4);
					w.set(lx, top + 1, lz, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers));
				}
			}
		}
	}
}
