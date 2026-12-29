package dev.unstable.universe.gen;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import dev.unstable.universe.Settings;

/** Generates the fully custom zones: every Farlands variant and the Spokelands. */
public final class FarlandsGen {
	private FarlandsGen() {}

	static final BlockState STONE = Blocks.STONE.defaultBlockState();
	static final BlockState DEEPSLATE = Blocks.DEEPSLATE.defaultBlockState();
	static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
	static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();
	static final BlockState WATER = Blocks.WATER.defaultBlockState();
	static final BlockState BEDROCK = Blocks.BEDROCK.defaultBlockState();
	static final BlockState SAND = Blocks.SAND.defaultBlockState();
	static final BlockState SANDSTONE = Blocks.SANDSTONE.defaultBlockState();
	static final BlockState GRAVEL = Blocks.GRAVEL.defaultBlockState();
	static final int SEA = 62;

	private static final Block[] GRID_BLOCKS = {
			Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.COBBLESTONE, Blocks.OAK_LOG, Blocks.BIRCH_LOG,
			Blocks.SPRUCE_LOG, Blocks.OAK_LEAVES, Blocks.GLASS, Blocks.COAL_ORE, Blocks.IRON_ORE, Blocks.GOLD_ORE,
			Blocks.REDSTONE_ORE, Blocks.LAPIS_ORE, Blocks.DIAMOND_ORE, Blocks.EMERALD_ORE, Blocks.COPPER_ORE,
			Blocks.OBSIDIAN, Blocks.SANDSTONE, Blocks.CLAY, Blocks.PUMPKIN, Blocks.MELON, Blocks.BOOKSHELF,
			Blocks.MOSSY_COBBLESTONE, Blocks.WHITE_WOOL, Blocks.SNOW_BLOCK, Blocks.ICE, Blocks.SLIME_BLOCK,
			Blocks.CRAFTING_TABLE, Blocks.TERRACOTTA, Blocks.HAY_BLOCK, Blocks.MUSHROOM_STEM, Blocks.STONE, Blocks.DIRT};

	private static final Block[] FLOWERS = {
			Blocks.DANDELION, Blocks.POPPY, Blocks.BLUE_ORCHID, Blocks.ALLIUM, Blocks.AZURE_BLUET, Blocks.RED_TULIP,
			Blocks.ORANGE_TULIP, Blocks.WHITE_TULIP, Blocks.PINK_TULIP, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER,
			Blocks.LILY_OF_THE_VALLEY, Blocks.SHORT_GRASS};
	private static final Block[] TALL_FLOWERS = {Blocks.SUNFLOWER, Blocks.LILAC, Blocks.ROSE_BUSH, Blocks.PEONY};

	private static final Block[] DECAY_BLOCKS = {
			Blocks.STONE, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.DIRT, Blocks.GRAVEL, Blocks.ANDESITE,
			Blocks.CRACKED_STONE_BRICKS, Blocks.COARSE_DIRT};

	public static void generate(ChunkWriter w, long seed) {
		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				int x = w.baseX + lx, z = w.baseZ + lz;
				Zone zone = Regions.zoneAt(x, z);
				if (!zone.full) continue;
				w.clearColumn(lx, lz);
				switch (zone) {
					case FAR_NORMAL -> walls(w, seed, lx, lz, x, z, 250, false);
					case FAR_SAND -> walls(w, seed, lx, lz, x, z, 180, true);
					case FAR_CHERRY -> cherry(w, seed, lx, lz, x, z);
					case FAR_FLOATING -> floating(w, seed, lx, lz, x, z);
					case FAR_SPIKES -> spikes(w, seed, lx, lz, x, z);
					case FAR_REPEATING -> repeating(w, lx, lz);
					case FAR_GRASSHILLS -> hills(w, seed, lx, lz, x, z, false);
					case FAR_SANDHILLS -> hills(w, seed, lx, lz, x, z, true);
					case FAR_GRASSCHUNKS -> chunks(w, seed, lx, lz, x, z, true);
					case FAR_CHUNKS -> chunks(w, seed, lx, lz, x, z, false);
					case FAR_DECAY -> decay(w, seed, lx, lz, x, z);
					case FAR_GRID -> grid(w, seed, lx, lz, x, z);
					case FAR_HIVE -> OddLandsGen.hive(w, seed, lx, lz, x, z);
					case FAR_CURTAINS -> OddLandsGen.curtains(w, seed, lx, lz, x, z);
					case FAR_PRISM -> OddLandsGen.prism(w, seed, lx, lz, x, z);
					case FAR_OVERGROWTH -> OddLandsGen.overgrowth(w, seed, lx, lz, x, z);
					case FAR_ROOTS -> OddLandsGen.roots(w, seed, lx, lz, x, z);
					case FAR_LABYRINTH -> OddLandsGen.labyrinth(w, seed, lx, lz, x, z);
					case FAR_SHATTER -> OddLandsGen.shatter(w, seed, lx, lz, x, z);
					case SPOKE_FLOWERFIELD -> flowerfield(w, seed, lx, lz, x, z);
					case SPOKE_WARTSFIELD -> wartsfield(w, seed, lx, lz, x, z);
					default -> {}
				}
			}
		}
	}

	private static BlockState rock(int y) {
		return y < 0 ? DEEPSLATE : STONE;
	}

	private static void bedrock(ChunkWriter w, int lx, int lz) {
		w.set(lx, w.minY, lz, BEDROCK);
	}

	/** Turns the exposed tops of stone into grass/dirt (or sand/sandstone), and fills low gaps with water. */
	private static void surface(ChunkWriter w, int lx, int lz, boolean sandy, boolean water) {
		int depth = -1;
		for (int y = w.topY - 1; y > w.minY; y--) {
			BlockState s = w.get(lx, y, lz);
			if (s.isAir()) {
				if (water && y <= SEA) w.set(lx, y, lz, WATER);
				depth = -1;
				continue;
			}
			if (s.is(Blocks.WATER)) {
				depth = -1;
				continue;
			}
			if (!s.is(Blocks.STONE)) continue;
			depth++;
			boolean underwater = y < SEA && w.get(lx, y + 1, lz).is(Blocks.WATER);
			if (depth == 0) {
				w.set(lx, y, lz, sandy ? SAND : underwater ? GRAVEL : GRASS);
			} else if (depth <= 3) {
				w.set(lx, y, lz, sandy ? (depth <= 2 ? SAND : SANDSTONE) : DIRT);
			}
		}
	}

	/**
	 * The classic Far Lands: endless walls running along the border, punched full of long tunnels,
	 * reaching to the top of the world, with water flooding every gap below sea level.
	 */
	private static void walls(ChunkWriter w, long seed, int lx, int lz, int x, int z, int height, boolean sandy) {
		// Use the axis we are far along as "across", the other as "along" the wall.
		boolean southern = z >= Regions.FARLANDS && z > x;
		double across = southern ? z : x;
		double along = southern ? x : z;
		int maxH = height + (int) (Noise.value2(seed + 3, across / 64.0, along / 64.0) * 60) - 30;
		if (Orbitals.inArea(x, z)) maxH = Math.min(maxH, Orbitals.BASE_Y - 40);
		double wallNoise = Noise.value2(seed + 1, across / 4.5, along / 160.0);
		boolean wall = wallNoise > 0.42;
		bedrock(w, lx, lz);
		for (int y = w.minY + 1; y < Math.min(maxH, w.topY); y++) {
			boolean solid;
			if (y < 8) {
				solid = true;
			} else if (!wall) {
				solid = y < 20 + (int) (Noise.value2(seed + 2, across / 9.0, along / 9.0) * 25);
			} else {
				double tunnel = Noise.value3(seed + 4, across / 2.5, y / 3.5, along / 38.0);
				solid = tunnel > 0.33;
			}
			if (solid) w.set(lx, y, lz, rock(y));
		}
		surface(w, lx, lz, sandy, true);
	}

	private static void cherry(ChunkWriter w, long seed, int lx, int lz, int x, int z) {
		walls(w, seed, lx, lz, x, z, 150, false);
		for (int y = w.topY - 2; y > w.minY; y--) {
			if (w.get(lx, y, lz).is(Blocks.GRASS_BLOCK) && w.get(lx, y + 1, lz).isAir()) {
				double r = Noise.rand(seed + 77, x, y, z);
				if (r < 0.35) w.set(lx, y + 1, lz, Blocks.PINK_PETALS.defaultBlockState());
				else if (r < 0.37 && lx >= 2 && lx <= 13 && lz >= 2 && lz <= 13) cherryTree(w, lx, y + 1, lz);
			}
		}
	}

	private static void cherryTree(ChunkWriter w, int lx, int y, int lz) {
		BlockState log = Blocks.CHERRY_LOG.defaultBlockState();
		BlockState leaves = Blocks.CHERRY_LEAVES.defaultBlockState();
		for (int i = 0; i < 5; i++) w.set(lx, y + i, lz, log);
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				for (int dy = 3; dy <= 6; dy++) {
					if (dx * dx + dz * dz + (dy - 4) * (dy - 4) > 6) continue;
					if (w.get(lx + dx, y + dy, lz + dz).isAir()) w.set(lx + dx, y + dy, lz + dz, leaves);
				}
			}
		}
	}

	/** Floating shelves over the void, joined by thin winding grass ribbons. */
	private static void floating(ChunkWriter w, long seed, int lx, int lz, int x, int z) {
		for (int y = 50; y < 230 && y < w.topY; y++) {
			double band = 1 - Math.abs((y - 140) / 90.0);
			double n = Noise.value3(seed + 10, x / 40.0, y / 5.0, z / 40.0);
			if (n * (0.55 + 0.45 * band) > 0.47) w.set(lx, y, lz, STONE);
		}
		double rib = Noise.value2(seed + 11, x / 90.0, z / 90.0);
		if (Math.abs(rib - 0.5) < 0.012) {
			int ry = 90 + (int) (Noise.value2(seed + 12, x / 120.0, z / 120.0) * 80);
			w.set(lx, ry, lz, STONE);
			w.set(lx, ry - 1, lz, STONE);
		}
		surface(w, lx, lz, false, false);
	}

	private static void spikes(ChunkWriter w, long seed, int lx, int lz, int x, int z) {
		bedrock(w, lx, lz);
		int ground = 52 + (int) (Noise.value2(seed + 20, x / 30.0, z / 30.0) * 14);
		double v = Noise.value2(seed + 21, x / 6.0, z / 6.0);
		int h = ground;
		if (v > 0.68) h = ground + (int) (Math.pow((v - 0.68) / 0.32, 1.4) * 250);
		for (int y = w.minY + 1; y <= h && y < w.topY; y++) w.set(lx, y, lz, rock(y));
		surface(w, lx, lz, false, true);
	}

	/** The same 16x16 tile repeated forever: a grass plateau, a little mossy dungeon hut and a tunnel. */
	private static void repeating(ChunkWriter w, int lx, int lz) {
		bedrock(w, lx, lz);
		for (int y = w.minY + 1; y <= 70; y++) w.set(lx, y, lz, rock(y));
		for (int y = 40; y <= 44; y++) {
			if (lz >= 6 && lz <= 9) w.set(lx, y, lz, ChunkWriter.AIR);
		}
		surface(w, lx, lz, false, false);
		boolean wallX = lx == 2 || lx == 7, wallZ = lz == 2 || lz == 7;
		boolean inside = lx >= 2 && lx <= 7 && lz >= 2 && lz <= 7;
		if (inside) {
			for (int y = 71; y <= 74; y++) {
				boolean door = lx == 4 && lz == 2 && y <= 72;
				if ((wallX || wallZ) && !door) w.set(lx, y, lz, (y + lx + lz) % 3 == 0
						? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState());
			}
			w.set(lx, 75, lz, Blocks.COBBLESTONE.defaultBlockState());
			if (lx == 5 && lz == 5) w.set(lx, 71, lz, Blocks.TORCH.defaultBlockState());
		}
	}

	private static void hills(ChunkWriter w, long seed, int lx, int lz, int x, int z, boolean sandy) {
		bedrock(w, lx, lz);
		double n = Noise.fbm2(seed + 30, x / 260.0, z / 260.0, 3);
		int h = 64 + (int) (Math.pow(n, 1.6) * 190);
		for (int y = w.minY + 1; y <= h && y < w.topY; y++) w.set(lx, y, lz, rock(y));
		surface(w, lx, lz, sandy, true);
	}

	/** Whole chunks as floating cuboids with gaps between them. */
	private static void chunks(ChunkWriter w, long seed, int lx, int lz, int x, int z, boolean grassy) {
		int cx = x >> 4, cz = z >> 4;
		int qx = grassy ? 0 : (lx >> 3), qz = grassy ? 0 : (lz >> 3);
		double present = Noise.rand(seed + 40, cx * 2L + qx, 0, cz * 2L + qz);
		if (present < (grassy ? 0.25 : 0.35)) return;
		int bottom = 30 + (int) (Noise.rand(seed + 41, cx, 1, cz) * 70);
		int top = bottom + 8 + (int) (Noise.rand(seed + 42, cx * 2L + qx, 2, cz * 2L + qz) * (grassy ? 50 : 110));
		for (int y = bottom; y <= top && y < w.topY; y++) w.set(lx, y, lz, rock(y));
		surface(w, lx, lz, false, false);
	}

	/** The world falling apart: crumbling floating blobs, thinning out with height. */
	private static void decay(ChunkWriter w, long seed, int lx, int lz, int x, int z) {
		for (int y = 0; y < 200 && y < w.topY; y++) {
			double n = Noise.value3(seed + 50, x / 9.0, y / 9.0, z / 9.0);
			double thresh = 0.55 + y / 600.0;
			if (n > thresh && Noise.rand(seed + 51, x, y, z) > 0.35) {
				Block b = DECAY_BLOCKS[(int) (Noise.rand(seed + 52, x, y, z) * DECAY_BLOCKS.length)];
				w.set(lx, y, lz, b.defaultBlockState());
			}
		}
	}

	/** SkyGrid: one random block every 4 blocks in every direction. */
	private static void grid(ChunkWriter w, long seed, int lx, int lz, int x, int z) {
		if (Math.floorMod(x, 4) != 0 || Math.floorMod(z, 4) != 0) return;
		// Open air around The Last City, so you can see it coming.
		if (Settings.on(Settings.Option.LANDMARKS) && Math.hypot(x - Landmark.LAST_CITY.x, z - Landmark.LAST_CITY.z) < 190) return;
		for (int y = 0; y < 256 && y < w.topY; y += 4) {
			Block b = GRID_BLOCKS[(int) (Noise.rand(seed + 60, x, y, z) * GRID_BLOCKS.length)];
			w.set(lx, y, lz, b.defaultBlockState());
		}
	}

	private static void flowerfield(ChunkWriter w, long seed, int lx, int lz, int x, int z) {
		bedrock(w, lx, lz);
		int h = 68 + (int) (Noise.fbm2(seed + 70, x / 120.0, z / 120.0, 2) * 8);
		for (int y = w.minY + 1; y <= h; y++) w.set(lx, y, lz, rock(y));
		surface(w, lx, lz, false, true);
		double r = Noise.rand(seed + 71, x, h, z);
		if (r < 0.08) {
			Block b = TALL_FLOWERS[(int) (Noise.rand(seed + 72, x, 0, z) * TALL_FLOWERS.length)];
			w.set(lx, h + 1, lz, b.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
			w.set(lx, h + 2, lz, b.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
		} else if (r < 0.75) {
			// Flowers come in patches of one colour, like a planted field.
			int patch = (int) (Noise.value2(seed + 73, x / 7.0, z / 7.0) * FLOWERS.length * 1.3) % FLOWERS.length;
			w.set(lx, h + 1, lz, FLOWERS[patch].defaultBlockState());
		}
	}

	private static void wartsfield(ChunkWriter w, long seed, int lx, int lz, int x, int z) {
		bedrock(w, lx, lz);
		int h = 66 + (int) (Noise.fbm2(seed + 80, x / 100.0, z / 100.0, 2) * 6);
		for (int y = w.minY + 1; y <= h; y++) w.set(lx, y, lz, rock(y));
		w.set(lx, h, lz, Blocks.SOUL_SAND.defaultBlockState());
		w.set(lx, h - 1, lz, Blocks.SOUL_SOIL.defaultBlockState());
		w.set(lx, h - 2, lz, Blocks.SOUL_SOIL.defaultBlockState());
		double mound = Noise.value2(seed + 81, x / 11.0, z / 11.0);
		if (mound > 0.72) {
			int mh = (int) ((mound - 0.72) / 0.28 * 7) + 1;
			for (int i = 1; i <= mh; i++) w.set(lx, h + i, lz, Blocks.NETHER_WART_BLOCK.defaultBlockState());
		} else if (Noise.rand(seed + 82, x, h, z) < 0.8) {
			w.set(lx, h + 1, lz, Blocks.NETHER_WART.defaultBlockState().setValue(NetherWartBlock.AGE, 3));
		}
	}
}
