package dev.unstable.universe;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import dev.unstable.universe.gen.Orbitals;

/**
 * Orbital strike cannons, played the Unstable way:
 * 1. Fly up to a station in the orbital array at the Farlands and cast a fishing rod onto its pressure plate. The rod is now linked.
 * 2. Get at least 50 blocks away so the station leaves simulation. The rod loads.
 * 3. Anywhere in the Overworld, aim at a block within 128 blocks and use the rod. Stab Shots drill a shaft to the void;
 *    Nuke Shots drop rings of TNT that all go off together.
 * Breaking a station's core disables every rod linked to it. A rod reloads 30 seconds after firing.
 */
public final class OrbitalCannons {
	private OrbitalCannons() {}

	private static final String KEY_STATION = "uu_station";
	private static final String KEY_STATE = "uu_state";
	private static final String KEY_READY = "uu_ready";
	public static final String LINKED = "linked";
	public static final String LOADED = "loaded";
	public static final String DESTROYED = "destroyed";
	private static final int RANGE = 128;
	private static final int LOAD_DISTANCE = 50;
	private static final int RELOAD_TICKS = 600;

	private record Task(long time, Runnable run) {}

	private static final List<Task> TASKS = new ArrayList<>();

	// ---- rod data ----

	static CompoundTag data(ItemStack stack) {
		CustomData d = stack.get(DataComponents.CUSTOM_DATA);
		return d == null ? null : d.copyTag();
	}

	static boolean isLinked(ItemStack stack) {
		if (!stack.is(Items.FISHING_ROD)) return false;
		CompoundTag t = data(stack);
		return t != null && t.contains(KEY_STATION);
	}

	static String state(ItemStack stack) {
		CompoundTag t = data(stack);
		return t == null ? "" : t.getStringOr(KEY_STATE, "");
	}

	public static void setRod(ItemStack stack, int station, String state, long ready) {
		CompoundTag t = data(stack);
		if (t == null) t = new CompoundTag();
		t.putInt(KEY_STATION, station);
		t.putString(KEY_STATE, state);
		t.putLong(KEY_READY, ready);
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
		ChatFormatting color = switch (state) {
			case LOADED -> ChatFormatting.RED;
			case DESTROYED -> ChatFormatting.DARK_GRAY;
			default -> ChatFormatting.GOLD;
		};
		String label = switch (state) {
			case LOADED -> "LOADED";
			case DESTROYED -> "station destroyed";
			default -> "unloaded";
		};
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(
				"Orbital Rod: " + Orbitals.typeName(station) + " #" + (station + 1) + " [" + label + "]")
				.withStyle(color, ChatFormatting.BOLD));
	}

	// ---- ticking ----

	public static void tick(MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		long now = overworld.getGameTime();

		Iterator<Task> it = TASKS.iterator();
		List<Task> due = new ArrayList<>();
		while (it.hasNext()) {
			Task t = it.next();
			if (t.time <= now) {
				due.add(t);
				it.remove();
			}
		}
		for (Task t : due) t.run.run();

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.level() == overworld) checkLink(player, overworld);
			if (now % 20 == 0) checkLoading(player, overworld, now);
		}
	}

	private static void checkLink(ServerPlayer player, ServerLevel level) {
		FishingHook hook = player.fishing;
		if (hook == null) return;
		BlockPos at = hook.blockPosition();
		for (BlockPos p : new BlockPos[] {at, at.below()}) {
			if (!level.getBlockState(p).is(Blocks.OAK_PRESSURE_PLATE)) continue;
			int station = Orbitals.stationAtPlate(p);
			if (station < 0 || !level.getBlockState(p.below()).is(Blocks.CRYING_OBSIDIAN)) continue;
			ItemStack rod = player.getMainHandItem().is(Items.FISHING_ROD) ? player.getMainHandItem() : player.getOffhandItem();
			if (!rod.is(Items.FISHING_ROD)) return;
			if (isLinked(rod) && data(rod).getIntOr(KEY_STATION, -1) == station) return;
			setRod(rod, station, LINKED, 0);
			hook.discard();
			level.playSound(null, p, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 1f, 1f);
			player.sendSystemMessage(Component.literal("Linked to " + Orbitals.typeName(station) + " #" + (station + 1)
					+ ". Get at least " + LOAD_DISTANCE + " blocks away so the station leaves simulation, and it will load.")
					.withStyle(ChatFormatting.GOLD));
			return;
		}
	}

	private static void checkLoading(ServerPlayer player, ServerLevel overworld, long now) {
		var inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (!isLinked(stack)) continue;
			CompoundTag t = data(stack);
			int station = t.getIntOr(KEY_STATION, 0);
			String state = t.getStringOr(KEY_STATE, LINKED);
			BlockPos core = Orbitals.core(station);
			boolean simulated = overworld.getChunkSource().hasChunk(core.getX() >> 4, core.getZ() >> 4);
			if (simulated && !overworld.getBlockState(core).is(Blocks.CRYING_OBSIDIAN)) {
				if (!DESTROYED.equals(state)) {
					setRod(stack, station, DESTROYED, 0);
					player.sendSystemMessage(Component.literal(Orbitals.typeName(station) + " #" + (station + 1)
							+ " has been destroyed. Link this rod to another station.").withStyle(ChatFormatting.DARK_RED));
				}
				continue;
			}
			if (!LINKED.equals(state) || now < t.getLongOr(KEY_READY, 0)) continue;
			if (player.level() != overworld || simulated) continue;
			double dx = player.getX() - core.getX(), dz = player.getZ() - core.getZ();
			if (dx * dx + dz * dz < LOAD_DISTANCE * LOAD_DISTANCE) continue;
			setRod(stack, station, LOADED, 0);
			overworld.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1f, 1.4f);
			player.sendSystemMessage(Component.literal(Orbitals.typeName(station) + " #" + (station + 1)
					+ " loaded. Aim at a block within " + RANGE + " blocks and use the rod to fire.").withStyle(ChatFormatting.RED));
		}
	}

	// ---- firing ----

	public static InteractionResult onUse(Player player, Level level, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!isLinked(stack) || !LOADED.equals(state(stack))) return InteractionResult.PASS;
		if (level.isClientSide()) return InteractionResult.SUCCESS;
		ServerLevel server = (ServerLevel) level;
		if (level.dimension() != Level.OVERWORLD) {
			player.displayClientMessage(Component.literal("Orbital strikes only reach the Overworld.").withStyle(ChatFormatting.GRAY), true);
			return InteractionResult.FAIL;
		}
		HitResult hit = player.pick(RANGE, 1f, false);
		if (hit.getType() == HitResult.Type.MISS) {
			player.displayClientMessage(Component.literal("No target within " + RANGE + " blocks.").withStyle(ChatFormatting.GRAY), true);
			return InteractionResult.FAIL;
		}
		int station = data(stack).getIntOr(KEY_STATION, 0);
		Vec3 loc = hit.getLocation();
		BlockPos target = BlockPos.containing(loc);
		setRod(stack, station, LINKED, server.getGameTime() + RELOAD_TICKS);
		server.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2f, 1.6f);
		if (Orbitals.isStab(station)) stab(server, target, player);
		else nuke(server, target, player);
		return InteractionResult.SUCCESS;
	}

	private static void schedule(ServerLevel level, int delay, Runnable r) {
		TASKS.add(new Task(level.getServer().overworld().getGameTime() + delay, r));
	}

	/** A narrow, uneven shaft blasted straight down through the target column to the void. */
	public static void stab(ServerLevel level, BlockPos target, Player owner) {
		int tx = target.getX(), tz = target.getZ();
		int top = Math.max(target.getY(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, tx, tz));
		for (int y = top; y < top + 80; y += 2) {
			level.sendParticles(ParticleTypes.END_ROD, tx + 0.5, y, tz + 0.5, 2, 0.1, 0.5, 0.1, 0.01);
		}
		level.playSound(null, target, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 4f, 0.6f);
		RandomSource rand = level.getRandom();
		int k = 0;
		for (int y = top + 1; y > level.getMinY(); y -= 2, k++) {
			final double ex = tx + 0.5 + (rand.nextDouble() - 0.5) * 1.2, ey = y, ez = tz + 0.5 + (rand.nextDouble() - 0.5) * 1.2;
			final float power = 4f + rand.nextFloat() * 1.5f;
			schedule(level, 6 + k, () -> level.explode(owner, ex, ey, ez, power, Level.ExplosionInteraction.TNT));
		}
	}

	/** One TNT charge over the target, then uneven rings of TNT that all detonate at the same moment. */
	public static void nuke(ServerLevel level, BlockPos target, Player owner) {
		RandomSource rand = level.getRandom();
		int fuse = 80;
		int cx = target.getX(), cz = target.getZ();
		spawnTnt(level, cx + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING, cx, cz) + 40, cz + 0.5, fuse, owner);
		for (int r = 5; r <= 35; r += 5) {
			int n = (int) (2 * Math.PI * r / 4.5);
			for (int i = 0; i < n; i++) {
				double a = (i + rand.nextDouble() * 0.6) * 2 * Math.PI / n;
				double rr = r + rand.nextDouble() * 3 - 1.5;
				double px = cx + 0.5 + Math.cos(a) * rr, pz = cz + 0.5 + Math.sin(a) * rr;
				int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(px), (int) Math.floor(pz));
				spawnTnt(level, px, ground + 30 + rand.nextInt(8), pz, fuse, owner);
			}
		}
		level.playSound(null, target, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 6f, 0.5f);
	}

	private static void spawnTnt(ServerLevel level, double x, double y, double z, int fuse, Player owner) {
		PrimedTnt tnt = new PrimedTnt(level, x, y, z, owner);
		tnt.setFuse(fuse);
		level.addFreshEntity(tnt);
	}
}
