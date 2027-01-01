package dev.unstable.universe.gen;

import static dev.unstable.universe.gen.Landmark.AIR;
import static dev.unstable.universe.gen.Landmark.ladder;
import static dev.unstable.universe.gen.Landmark.s;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The places people live in. Pure functions from an offset to a block; h is the height above the place's own ground. */
final class Towns {
	private Towns() {}

	/** Half the width of the lava pit in the middle of the keep. */
	static final int PIT = 6;

	private static BlockState leaves(Block block) {
		return s(block).setValue(LeavesBlock.PERSISTENT, true);
	}

	/** Open air above a place, cut wider the higher it goes so that hills slope down to it. */
	private static BlockState sky(double d, double edge, int h, int top) {
		return h > 0 && h <= top && d <= edge + h * 0.8 ? AIR : null;
	}

	/** A walled castle. With a trap, new arrivals drop into lava in the middle of the yard. */
	static BlockState keep(int dx, int h, int dz, boolean trap) {
		int m = Math.max(Math.abs(dx), Math.abs(dz));
		double d = Math.hypot(dx, dz);
		Block wall = trap ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.STONE_BRICKS;
		Block dark = trap ? Blocks.DEEPSLATE_TILES : Blocks.POLISHED_ANDESITE;
		Block roof = trap ? Blocks.RED_NETHER_BRICKS : Blocks.BLUE_TERRACOTTA;
		Block accent = trap ? Blocks.RED_WOOL : Blocks.LIGHT_BLUE_WOOL;
		if (trap && m <= PIT + 1 && h >= -7 && h <= 0) {
			if (m == PIT + 1) return s(h == 0 ? Blocks.CHISELED_POLISHED_BLACKSTONE : wall);
			return h == -7 ? s(wall) : h >= -5 && h < 0 ? s(Blocks.LAVA) : h == -6 ? s(Blocks.MAGMA_BLOCK) : AIR;
		}
		// Corner towers.
		double td = Math.hypot(Math.abs(dx) - 26, Math.abs(dz) - 26);
		if (h >= 0 && td <= 5.5) {
			if (h <= 20) {
				if (td > 4.5) return s(h % 7 == 4 && (Math.abs(dx) == 26 || Math.abs(dz) == 26) ? Blocks.SHROOMLIGHT : h % 7 == 0 ? dark : wall);
				return h % 7 == 0 ? s(Blocks.DARK_OAK_PLANKS) : AIR;
			}
		}
		if (h > 20 && h <= 32 && td <= 6.5 - (h - 21) * 0.55) return s(roof);
		if (h > 32 && h <= 35 && td < 1) return s(accent);
		boolean gate = (Math.abs(dx) <= 2 || Math.abs(dz) <= 2) && h >= 1 && h <= 6;
		if (m >= 25 && m <= 27 && h <= 12 && h >= 0) {
			if (gate) return AIR;
			if (h == 12) return m == 26 ? AIR : (dx + dz) % 2 == 0 ? s(wall) : AIR;
			int side = Math.min(Math.abs(dx), Math.abs(dz));
			if (m == 27 && h >= 7 && h <= 10 && (side == 0 || side == 12)) return s(h == 8 ? Blocks.GOLD_BLOCK : accent);
			return s(h == 0 ? dark : Noise.rand(351, dx, h, dz) < 0.12 && trap ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : wall);
		}
		if (m < 25 && h >= 0) {
			// The throne hall along the north wall.
			int ax = Math.abs(dx);
			if (dz >= -23 && dz <= -12 && ax <= 11 && h <= 18) {
				boolean side = ax == 11 || dz == -23 || dz == -12;
				if (h == 0) return s(ax <= 1 ? accent : dark);
				if (h > 9) {
					int slope = 9 + (12 - ax) * 2 / 3;
					if (h == slope || h == slope + 1) return s(roof);
					return h < slope ? (dz == -23 || dz == -12 ? s(wall) : AIR) : AIR;
				}
				if (side) {
					if (dz == -12 && ax <= 2 && h <= 5) return AIR;
					return s(h >= 3 && h <= 6 && (ax + dz) % 4 == 0 ? Blocks.ORANGE_STAINED_GLASS : ax == 11 && (dz == -23 || dz == -12) ? dark : wall);
				}
				if (dz <= -20 && ax <= 3 && h == 1) return s(dark);
				if (dz == -22 && ax <= 1 && h >= 2 && h <= 5) return s(h == 5 && ax != 0 ? Blocks.SHROOMLIGHT : Blocks.GOLD_BLOCK);
				if (dz == -21 && ax == 0 && h == 2) return s(Blocks.GOLD_BLOCK);
				if (h == 1 && ax == 8 && dz == -21) return s(Blocks.CHEST);
				if (ax == 6 && (dz == -19 || dz == -15)) return s(h == 9 ? Blocks.SHROOMLIGHT : wall);
				return AIR;
			}
			if (h == 0) return s(m == 24 || Noise.rand(352, dx, 0, dz) < 0.25 ? dark : Noise.rand(353, dx, 0, dz) < 0.2 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.DEEPSLATE_BRICKS);
			if (ax == 16 && Math.abs(dz) == 5 && h <= 3) return s(h == 1 ? wall : h == 2 ? Blocks.NETHERRACK : Blocks.FIRE);
			if (!trap && m <= 1 && h <= 4) return s(h == 4 ? Blocks.SEA_LANTERN : Blocks.QUARTZ_PILLAR);
			return h <= 40 ? AIR : null;
		}
		if (!trap) {
			if (d > 44) return sky(d, 44, h, 40);
			return h <= 0 ? s(h == 0 ? Math.min(Math.abs(dx), Math.abs(dz)) <= 2 ? Blocks.STONE_BRICKS : Blocks.GRASS_BLOCK : Blocks.DIRT) : h <= 40 ? AIR : null;
		}
		return wasteland(dx, h, dz, d);
	}

	/** Blown-up ground with heaps of rubble that players built and lost. */
	private static BlockState wasteland(int dx, int h, int dz, double d) {
		if (d > 78) return sky(d, 78, h, 40);
		boolean road = dx < -27 && Math.abs(dz) <= 2;
		double lump = Noise.value2(354, dx / 7.0, dz / 7.0), heap = Noise.value2(355, dx / 3.0, dz / 3.0);
		int top = road ? 0 : (int) Math.round((lump - 0.5) * 7 * Math.min(1, (d - 26) / 10)) + (heap > 0.9 && d > 36 ? 4 : 0);
		if (h > top) return h <= 40 ? AIR : null;
		if (road) return s(Blocks.OBSIDIAN);
		double r = Noise.rand(356, dx, h, dz);
		if (heap > 0.9 && d > 36 && h > top - 4) return s(r < 0.6 ? Blocks.COBBLESTONE : r < 0.85 ? Blocks.DIRT : r < 0.95 ? Blocks.OAK_PLANKS : Blocks.OBSIDIAN);
		double patch = Noise.value2(357, dx / 9.0, dz / 9.0) + (r - 0.5) * 0.14;
		return s(patch < 0.3 ? Blocks.SOUL_SAND : patch < 0.46 ? Blocks.COARSE_DIRT : patch < 0.62 ? Blocks.GRAVEL : patch < 0.76 ? Blocks.TUFF : Blocks.NETHERRACK);
	}

	/** The obsidian road out of spawn, with a parapet and lamps. */
	static BlockState road(int dx, int h, int dz) {
		int az = Math.abs(dz);
		if (h == 0) return s(az == 3 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN);
		if (h < 0) return h == -1 || Math.floorMod(dx, 16) <= 1 && az <= 1 ? s(Blocks.OBSIDIAN) : null;
		if (az == 3 && h == 1) return s(Math.floorMod(dx, 12) == 0 ? Blocks.SHROOMLIGHT : Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
		return AIR;
	}

	/** One house on a cell, or null for the yard round it. The door is on the south side. */
	private static BlockState house(int cx, int cz, int ix, int h, int iz, Block wall, Block frame, Block roof) {
		int half = 5, ax = Math.abs(ix), az = Math.abs(iz);
		if (ax > half + 1 || az > half) return null;
		int tall = Noise.rand(361, cx, 0, cz) < 0.45 ? 4 : 8;
		int slope = tall + 1 + (half + 1 - ax);
		if (h > tall && h <= tall + 8) {
			if (h == slope) return ax == 0 ? s(roof) : stairs(roof, ix > 0 ? Direction.WEST : Direction.EAST);
			if (h > slope || ax > half) return null;
			return az == half ? s(frame) : AIR;
		}
		if (ax > half || h > tall + 8) return null;
		if (h == 0) return s(Blocks.SPRUCE_PLANKS);
		if (ax == half && az == half) return s(frame);
		if (ax == half || az == half) {
			if (iz == half && ix == 0 && h <= 2) return AIR;
			if (h % 4 == 0) return s(frame);
			return h % 4 >= 2 && (ax == 2 || az == 2) ? s(Blocks.GLASS) : s(wall);
		}
		if (ix == -4 && iz == 0 && tall == 8 && h <= 5) return ladder(Direction.EAST);
		if (h == 4 && tall == 8) return s(ax + az == 0 ? Blocks.OCHRE_FROGLIGHT : Blocks.SPRUCE_PLANKS);
		if (h == tall && ax + az == 0) return s(Blocks.OCHRE_FROGLIGHT);
		if (h == 1 && iz == -4) return ix == 4 ? s(Blocks.CRAFTING_TABLE) : ix == 3 ? s(Blocks.FURNACE) : ix == -3 && Noise.rand(362, cx, 0, cz) < 0.25 ? s(Blocks.CHEST) : ix == -4 ? s(Blocks.BARREL) : AIR;
		return AIR;
	}

	private static BlockState stairs(Block roof, Direction up) {
		Block b = roof == Blocks.DARK_OAK_PLANKS ? Blocks.DARK_OAK_STAIRS : roof == Blocks.BRICKS ? Blocks.BRICK_STAIRS : roof == Blocks.DEEPSLATE_TILES ? Blocks.DEEPSLATE_TILE_STAIRS : Blocks.SPRUCE_STAIRS;
		return s(b).setValue(StairBlock.FACING, up);
	}

	/** A walled town of small houses round a square. Style 0 is Capital City, 1 is Merchant City. */
	static BlockState town(int dx, int h, int dz, int radius, int style) {
		double d = Math.hypot(dx, dz);
		if (d > radius) return sky(d, radius, h, 40);
		boolean avenue = Math.abs(dz) <= 3 || Math.abs(dx) <= 3;
		Block stone = style == 0 ? Blocks.STONE_BRICKS : Blocks.SMOOTH_SANDSTONE;
		if (h < 0) return s(h > -4 ? Blocks.DIRT : Blocks.STONE);
		if (d > radius - 4) {
			boolean gate = avenue && h >= 1 && h <= 7;
			if (gate) return AIR;
			if (h <= 9) return s(h == 0 || h == 9 ? style == 0 ? Blocks.POLISHED_ANDESITE : Blocks.CUT_SANDSTONE : stone);
			if (h == 10 && (d > radius - 1 || d < radius - 3)) return (dx + dz) % 2 == 0 ? s(stone) : AIR;
			return h <= 40 ? AIR : null;
		}
		// The square, with a fountain.
		if (d <= 13) {
			if (h == 0) return s(d <= 5 ? d <= 4 ? Blocks.WATER : stone : (dx + dz) % 2 == 0 ? stone : Blocks.POLISHED_ANDESITE);
			if (h == 1 && d <= 5 && d > 4) return s(stone);
			if (d < 1.2 && h <= 5) return s(h == 5 ? Blocks.SEA_LANTERN : h == 4 && style == 0 ? Blocks.EMERALD_BLOCK : stone);
			if (style == 1 && d > 8) {
				BlockState stall = stall(dx, h, dz);
				if (stall != null) return stall;
			}
			return h <= 40 ? AIR : null;
		}
		int cell = 16, cx = Math.floorDiv(dx + 8, cell), cz = Math.floorDiv(dz + 8, cell);
		int ix = dx - cx * cell, iz = dz - cz * cell;
		boolean fits = Math.hypot(cx * cell, cz * cell) < radius - 13 && Math.hypot(cx * cell, cz * cell) > 20 && !avenue && cx != 0 && cz != 0;
		double kind = Noise.rand(363 + style, cx, 0, cz);
		if (fits && kind > 0.12) {
			Block[][] looks = style == 0
					? new Block[][] {{Blocks.OAK_PLANKS, Blocks.OAK_LOG, Blocks.DARK_OAK_PLANKS}, {Blocks.WHITE_TERRACOTTA, Blocks.DARK_OAK_LOG, Blocks.DEEPSLATE_TILES}, {Blocks.STONE_BRICKS, Blocks.SPRUCE_LOG, Blocks.SPRUCE_PLANKS}}
					: new Block[][] {{Blocks.YELLOW_TERRACOTTA, Blocks.STRIPPED_OAK_LOG, Blocks.BRICKS}, {Blocks.CUT_SANDSTONE, Blocks.ACACIA_LOG, Blocks.BRICKS}, {Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_PLANKS}};
			Block[] look = looks[(int) (Noise.rand(365, cx, 0, cz) * looks.length)];
			BlockState b = house(cx + 50 * style, cz, ix, h, iz, look[0], look[1], look[2]);
			if (b != null) return b;
		}
		int m = Math.max(Math.abs(ix), Math.abs(iz));
		if (h == 0) return s(avenue || m >= 7 || !fits ? Noise.rand(366, dx, 0, dz) < 0.2 ? Blocks.COBBLESTONE : stone : Blocks.GRASS_BLOCK);
		if (fits && kind <= 0.12) { // a garden with a tree
			if (ix == 0 && iz == 0 && h <= 5) return s(Blocks.OAK_LOG);
			if (h >= 4 && ix * ix + iz * iz + (h - 6) * (h - 6) <= 9) return leaves(Blocks.OAK_LEAVES);
		}
		if (Math.abs(ix) == 7 && Math.abs(iz) == 7 && !avenue && h <= 4) return s(h == 4 ? Blocks.LANTERN : Blocks.OAK_FENCE);
		return h <= 40 ? AIR : null;
	}

	/** Eight market stalls round the square. */
	private static BlockState stall(int dx, int h, int dz) {
		int px = Math.abs(Math.abs(dx) - 7), pz = Math.abs(Math.abs(dz) - 7);
		if (px > 2 || pz > 2 || h > 5) return null;
		if (h == 4) return s((dx & 1) == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
		if (px == 2 && pz == 2 && h <= 3) return s(Blocks.OAK_FENCE);
		if (h == 1 && pz == 2) return s(px == 0 ? Blocks.BARREL : Blocks.SPRUCE_PLANKS);
		return h <= 3 ? AIR : null;
	}

	/** The people who live beside the Far Lands wall: farmers on one side, builders and warriors on the other. */
	static BlockState farPeople(int dx, int h, int dz) {
		double d = Math.hypot(dx, dz);
		if (d > 62) return sky(d, 62, h, 40);
		if (h < 0) return s(h > -4 ? Blocks.DIRT : Blocks.STONE);
		boolean path = Math.abs(dz) <= 2 || Math.abs(dx) <= 2;
		if (d > 59) return path && h >= 1 && h <= 6 ? AIR : h <= 6 ? s(h == 0 ? Blocks.GRASS_BLOCK : Blocks.SPRUCE_LOG) : h == 7 && (dx + dz) % 2 == 0 ? s(Blocks.SPRUCE_LOG) : h <= 40 ? AIR : null;
		if (d <= 9) {
			if (h == 0) return s(Blocks.STONE_BRICKS);
			if (h == 1 && d < 1) return s(Blocks.CAMPFIRE);
			if (h == 1 && d > 5 && d < 6.5 && !path) return s(Blocks.SPRUCE_SLAB);
			return h <= 40 ? AIR : null;
		}
		if (path) return h == 0 ? s(Blocks.DIRT_PATH) : h <= 40 ? AIR : null;
		if (dx < 0) { // fields
			int fx = Math.floorMod(dx, 9), fz = Math.floorMod(dz, 14);
			if (h == 0) return s(fx == 4 ? Blocks.WATER : fz == 0 || fx == 0 ? Blocks.DIRT_PATH : Blocks.FARMLAND);
			if (h == 1 && fx != 4 && fz != 0 && fx != 0) return (Math.floorDiv(dz, 14) & 1) == 0 ? s(Blocks.WHEAT).setValue(net.minecraft.world.level.block.CropBlock.AGE, 7)
					: s(Blocks.CARROTS).setValue(net.minecraft.world.level.block.CropBlock.AGE, 7);
			return h <= 40 ? AIR : null;
		}
		int cell = 16, cx = Math.floorDiv(dx + 8, cell), cz = Math.floorDiv(dz + 8, cell), ix = dx - cx * cell, iz = dz - cz * cell;
		if (cx > 0 && cz != 0 && Math.hypot(cx * cell, cz * cell) < 48) {
			BlockState b = house(cx + 200, cz, ix, h, iz, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_LOG, Blocks.DARK_OAK_PLANKS);
			if (b != null) return b;
		}
		return h == 0 ? s(Blocks.GRASS_BLOCK) : h <= 40 ? AIR : null;
	}

	static BlockState banditCamp(int dx, int h, int dz) {
		double d = Math.hypot(dx, dz);
		if (d > 24) return sky(d, 24, h, 30);
		if (h < 0) return s(Blocks.DIRT);
		if (h == 0) return s(d <= 2 ? Blocks.COBBLESTONE : Noise.rand(371, dx, 0, dz) < 0.6 ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH);
		if (d > 22 && h <= 4 && !(Math.abs(dx) <= 2) && Noise.rand(372, dx, 0, dz) < 0.85) return s(h == 4 && (dx + dz) % 2 != 0 ? Blocks.AIR : Blocks.STRIPPED_SPRUCE_LOG);
		if (h == 1 && d < 1) return s(Blocks.CAMPFIRE);
		// Four tents facing the fire.
		int tx = Math.abs(dx) - 11, tz = Math.abs(dz) - 11;
		if (Math.abs(tz) <= 4 && Math.abs(tx) <= 4 && h <= 4) {
			if (h == 4 - Math.abs(tx) + (Math.abs(tx) == 4 ? 1 : 0)) return s(dx > 0 == dz > 0 ? Blocks.BLACK_WOOL : Blocks.BROWN_WOOL);
			if (h < 4 - Math.abs(tx)) return h == 1 && tz == 3 && tx == 0 ? s(Blocks.CHEST) : tz == 4 ? s(Blocks.GRAY_WOOL) : AIR;
		}
		return h <= 30 ? AIR : null;
	}

	/** Lakerek's temple: steps, a ring of columns, a hall with a throne, and the bell that wakes him. */
	static BlockState temple(int dx, int h, int dz) {
		int ax = Math.abs(dx), az = Math.abs(dz);
		double d = Math.hypot(dx, dz);
		if (h < 0) return ax <= 34 && az <= 42 ? s(Blocks.CALCITE) : null;
		for (int step = 0; step < 4; step++) {
			if (h == step && ax <= 34 - step * 2 && az <= 42 - step * 2) return s(step == 3 && ax == 5 && az % 6 == 0 ? Blocks.SEA_LANTERN : step == 3 && (ax == 0 || (dx + dz) % 6 == 0) ? Blocks.GOLD_BLOCK : step % 2 == 0 ? Blocks.CALCITE : Blocks.SMOOTH_QUARTZ);
		}
		if (h <= 3) return d <= 56 ? h == 0 ? s(Blocks.MOSS_BLOCK) : AIR : null;
		boolean edge = (ax == 26 && az <= 34 || az == 34 && ax <= 26);
		if (h <= 19) {
			// Columns.
			int px = Math.floorMod(dx + 26, 13), pz = Math.floorMod(dz + 34, 17 / 2);
			if (edge && (ax == 26 ? pz == 2 : px == 0)) return s(h == 4 || h == 19 ? Blocks.GOLD_BLOCK : Blocks.QUARTZ_PILLAR);
			if ((ax == 25 || ax == 27) && az <= 34 && pz == 2 || (az == 33 || az == 35) && ax <= 26 && px == 0) return h == 4 || h == 19 ? s(Blocks.CHISELED_QUARTZ_BLOCK) : AIR;
			// The hall.
			if ((ax == 17 && az <= 25 || az == 25 && ax <= 17)) {
				if (dz == 25 && ax <= 4 && h <= 13) return AIR;
				if (ax == 17 && h >= 8 && h <= 15 && az % 6 <= 1) return s(Blocks.CYAN_STAINED_GLASS);
				return s(h == 4 || h == 19 ? Blocks.DARK_PRISMARINE : Blocks.CALCITE);
			}
			if (ax < 17 && az < 25) {
				if (dz <= -17 && ax <= 7 && h == 4) return s(Blocks.DARK_PRISMARINE);
				if (dz <= -20 && ax <= 5 && h == 5) return s(Blocks.DARK_PRISMARINE);
				if (dz == -24 && ax <= 2 && h <= 12) return s(ax == 2 || h == 12 ? Blocks.GOLD_BLOCK : Blocks.CRYING_OBSIDIAN);
				if (dz == 8 && dx == 0) return h == 4 ? s(Blocks.CHISELED_QUARTZ_BLOCK) : h == 5 ? s(Blocks.BELL) : AIR;
				if (ax == 10 && az % 10 == 4) return s(h == 6 || h == 10 || h == 16 ? Blocks.SEA_LANTERN : Blocks.QUARTZ_PILLAR);
				if (ax == 6 && dz == -18 && h == 5) return s(Blocks.CHEST);
				if (ax <= 1 && h == 4 && dz > -17 && dz < 25) return s(Blocks.RED_CARPET);
				return AIR;
			}
			return d <= 56 ? AIR : null;
		}
		// Gabled copper roof.
		if (ax <= 29 && az <= 37) {
			int slope = 20 + (30 - ax) / 2;
			if (h == 20) return s(ax == 29 || az == 37 ? Blocks.GOLD_BLOCK : Blocks.SMOOTH_QUARTZ);
			if (h == slope || h == slope + 1 && ax <= 1) return s(ax == 0 ? Blocks.GOLD_BLOCK : Blocks.WAXED_OXIDIZED_CUT_COPPER);
			if (h < slope && az >= 35) return s(h > 23 && Math.hypot(dx, h - 27) < 3 ? Blocks.GOLD_BLOCK : Blocks.CALCITE);
			return h < slope ? AIR : d <= 56 && h <= 45 ? AIR : null;
		}
		return d <= 56 && h <= 45 ? AIR : null;
	}

	/** The City of Gods: a white and gold disc in the sky, one great dome in the middle of rings of smaller ones. */
	static BlockState cityOfGods(int dx, int h, int dz) {
		double d = Math.hypot(dx, dz);
		// The grid stops well short of the city, so it hangs in open sky.
		if (d > 118 || h < -50 || h > 95) return Math.sqrt(d * d + h * h * 0.8) <= 156 ? AIR : null;
		if (h < 0) {
			double r = 116 * Math.pow(Math.max(0, 1 + h / 50.0), 0.55);
			if (d > r) {
				// Water spilling over the rim in eight places.
				double spill = Math.abs(Math.floorMod((int) Math.round(Math.atan2(dz, dx) * 180 / Math.PI) + 360, 45) - 22);
				return d > 116 && d < 118 && spill <= 1 ? s(Blocks.LIGHT_BLUE_STAINED_GLASS) : AIR;
			}
			return s(h > -4 ? Blocks.SMOOTH_QUARTZ : Noise.rand(381, dx, h, dz) < 0.1 ? Blocks.GOLD_BLOCK : Blocks.CALCITE);
		}
		if (d > 116) return AIR;
		if (d > 111) {
			boolean gate = Math.abs(dx) <= 4 || Math.abs(dz) <= 4;
			if (h == 0) return s(Blocks.QUARTZ_BRICKS);
			if (gate && h <= 9) return AIR;
			if (h <= 14) return s(h == 13 ? Blocks.GOLD_BLOCK : h == 14 ? d > 115 || d < 112 ? Blocks.QUARTZ_BRICKS : Blocks.AIR : Blocks.QUARTZ_BRICKS);
			return AIR;
		}
		BlockState b = dome(dx, h, dz, 26, 26, true);
		if (b != null) return b;
		for (int i = 0; i < 6; i++) {
			double a = Math.PI / 3 * i + Math.PI / 6;
			b = dome(dx - (int) Math.round(Math.cos(a) * 62), h, dz - (int) Math.round(Math.sin(a) * 62), 13, 13, false);
			if (b != null) return b;
		}
		for (int i = 0; i < 12; i++) {
			double a = Math.PI / 6 * i + Math.PI / 12;
			int sx = dx - (int) Math.round(Math.cos(a) * 94), sz = dz - (int) Math.round(Math.sin(a) * 94);
			double sd = Math.hypot(sx, sz);
			if (sd <= 5.5 && h <= 24) return h == 0 ? s(Blocks.GOLD_BLOCK) : sd > 4.5 ? s(h % 8 == 0 ? Blocks.GOLD_BLOCK : h % 8 == 4 && (sx == 0 || sz == 0) ? Blocks.SEA_LANTERN : Blocks.SMOOTH_QUARTZ) : h <= 3 && false ? AIR : s(Blocks.CALCITE);
			if (h > 24 && h <= 42 && sd <= 6.5 - (h - 25) * 0.38) return s(Blocks.GOLD_BLOCK);
		}
		boolean avenue = Math.abs(dx) <= 4 || Math.abs(dz) <= 4;
		boolean ring = d > 40 && d < 45 || d > 78 && d < 83;
		if (h == 0) {
			if (avenue || ring) return s(Math.abs(dx) == 4 || Math.abs(dz) == 4 || d > 40 && d < 41 || d > 82 && d < 83 ? Blocks.GOLD_BLOCK : Blocks.SMOOTH_QUARTZ);
			return s(Noise.value2(382, dx / 10.0, dz / 10.0) > 0.52 ? Blocks.GRASS_BLOCK : Blocks.QUARTZ_BRICKS);
		}
		if (!avenue && !ring) {
			// Trees in the gardens.
			int gx = Math.floorMod(dx, 11) - 5, gz = Math.floorMod(dz, 11) - 5, tx = dx - gx, tz = dz - gz;
			double td = Math.hypot(tx, tz);
			if (Noise.rand(383, tx, 0, tz) < 0.35 && td > 47 && td < 105 && !(td > 74 && td < 87)) {
				if (gx == 0 && gz == 0 && h <= 5) return s(Blocks.CHERRY_LOG);
				if (h >= 4 && gx * gx + gz * gz + (h - 6) * (h - 6) <= 8) return leaves(Blocks.CHERRY_LEAVES);
			}
		}
		if (Math.abs(Math.abs(dx) - 6) == 0 && Math.abs(Math.abs(dz) - 6) == 0 && h <= 5) return s(h == 5 ? Blocks.SEA_LANTERN : Blocks.QUARTZ_PILLAR);
		return AIR;
	}

	/** A round hall of the given radius with a gold dome. Doors on all four sides. */
	private static BlockState dome(int dx, int h, int dz, int r, int walls, boolean great) {
		double d = Math.hypot(dx, dz);
		if (d > r + 1.5) return null;
		if (h == 0) return s(d > r ? Blocks.GOLD_BLOCK : ((int) d) % 6 == 0 ? Blocks.GOLD_BLOCK : Blocks.SMOOTH_QUARTZ);
		if (h <= walls) {
			boolean door = Math.min(Math.abs(dx), Math.abs(dz)) <= (great ? 4 : 2) && h <= (great ? 10 : 5);
			if (d > r - 1) {
				if (door) return AIR;
				if (h == walls || h == walls - 1) return s(Blocks.GOLD_BLOCK);
				boolean column = Math.floorMod((int) Math.round(Math.atan2(dz, dx) * r), 7) == 0;
				if (d > r + 0.5) return column ? s(Blocks.QUARTZ_PILLAR) : AIR;
				return s(!column && h % 9 >= 4 && h % 9 <= 7 ? Blocks.YELLOW_STAINED_GLASS : Blocks.SMOOTH_QUARTZ);
			}
			if (great && h == walls - 4 && d > r - 5) return s(Blocks.SMOOTH_QUARTZ);
			if (great && d <= 6 && h <= 2) return s(h == 2 && d > 5 ? Blocks.AIR : Blocks.GOLD_BLOCK);
			if (great && d <= 1.5 && h <= 6) return s(h == 6 ? Blocks.BEACON : Blocks.DIAMOND_BLOCK);
			if (great && h == 1 && Math.abs(dx) == 18 && Math.abs(dz) == 12) return s(Blocks.CHEST);
			return AIR;
		}
		double dome = Math.sqrt(dx * dx + dz * dz + (h - walls) * (h - walls));
		if (dome <= r + 0.5 && dome > r - 1.2) return s(Math.floorMod((int) Math.round(Math.atan2(dz, dx) * 8 / Math.PI * 2), 4) == 0 && h < walls + r - 4 ? Blocks.QUARTZ_BRICKS : Blocks.GOLD_BLOCK);
		if (dome < r) return dome < 2.5 && great ? s(Blocks.SEA_LANTERN) : AIR;
		if (h <= walls + r + (great ? 12 : 6) && d < (great ? 2 : 1)) return s(Blocks.GOLD_BLOCK);
		return null;
	}

	/** A pirate island and the ship that lies off it. Sea level is h 0. */
	static BlockState pirates(int dx, int h, int dz) {
		double d = Math.hypot(dx, dz);
		// The ship, south of the island.
		int sz = dz - 52, bx = dx;
		double hull = Math.sqrt(bx * bx / 484.0 + sz * sz / 49.0 + Math.pow(Math.min(0, h - 4) / 8.0, 2));
		if (h >= -4 && h <= 4 && hull <= 1) {
			if (h == 4 || hull > 0.82 || h == -4) return s(h == 4 ? Blocks.SPRUCE_PLANKS : h == 2 ? Blocks.GOLD_BLOCK : Blocks.DARK_OAK_PLANKS);
			return h == 1 ? s(Blocks.SPRUCE_PLANKS) : bx == 0 && sz == 0 && h == 2 ? s(Blocks.CHEST) : AIR;
		}
		if (h == 5 && Math.abs(sz) <= 7 && Math.abs(bx) <= 22) {
			double rail = Math.sqrt(bx * bx / 484.0 + sz * sz / 49.0);
			if (rail <= 1 && rail > 0.82) return s(Blocks.DARK_OAK_FENCE);
		}
		if (h > 4 && h <= 34 && sz == 0 && (bx == -9 || bx == 9)) return s(Blocks.STRIPPED_DARK_OAK_LOG);
		if ((bx == -8 || bx == 10) && Math.abs(sz) <= 7 && (h >= 10 && h <= 19 || h >= 22 && h <= 30)) return s(Math.abs(sz) <= 1 && h >= 13 && h <= 16 ? Blocks.WHITE_WOOL : Blocks.BLACK_WOOL);
		// The jetty.
		if (Math.abs(dx) <= 1 && dz >= 30 && dz <= 45) return h == 2 ? s(Blocks.SPRUCE_PLANKS) : h < 2 && h >= -20 && dz % 5 == 0 && dx != 0 ? s(Blocks.SPRUCE_LOG) : h > 2 && h < 6 ? AIR : null;
		int top = (int) Math.round(5 * Math.sqrt(Math.max(0, 1 - d * d / 1444)) + Noise.value2(391, dx / 8.0, dz / 8.0) * 1.5);
		if (h <= 0) return d < 38 - h * 0.7 ? s(h > -4 ? Blocks.SAND : Blocks.SANDSTONE) : null;
		if (d >= 38) return h <= 30 ? null : null;
		// Huts, on ground flattened for them.
		int hx = Math.abs(Math.abs(dx) - 15), hz = Math.abs(Math.abs(dz) - 13);
		if (hx <= 5 && hz <= 5) top = 3;
		if (hx <= 4 && hz <= 4 && h >= 3 && h <= 9) {
			if (h == 3) return s(Blocks.SPRUCE_PLANKS);
			if (h >= 8) return hx + (h - 8) <= 4 ? s(Blocks.DARK_OAK_PLANKS) : AIR;
			if (hx == 4 || hz == 4) return hx == 0 && h <= 5 ? AIR : s(hx == 4 && hz == 4 ? Blocks.DARK_OAK_LOG : h == 5 && hx == 2 ? Blocks.GLASS : Blocks.SPRUCE_PLANKS);
			return h == 7 && hx == 0 && hz == 0 ? s(Blocks.OCHRE_FROGLIGHT) : h == 4 && hx == 3 && hz == 3 && dx > 0 && dz > 0 ? s(Blocks.CHEST) : AIR;
		}
		if (h <= top) return s(h == top && h > 3 && !(hx <= 5 && hz <= 5) ? Blocks.GRASS_BLOCK : Blocks.SAND);
		// Palms.
		int px = Math.floorMod(dx, 13) - 6, pz = Math.floorMod(dz, 13) - 6;
		if (d < 30 && !(Math.abs(Math.abs(dx - px) - 15) <= 6 && Math.abs(Math.abs(dz - pz) - 13) <= 6)) {
			if (px == 0 && pz == 0 && h <= 11) return s(Blocks.JUNGLE_LOG);
			if (h == 11 + 1 - Math.max(Math.abs(px), Math.abs(pz)) / 3 && (px == 0 || pz == 0 || Math.abs(px) == Math.abs(pz)) && Math.max(Math.abs(px), Math.abs(pz)) <= 4) return leaves(Blocks.JUNGLE_LEAVES);
		}
		return h <= 30 ? AIR : null;
	}
}
