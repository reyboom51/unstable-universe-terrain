package dev.unstable.universe.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * The orbital array at the Farlands: 100 stations in a 10 x 10 grid hanging in the sky,
 * alternating Stab Shot and Nuke Shot, joined by bridges, with a control platform on the west side.
 */
public final class Orbitals {
	private Orbitals() {}

	public static final int OX = Regions.FARLANDS + 379; // 12,551,200
	public static final int OZ = -72;
	public static final int SPACING = 16;
	public static final int GRID = 10;
	public static final int COUNT = GRID * GRID;
	public static final int BASE_Y = 240;
	public static final int CONTROL_X = OX - 20;
	public static final int CONTROL_Z = 0;

	public static boolean inArea(int x, int z) {
		return x >= CONTROL_X - 12 && x <= OX + (GRID - 1) * SPACING + 12
				&& z >= OZ - 12 && z <= OZ + (GRID - 1) * SPACING + 12;
	}

	public static boolean isStab(int index) {
		return index % 2 == 0;
	}

	public static String typeName(int index) {
		return isStab(index) ? "Stab Shot" : "Nuke Shot";
	}

	/** The station's core block (crying obsidian); its pressure plate sits on top. */
	public static BlockPos core(int index) {
		int i = index / GRID, j = index % GRID;
		return new BlockPos(OX + i * SPACING, BASE_Y + 1, OZ + j * SPACING);
	}

	/** The station whose pressure plate is at this position, or -1. */
	public static int stationAtPlate(BlockPos plate) {
		if (plate.getY() != BASE_Y + 2) return -1;
		int dx = plate.getX() - OX, dz = plate.getZ() - OZ;
		if (dx < 0 || dz < 0 || dx % SPACING != 0 || dz % SPACING != 0) return -1;
		int i = dx / SPACING, j = dz / SPACING;
		if (i >= GRID || j >= GRID) return -1;
		return i * GRID + j;
	}

	private static final BlockState OBSIDIAN = Blocks.OBSIDIAN.defaultBlockState();
	private static final BlockState IRON = Blocks.IRON_BLOCK.defaultBlockState();
	private static final BlockState BLACKSTONE = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
	private static final BlockState BRICKS = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();

	/** What the array has at a position, or null for nothing. */
	static BlockState blockAt(int x, int y, int z) {
		int ry = y - BASE_Y;
		if (ry < 0 || ry > 4) return null;

		// Control platform.
		int cdx = x - CONTROL_X, cdz = z - CONTROL_Z;
		if (Math.abs(cdx) <= 4 && Math.abs(cdz) <= 4) {
			if (ry == 0) return BRICKS;
			if (ry == 1 && cdx == 0 && cdz == 0) return Blocks.LODESTONE.defaultBlockState();
			if (ry == 1 && (Math.abs(cdx) == 4 || Math.abs(cdz) == 4) && (cdx + cdz) % 2 == 0)
				return Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState();
			if (ry == 2 && Math.abs(cdx) == 4 && Math.abs(cdz) == 4) return Blocks.SOUL_LANTERN.defaultBlockState();
			return null;
		}
		// Bridge from the control platform to the grid.
		if (ry == 0 && z == CONTROL_Z && x > CONTROL_X && x <= OX) return OBSIDIAN;

		int dx = x - OX, dz = z - OZ;
		int span = (GRID - 1) * SPACING;
		if (dx < -3 || dz < -3 || dx > span + 3 || dz > span + 3) return null;
		int i = Math.floorDiv(dx + SPACING / 2, SPACING), j = Math.floorDiv(dz + SPACING / 2, SPACING);
		i = Math.max(0, Math.min(GRID - 1, i));
		j = Math.max(0, Math.min(GRID - 1, j));
		int sx = dx - i * SPACING, sz = dz - j * SPACING;
		int index = i * GRID + j;

		if (Math.abs(sx) <= 3 && Math.abs(sz) <= 3) {
			int ax = Math.abs(sx), az = Math.abs(sz);
			switch (ry) {
				case 0:
					if (ax <= 1 && az <= 1) return BLACKSTONE;
					return (ax == 3 || az == 3) ? IRON : OBSIDIAN;
				case 1:
					if (sx == 0 && sz == 0) return Blocks.CRYING_OBSIDIAN.defaultBlockState();
					if ((ax == 2 && sz == 0) || (az == 2 && sx == 0))
						return Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.UP);
					// fall through to the corner pillars
				case 2:
				case 3:
					if (ry == 2 && sx == 0 && sz == 0) return Blocks.OAK_PRESSURE_PLATE.defaultBlockState();
					if (ax == 3 && az == 3)
						return isStab(index) ? Blocks.RED_CONCRETE.defaultBlockState() : Blocks.ORANGE_CONCRETE.defaultBlockState();
					return null;
				case 4:
					if (ax == 3 && az == 3) return Blocks.LIGHTNING_ROD.defaultBlockState();
					return null;
				default:
					return null;
			}
		}
		if (ry == 0) {
			boolean rowBridge = sz == 0 && dx >= 0 && dx <= span;
			boolean colBridge = sx == 0 && dz >= 0 && dz <= span;
			if (rowBridge || colBridge) return OBSIDIAN;
		}
		return null;
	}

	/** Places the part of the array that falls inside this chunk. */
	public static void place(WorldGenLevel level, ChunkAccess chunk) {
		int bx = chunk.getPos().getMinBlockX(), bz = chunk.getPos().getMinBlockZ();
		if (!inArea(bx, bz) && !inArea(bx + 15, bz + 15) && !inArea(bx, bz + 15) && !inArea(bx + 15, bz)) return;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				for (int y = BASE_Y; y <= BASE_Y + 4; y++) {
					BlockState s = blockAt(bx + lx, y, bz + lz);
					if (s != null) level.setBlock(pos.set(bx + lx, y, bz + lz), s, 2);
				}
			}
		}
	}
}
