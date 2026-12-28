package dev.snapshotrewind;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.dimension.end.EndDragonFight;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * One saved moment. Blocks aren't copied: each level keeps a journal of what every changed block
 * used to be, so saving is instant no matter how big the loaded world is.
 */
class Snapshot {
	final UUID owner;
	final long gameTime;
	final long dayTime;
	final int clearWeatherTime;
	final int rainTime;
	final int thunderTime;
	final boolean raining;
	final boolean thundering;

	final Map<ServerLevel, LevelState> levels = new HashMap<>();
	final Map<UUID, PlayerState> players = new HashMap<>();
	/** Entities that are part of the snapshot. */
	final Set<UUID> known = new HashSet<>();
	/** Entities that appeared afterwards and have to go when rewinding. */
	final Set<UUID> spawned = new HashSet<>();
	/** Chunks that were loaded after the snapshot and are kept loaded for it. */
	int lateChunks;

	Snapshot(UUID owner, ServerLevel overworld) {
		this.owner = owner;
		this.gameTime = overworld.getGameTime();
		this.dayTime = overworld.getDayTime();
		this.clearWeatherTime = overworld.serverLevelData.getClearWeatherTime();
		this.rainTime = overworld.serverLevelData.getRainTime();
		this.thunderTime = overworld.serverLevelData.getThunderTime();
		this.raining = overworld.serverLevelData.isRaining();
		this.thundering = overworld.serverLevelData.isThundering();
	}

	static class LevelState {
		final Long2ObjectOpenHashMap<BlockState> oldBlocks = new Long2ObjectOpenHashMap<>();
		final Long2ObjectOpenHashMap<ChunkState> chunks = new Long2ObjectOpenHashMap<>();
		final List<CompoundTag> entities = new ArrayList<>();
		EndDragonFight.Data dragonFight;
	}

	/** Chests, furnaces, signs... and scheduled ticks (redstone, water and lava in motion). */
	record ChunkState(Map<BlockPos, CompoundTag> blockEntities, ChunkAccess.PackedTicks ticks) {}

	record PlayerState(CompoundTag data, ResourceKey<Level> dimension, UUID vehicle, ProgressState progress) {}
}
