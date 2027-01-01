package dev.unstable.universe.gen;

import java.util.Locale;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The Underworld's regions: uneven patches a few hundred blocks wide, the same in every world. */
public enum UnderRegion {
	ASH(Blocks.GRAVEL, Blocks.BASALT, Blocks.BLACKSTONE, "Ashen Waste"),
	FROST(Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.BLUE_ICE, "Frozen Hollow"),
	BLOOM(Blocks.MOSS_BLOCK, Blocks.MOSS_BLOCK, Blocks.CHERRY_WOOD, "Buried Garden"),
	GEODE(Blocks.CALCITE, Blocks.AMETHYST_BLOCK, Blocks.AMETHYST_BLOCK, "Geode Fields"),
	EMBER(Blocks.MAGMA_BLOCK, Blocks.BLACKSTONE, Blocks.CRYING_OBSIDIAN, "Ember Shore"),
	SILENCE(Blocks.SCULK, Blocks.SCULK, Blocks.POLISHED_DEEPSLATE, "The Silence");

	private static final int CELL = 420;
	private static final long SALT = 0x5EEDCAFEL;

	final Block top, under, spire;
	public final String title;

	UnderRegion(Block top, Block under, Block spire, String title) {
		this.top = top;
		this.under = under;
		this.spire = spire;
		this.title = title;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	static boolean nearKeep(int x, int z, int range) {
		return Math.hypot(x - Landmark.EMBER_KEEP.x, z - Landmark.EMBER_KEEP.z) < range;
	}

	private static UnderRegion ofCell(int i, int k) {
		return values()[(int) (Noise.rand(SALT, i, 0, k) * values().length)];
	}

	private static double cellX(int i, int k) {
		return (i + 0.15 + 0.7 * Noise.rand(SALT + 1, i, 0, k)) * CELL;
	}

	private static double cellZ(int i, int k) {
		return (k + 0.15 + 0.7 * Noise.rand(SALT + 2, i, 0, k)) * CELL;
	}

	public static UnderRegion at(int x, int z) {
		if (nearKeep(x, z, 110)) return EMBER;
		double wx = x + (Noise.value2(SALT + 3, x / 40.0, z / 40.0) - 0.5) * 60;
		double wz = z + (Noise.value2(SALT + 4, x / 40.0, z / 40.0) - 0.5) * 60;
		int ci = Math.floorDiv(x, CELL), ck = Math.floorDiv(z, CELL);
		double best = Double.MAX_VALUE;
		UnderRegion region = ASH;
		for (int i = ci - 1; i <= ci + 1; i++) {
			for (int k = ck - 1; k <= ck + 1; k++) {
				double dx = cellX(i, k) - wx, dz = cellZ(i, k) - wz, d = dx * dx + dz * dz;
				if (d < best) {
					best = d;
					region = ofCell(i, k);
				}
			}
		}
		return region;
	}

	/** The middle of the closest patch of this region, as {x, z}. */
	public int[] nearest(int x, int z) {
		int ci = Math.floorDiv(x, CELL), ck = Math.floorDiv(z, CELL);
		double best = Double.MAX_VALUE;
		int[] out = {x, z};
		for (int i = ci - 12; i <= ci + 12; i++) {
			for (int k = ck - 12; k <= ck + 12; k++) {
				if (ofCell(i, k) != this) continue;
				double d = Math.hypot(cellX(i, k) - x, cellZ(i, k) - z);
				if (d < best) {
					best = d;
					out = new int[] {(int) cellX(i, k), (int) cellZ(i, k)};
				}
			}
		}
		return out;
	}
}
