package dev.unstable.universe.gen;

import java.util.EnumSet;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;

/** Fast block access to a chunk during generation, writing straight into its sections. */
public final class ChunkWriter {
	public static final BlockState AIR = Blocks.AIR.defaultBlockState();

	public final ChunkAccess chunk;
	public final int minY;
	/** Exclusive. */
	public final int topY;
	public final int baseX;
	public final int baseZ;

	public ChunkWriter(ChunkAccess chunk) {
		this.chunk = chunk;
		this.minY = chunk.getMinY();
		this.topY = chunk.getMinY() + chunk.getHeight();
		this.baseX = chunk.getPos().getMinBlockX();
		this.baseZ = chunk.getPos().getMinBlockZ();
	}

	public void set(int lx, int y, int lz, BlockState state) {
		if (y < minY || y >= topY) return;
		LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
		section.setBlockState(lx, y & 15, lz, state, false);
	}

	public BlockState get(int lx, int y, int lz) {
		if (y < minY || y >= topY) return AIR;
		LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
		return section.getBlockState(lx, y & 15, lz);
	}

	public void clearColumn(int lx, int lz) {
		for (int y = minY; y < topY; y++) set(lx, y, lz, AIR);
	}

	/** Highest non-air block in a column, or minY - 1. */
	public int top(int lx, int lz) {
		for (int y = topY - 1; y >= minY; y--) {
			if (!get(lx, y, lz).isAir()) return y;
		}
		return minY - 1;
	}

	public void finish() {
		Heightmap.primeHeightmaps(chunk, EnumSet.of(
				Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG,
				Heightmap.Types.MOTION_BLOCKING, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.WORLD_SURFACE));
	}
}
