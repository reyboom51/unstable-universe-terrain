package dev.snapshotrewind;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityProcessor;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.ticks.SavedTick;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Takes the snapshot, watches what changes afterwards, and puts everything back. Server thread only. */
public final class SnapshotManager {
	/** Keeps chunks in memory without ticking them, so nothing in the snapshot is lost to unloading. */
	private static final TicketType TICKET = new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING);
	/** Past this many newly explored chunks, only block changes are tracked there, to save memory. */
	private static final int MAX_LATE_CHUNKS = 4096;
	/** Place exactly this block: no drops, no neighbor updates, no side effects. */
	private static final int RESTORE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS
			| Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS | Block.UPDATE_SKIP_ON_PLACE;

	private enum Phase { NORMAL, CLEARING, RESTORING }

	public static boolean finishingGeneration;
	private static Phase phase = Phase.NORMAL;
	private static Snapshot snapshot;
	private static ActionPayload.Action requested;
	private static UUID requestedBy;

	private static final Map<ServerLevel, Long2ObjectOpenHashMap<LevelChunk>> loadedChunks = new HashMap<>();
	/** Chunks loaded this tick that still need a ticket. */
	private static final Map<ServerLevel, List<ChunkPos>> toPin = new HashMap<>();
	/** Players who were offline during a rewind get their old state when they come back. */
	private static final Map<UUID, Snapshot.PlayerState> offlinePlayers = new HashMap<>();

	private SnapshotManager() {}

	static void init() {
		Registry.register(BuiltInRegistries.TICKET_TYPE, SnapshotRewind.id("snapshot"), TICKET);
	}

	// ---- Requests ----

	static void request(ServerPlayer player, ActionPayload.Action action) {
		requested = action;
		requestedBy = player.getUUID();
	}

	/** Called when a player is about to die; true cancels the death. */
	static boolean rewindInsteadOfDeath(ServerPlayer player) {
		if (!SnapshotConfig.INSTANCE.autoRewindOnDeath || snapshot == null || !snapshot.owner.equals(player.getUUID())) return false;
		player.setHealth(1);
		request(player, ActionPayload.Action.REWIND);
		return true;
	}

	/** Snapshots are saved and restored between ticks, when nothing is halfway done. */
	static void endTick(MinecraftServer server) {
		toPin.forEach((level, chunks) -> chunks.forEach(pos -> level.getChunkSource().addTicketWithRadius(TICKET, pos, 0)));
		toPin.clear();
		if (requested == null) return;
		ActionPayload.Action action = requested;
		requested = null;
		ServerPlayer player = server.getPlayerList().getPlayer(requestedBy);
		long start = System.nanoTime();
		if (action == ActionPayload.Action.SAVE) {
			if (player == null) return;
			if (player.isDeadOrDying()) {
				tell(player, "dead", true);
				return;
			}
			save(server, player);
			tell(player, "saved", false);
			chime(player, 1.2f);
		} else {
			if (snapshot == null) {
				if (player != null) tell(player, "none", true);
				return;
			}
			long ticks = server.overworld().getGameTime() - snapshot.gameTime;
			rewind(server);
			// Dying means the old player object was replaced.
			player = server.getPlayerList().getPlayer(requestedBy);
			if (player != null) {
				tell(player, "rewound", false, String.format(Locale.ROOT, "%.1f", ticks / 20.0));
				chime(player, 0.7f);
			}
		}
		SnapshotRewind.LOGGER.info("{} took {} ms", action, (System.nanoTime() - start) / 1_000_000);
	}

	private static void tell(ServerPlayer player, String key, boolean always, Object... args) {
		if (always || SnapshotConfig.INSTANCE.messages) player.displayClientMessage(Component.translatable("snapshotrewind." + key, args), true);
	}

	/** A short ding only this player hears: high for saved, low for rewound. */
	private static void chime(ServerPlayer player, float pitch) {
		if (!SnapshotConfig.INSTANCE.messages) return;
		player.connection.send(new ClientboundSoundPacket(SoundEvents.NOTE_BLOCK_PLING, SoundSource.PLAYERS,
				player.getX(), player.getY(), player.getZ(), 0.6f, pitch, 0));
	}

	static Component status(MinecraftServer server) {
		if (snapshot == null) return Component.translatable("snapshotrewind.none");
		int chunks = 0;
		int blocks = 0;
		for (Snapshot.LevelState state : snapshot.levels.values()) {
			chunks += state.chunks.size();
			blocks += state.oldBlocks.size();
		}
		return Component.translatable("snapshotrewind.status", (server.overworld().getGameTime() - snapshot.gameTime) / 20,
				snapshot.known.size(), chunks, blocks);
	}

	/** Forgets the snapshot and lets its chunks unload. */
	static void clear() {
		if (snapshot == null) return;
		snapshot.levels.forEach((level, state) -> {
			for (long key : state.chunks.keySet()) level.getChunkSource().removeTicketWithRadius(TICKET, new ChunkPos(key), 0);
		});
		toPin.clear();
		snapshot = null;
	}

	/** Forgets everything, including rewinds still waiting for offline players. */
	static void reset() {
		clear();
		offlinePlayers.clear();
		requested = null;
	}

	// ---- Watching the world ----

	public static void beforeBlockChange(ServerLevel level, LevelChunk chunk, BlockPos pos, BlockState newState) {
		if (snapshot == null || phase != Phase.NORMAL || finishingGeneration || !level.getServer().isSameThread()) return;
		Snapshot.LevelState state = snapshot.levels.get(level);
		if (state == null) return;
		BlockState old = chunk.getBlockState(pos);
		if (old != newState) state.oldBlocks.putIfAbsent(pos.asLong(), old);
	}

	/** Returns false to stop the entity from being added. */
	public static boolean onEntitySpawn(Entity entity) {
		// Discarding a chest minecart or closing a screen can throw items out; those items still exist in the snapshot.
		if (phase == Phase.CLEARING) return false;
		if (snapshot != null && phase == Phase.NORMAL && !(entity instanceof Player) && !snapshot.known.contains(entity.getUUID())) {
			snapshot.spawned.add(entity.getUUID());
		}
		return true;
	}

	/** Entities from chunks loaded after the snapshot join it the moment they show up. */
	static void onEntityLoad(Entity entity, ServerLevel level) {
		if (snapshot == null || phase != Phase.NORMAL || entity instanceof Player) return;
		if (snapshot.known.contains(entity.getUUID()) || snapshot.spawned.contains(entity.getUUID())) return;
		Snapshot.LevelState state = snapshot.levels.get(level);
		Entity root = entity.getRootVehicle();
		if (state == null || root instanceof Player || !state.chunks.containsKey(root.chunkPosition().toLong())) return;
		saveEntity(snapshot, state, root);
	}

	static void onChunkLoad(ServerLevel level, LevelChunk chunk) {
		long key = chunk.getPos().toLong();
		loadedChunks.computeIfAbsent(level, l -> new Long2ObjectOpenHashMap<>()).put(key, chunk);
		if (snapshot == null || phase != Phase.NORMAL) return;
		Snapshot.LevelState state = snapshot.levels.get(level);
		if (state == null || state.chunks.containsKey(key) || snapshot.lateChunks >= MAX_LATE_CHUNKS) return;
		snapshot.lateChunks++;
		state.chunks.put(key, saveChunk(level, chunk));
		toPin.computeIfAbsent(level, l -> new ArrayList<>()).add(chunk.getPos());
	}

	static void onChunkUnload(ServerLevel level, LevelChunk chunk) {
		Long2ObjectOpenHashMap<LevelChunk> chunks = loadedChunks.get(level);
		if (chunks == null) return;
		chunks.remove(chunk.getPos().toLong());
		if (chunks.isEmpty()) loadedChunks.remove(level);
	}

	static void onJoin(ServerPlayer player) {
		Snapshot.PlayerState state = offlinePlayers.remove(player.getUUID());
		if (state != null) player.level().getServer().execute(() -> {
			restorePlayer(player.level().getServer(), player, state);
			remount(player, state);
		});
	}

	// ---- Saving ----

	private static void save(MinecraftServer server, ServerPlayer owner) {
		clear();
		Snapshot snap = new Snapshot(owner.getUUID(), server.overworld());
		for (ServerLevel level : server.getAllLevels()) {
			Snapshot.LevelState state = new Snapshot.LevelState();
			snap.levels.put(level, state);
			Long2ObjectOpenHashMap<LevelChunk> chunks = loadedChunks.get(level);
			if (chunks != null) {
				for (LevelChunk chunk : chunks.values()) {
					state.chunks.put(chunk.getPos().toLong(), saveChunk(level, chunk));
					level.getChunkSource().addTicketWithRadius(TICKET, chunk.getPos(), 0);
				}
			}
			for (Entity entity : level.getAllEntities()) {
				if (entity instanceof Player || entity.isRemoved()) continue;
				if (entity.getVehicle() != null && !(entity.getVehicle() instanceof Player)) continue;
				saveEntity(snap, state, entity);
			}
			if (level.getDragonFight() != null) state.dragonFight = level.getDragonFight().saveData();
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.isDeadOrDying()) continue;
			TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, player.registryAccess());
			player.saveWithoutId(out);
			Entity vehicle = player.getVehicle();
			snap.players.put(player.getUUID(), new Snapshot.PlayerState(out.buildResult(), player.level().dimension(),
					vehicle == null ? null : vehicle.getUUID(), ProgressState.of(player)));
		}
		snapshot = snap;
	}

	/** Saves an entity together with everything riding it. */
	private static void saveEntity(Snapshot snap, Snapshot.LevelState state, Entity entity) {
		TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
		// Fishing hooks and lightning can't be saved, so a rewind just removes them.
		boolean saved = entity.saveAsPassenger(out);
		if (saved) state.entities.add(out.buildResult());
		Set<UUID> target = saved ? snap.known : snap.spawned;
		entity.getSelfAndPassengers().filter(e -> !(e instanceof Player)).forEach(e -> target.add(e.getUUID()));
	}

	private static Snapshot.ChunkState saveChunk(ServerLevel level, LevelChunk chunk) {
		Map<BlockPos, CompoundTag> blockEntities = new HashMap<>();
		for (BlockPos pos : chunk.getBlockEntitiesPos()) {
			CompoundTag tag = blockEntityTag(level, chunk, pos);
			if (tag != null) blockEntities.put(pos.immutable(), tag);
		}
		return new Snapshot.ChunkState(blockEntities, chunk.getTicksForSerialization(level.getGameTime()));
	}

	private static CompoundTag blockEntityTag(ServerLevel level, LevelChunk chunk, BlockPos pos) {
		CompoundTag tag = chunk.getBlockEntityNbtForSaving(pos, level.registryAccess());
		if (tag != null) tag.remove("keepPacked");
		return tag;
	}

	// ---- Rewinding ----

	private static void rewind(MinecraftServer server) {
		Snapshot snap = snapshot;
		try {
			phase = Phase.CLEARING;
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (snap.players.containsKey(player.getUUID())) clearPlayer(player);
			}
			for (ServerLevel level : snap.levels.keySet()) {
				List<Entity> remove = new ArrayList<>();
				for (Entity entity : level.getAllEntities()) {
					if (snap.known.contains(entity.getUUID()) || snap.spawned.contains(entity.getUUID())) remove.add(entity);
				}
				remove.forEach(Entity::discard);
			}

			phase = Phase.RESTORING;
			ServerLevel overworld = server.overworld();
			overworld.serverLevelData.setGameTime(snap.gameTime);
			overworld.setDayTime(snap.dayTime);
			overworld.setWeatherParameters(snap.clearWeatherTime, snap.rainTime, snap.raining, snap.thundering);
			overworld.serverLevelData.setThunderTime(snap.thunderTime);

			snap.levels.forEach((level, state) -> restoreBlocks(level, state, snap.gameTime));

			for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
				Snapshot.PlayerState state = snap.players.get(player.getUUID());
				if (state != null) restorePlayer(server, player, state);
			}
			snap.players.forEach((uuid, state) -> {
				if (server.getPlayerList().getPlayer(uuid) == null) offlinePlayers.put(uuid, state);
			});

			snap.levels.forEach((level, state) -> {
				for (CompoundTag tag : state.entities) {
					Entity entity = EntityType.loadEntityRecursive(tag, level, EntitySpawnReason.LOAD, EntityProcessor.NOP);
					if (entity != null) level.addFreshEntityWithPassengers(entity);
				}
			});
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				Snapshot.PlayerState state = snap.players.get(player.getUUID());
				if (state != null) remount(player, state);
			}
			server.forceTimeSynchronization();
			// The snapshot stays usable, so the same moment can be retried as often as needed.
			snap.spawned.clear();
		} finally {
			phase = Phase.NORMAL;
		}
	}

	private static void restoreBlocks(ServerLevel level, Snapshot.LevelState state, long gameTime) {
		for (Long2ObjectMap.Entry<BlockState> entry : state.oldBlocks.long2ObjectEntrySet()) {
			BlockPos pos = BlockPos.of(entry.getLongKey());
			if (level.getBlockState(pos) != entry.getValue()) level.setBlock(pos, entry.getValue(), RESTORE_FLAGS);
		}
		state.oldBlocks.clear();

		HolderLookup.Provider registries = level.registryAccess();
		for (Long2ObjectMap.Entry<Snapshot.ChunkState> entry : state.chunks.long2ObjectEntrySet()) {
			ChunkPos chunkPos = new ChunkPos(entry.getLongKey());
			LevelChunk chunk = level.getChunk(chunkPos.x, chunkPos.z);
			entry.getValue().blockEntities().forEach((pos, tag) -> {
				if (tag.equals(blockEntityTag(level, chunk, pos))) return;
				BlockState block = chunk.getBlockState(pos);
				BlockEntity blockEntity = BlockEntity.loadStatic(pos, block, tag, registries);
				if (blockEntity == null) return;
				level.setBlockEntity(blockEntity);
				level.sendBlockUpdated(pos, block, block, Block.UPDATE_CLIENTS);
			});

			BoundingBox box = new BoundingBox(chunkPos.getMinBlockX(), level.getMinY(), chunkPos.getMinBlockZ(),
					chunkPos.getMaxBlockX(), level.getMaxY(), chunkPos.getMaxBlockZ());
			level.getBlockTicks().clearArea(box);
			level.getFluidTicks().clearArea(box);
			long order = 0;
			for (SavedTick<Block> tick : entry.getValue().ticks().blocks()) level.getBlockTicks().schedule(tick.unpack(gameTime, order++));
			for (var tick : entry.getValue().ticks().fluids()) level.getFluidTicks().schedule(tick.unpack(gameTime, order++));
		}

		EndDragonFight fight = level.getDragonFight();
		if (fight != null && state.dragonFight != null && !state.dragonFight.equals(fight.saveData())) {
			fight.dragonEvent.removeAllPlayers();
			level.setDragonFight(new EndDragonFight(level, level.getSeed(), state.dragonFight));
		}
	}

	/** Closes screens and takes off gear and effects, so nothing leaks from the undone timeline. */
	private static void clearPlayer(ServerPlayer player) {
		if (player.containerMenu != player.inventoryMenu) player.closeContainer();
		player.inventoryMenu.removed(player);
		player.inventoryMenu.setCarried(ItemStack.EMPTY);
		player.stopUsingItem();
		player.stopRiding();
		player.removeAllEffects();
		player.getInventory().clearContent();
		player.detectEquipmentUpdates();
	}

	private static void restorePlayer(MinecraftServer server, ServerPlayer player, Snapshot.PlayerState state) {
		if (player.isDeadOrDying()) {
			// Same thing as pressing the Respawn button; the server swaps in a new player object.
			player.connection.handleClientCommand(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
			player = player.connection.player;
		}
		ServerLevel level = server.getLevel(state.dimension());
		if (level == null) return;

		CompoundTag data = state.data();
		player.setCamera(null);
		player.setGameMode(net.minecraft.world.level.GameType.byId(data.getIntOr("playerGameType", player.gameMode().getId())));
		// Reads the old position, motion, health, inventory... everything a relog would.
		if (player.level() != level) {
			var pos = data.getListOrEmpty("Pos");
			player.teleportTo(level, pos.getDoubleOr(0, 0), pos.getDoubleOr(1, 0), pos.getDoubleOr(2, 0), Set.of(), 0, 0, true);
		}
		player.load(TagValueInput.create(ProblemReporter.DISCARDING, player.registryAccess(), data));
		player.detectEquipmentUpdates();
		state.progress().restore(player);

		player.connection.teleport(new PositionMoveRotation(player.position(), player.getDeltaMovement(), player.getYRot(), player.getXRot()), Set.of());
		player.connection.resetPosition();
		level.getChunkSource().move(player);
		player.onUpdateAbilities();
		player.resetSentInfo();
		player.connection.send(new ClientboundSetHeldSlotPacket(player.getInventory().getSelectedSlot()));
		player.inventoryMenu.sendAllDataToRemote();
		for (MobEffectInstance effect : player.getActiveEffects()) {
			player.connection.send(new ClientboundUpdateMobEffectPacket(player.getId(), effect, false));
		}
	}

	private static void remount(ServerPlayer player, Snapshot.PlayerState state) {
		if (state.vehicle() == null) return;
		Entity vehicle = player.level().getEntity(state.vehicle());
		if (vehicle != null) player.startRiding(vehicle, true, false);
	}
}
