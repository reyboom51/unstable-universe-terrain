package dev.unstable.universe.gen;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.ProtoChunk;

import dev.unstable.universe.Settings;
import dev.unstable.universe.Settings.Option;

/** Takes villagers, ancient debris and elytra out of chunks while they generate. Nothing a player placed is ever touched. */
final class Scarcity {
	private Scarcity() {}

	static void apply(WorldGenLevel level, ChunkAccess chunk, String mode) {
		int x = chunk.getPos().getMinBlockX(), z = chunk.getPos().getMinBlockZ();
		double distance = Math.hypot(x, z);
		switch (mode) {
			case "overworld" -> {
				if (Settings.on(Option.NO_VILLAGERS) && !Regions.zoneAt(x, z).full && chunk instanceof ProtoChunk proto) {
					proto.getEntities().removeIf(tag -> tag.getStringOr("id", "").equals("minecraft:villager"));
				}
			}
			case "nether" -> {
				int limit = Settings.get(Option.RARE_NETHERITE);
				if (distance >= limit + 32) return;
				// Ore can spill into a neighbour that was finished earlier, so look there too.
				for (int dx = -1; dx <= 1; dx++) {
					for (int dz = -1; dz <= 1; dz++) {
						if (Math.hypot(x + dx * 16, z + dz * 16) < limit) removeDebris(level.getChunk(chunk.getPos().x + dx, chunk.getPos().z + dz));
					}
				}
			}
			case "end" -> {
				if (distance < Settings.get(Option.RARE_ELYTRA) && chunk instanceof ProtoChunk proto) proto.getEntities().removeIf(Scarcity::holdsElytra);
			}
			default -> {}
		}
	}

	private static boolean holdsElytra(CompoundTag tag) {
		return tag.getStringOr("id", "").equals("minecraft:item_frame")
				&& tag.getCompoundOrEmpty("Item").getStringOr("id", "").equals("minecraft:elytra");
	}

	private static void removeDebris(ChunkAccess chunk) {
		BlockState netherrack = Blocks.NETHERRACK.defaultBlockState();
		for (LevelChunkSection section : chunk.getSections()) {
			if (section.hasOnlyAir() || !section.maybeHas(s -> s.is(Blocks.ANCIENT_DEBRIS))) continue;
			for (int i = 0; i < 4096; i++) {
				int bx = i & 15, by = i >> 8, bz = i >> 4 & 15;
				if (section.getBlockState(bx, by, bz).is(Blocks.ANCIENT_DEBRIS)) section.setBlockState(bx, by, bz, netherrack, false);
			}
		}
	}
}
