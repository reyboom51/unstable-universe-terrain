package dev.unstable.bots;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;

import dev.unstable.bots.WorldPlan.Group;
import dev.unstable.bots.WorldPlan.Member;
import dev.unstable.bots.WorldPlan.Role;

/**
 * Fills places in a world with the people who live there, by sending VexBot's own commands.
 * Bots only exist while a real player is near their place, so far-apart places cost nothing.
 */
public class UnstableBots implements ModInitializer {
	public static final Logger LOG = LoggerFactory.getLogger("unstablebots");
	private static final String WITHER_TAG = "unstablebots_wither";

	private static class Bot {
		final Group group;
		final Member member;
		boolean geared;
		String target;
		long nextMove;
		long spawnAt;

		Bot(Group group, Member member) {
			this.group = group;
			this.member = member;
		}
	}

	private final Random rng = new Random();
	private final Map<String, Bot> bots = new LinkedHashMap<>();
	private final Map<Group, Boolean> active = new LinkedHashMap<>();
	private WorldPlan plan = new WorldPlan();
	private boolean planBroken;
	private long nextWither;
	private long nextLine;

	@Override
	public void onInitialize() {
		ServerLifecycleEvents.SERVER_STARTED.register(this::load);
		ServerTickEvents.END_SERVER_TICK.register(this::tick);
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer p) onDeath(p);
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player instanceof ServerPlayer p && level.getBlockState(hit.getBlockPos()).is(Blocks.BELL)) wakeBoss(p);
			return InteractionResult.PASS;
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
				Commands.literal("unstablebots").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
						.then(Commands.literal("start").executes(this::start))
						.then(Commands.literal("stop").executes(this::stop))
						.then(Commands.literal("status").executes(this::status))
						.then(Commands.literal("reload").executes(c -> {
							clearAll(c.getSource().getServer());
							load(c.getSource().getServer());
							return planBroken ? fail(c, "unstable-bots.json has a mistake in it. See the log.") : ok(c, "Reloaded.");
						}))
						.then(Commands.literal("withers").then(Commands.argument("count", IntegerArgumentType.integer(0, 20))
								.executes(this::withers)))
						.then(Commands.literal("place").then(Commands.argument("place", StringArgumentType.word())
								.suggests((c, b) -> SharedSuggestionProvider.suggest(plan.groups.stream().map(g -> g.id), b))
								.executes(c -> place(c, BlockPos.containing(c.getSource().getPosition())))
								.then(Commands.argument("pos", BlockPosArgument.blockPos())
										.executes(c -> place(c, BlockPosArgument.getBlockPos(c, "pos"))))))));
	}

	// ---- saving ----

	private static Path file(MinecraftServer server) {
		return server.getWorldPath(LevelResource.ROOT).resolve("unstable-bots.json");
	}

	private void load(MinecraftServer server) {
		planBroken = false;
		try {
			plan = WorldPlan.load(file(server));
		} catch (IOException e) {
			LOG.error("Bots are off: could not read {}", file(server), e);
			plan = new WorldPlan();
			planBroken = true;
		}
		bots.clear();
		active.clear();
		nextWither = 0;
		nextLine = 0;
		for (Group g : plan.groups) {
			for (Member m : g.members) bots.put(m.name, new Bot(g, m));
		}
		if (plan.enabled) findPlaces(server);
	}

	/** Fills in every place AUU can tell us about. Places set by hand have no AUU name and stay as they are. */
	private int findPlaces(MinecraftServer server) {
		AuuPlaces auu = AuuPlaces.open(server);
		int found = 0;
		for (Group g : plan.groups) {
			if (g.auu == null || !AuuPlaces.installed()) continue;
			AuuPlaces.Spot s = null;
			if (g.auu.startsWith("@")) {
				String[] p = g.auu.substring(1).split(" ");
				s = new AuuPlaces.Spot(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]), true);
			} else if (auu != null) {
				s = auu.find(g.auu);
			}
			if (s == null) {
				// a wrong old position is worse than none: AUU may have this build switched off here
				if (auu != null) g.placed = false;
				continue;
			}
			g.x = s.x();
			g.y = s.y();
			g.z = s.z() + g.auuOffsetZ;
			g.surface = s.surface();
			g.dimension = "minecraft:overworld";
			g.placed = true;
			found++;
		}
		return found;
	}

	private boolean save(CommandContext<CommandSourceStack> c) {
		if (planBroken) {
			fail(c, "unstable-bots.json has a mistake in it. Fix it, then run /unstablebots reload.");
			return false;
		}
		try {
			plan.save(file(c.getSource().getServer()));
			return true;
		} catch (IOException e) {
			LOG.error("Could not save the bot plan", e);
			fail(c, "Could not save unstable-bots.json. See the log.");
			return false;
		}
	}

	// ---- commands ----

	private static int ok(CommandContext<CommandSourceStack> c, String text) {
		c.getSource().sendSuccess(() -> Component.literal(text), false);
		return 1;
	}

	private static int fail(CommandContext<CommandSourceStack> c, String text) {
		c.getSource().sendFailure(Component.literal(text));
		return 0;
	}

	private static boolean hasVexBot(MinecraftServer server) {
		return server.getCommands().getDispatcher().getRoot().getChild("vexbot") != null;
	}

	private static void moveTo(Group g, CommandSourceStack src, BlockPos p) {
		g.x = p.getX();
		g.y = p.getY();
		g.z = p.getZ();
		g.dimension = src.getLevel().dimension().identifier().toString();
		g.placed = true;
	}

	private int start(CommandContext<CommandSourceStack> c) {
		if (!hasVexBot(c.getSource().getServer())) return fail(c, "VexBot is not installed.");
		Group spawn = plan.group("spawn");
		if (spawn != null && !spawn.placed) moveTo(spawn, c.getSource(), BlockPos.containing(c.getSource().getPosition()));
		plan.enabled = true;
		int found = findPlaces(c.getSource().getServer());
		if (!save(c)) return 0;
		return ok(c, found > 0 ? "Bots are on. Found " + found + " places from AUU."
				: "Bots are on. Go to each city and run /unstablebots place <name>.");
	}

	private int stop(CommandContext<CommandSourceStack> c) {
		clearAll(c.getSource().getServer());
		plan.enabled = false;
		return save(c) ? ok(c, "Bots are off.") : 0;
	}

	private int place(CommandContext<CommandSourceStack> c, BlockPos pos) {
		Group g = plan.group(StringArgumentType.getString(c, "place"));
		if (g == null) return fail(c, "Unknown place.");
		deactivate(c.getSource().getServer(), g);
		moveTo(g, c.getSource(), pos);
		g.auu = null;
		return save(c) ? ok(c, g.id + " is now at " + g.x + " " + g.y + " " + g.z + ".") : 0;
	}

	private int withers(CommandContext<CommandSourceStack> c) {
		Group g = plan.group("spawn");
		if (g == null) return fail(c, "There is no spawn place.");
		g.withers = IntegerArgumentType.getInteger(c, "count");
		if (g.withers == 0) killWithers(c.getSource().getServer());
		return save(c) ? ok(c, "Spawn keeps " + g.withers + " withers.") : 0;
	}

	private int status(CommandContext<CommandSourceStack> c) {
		MinecraftServer server = c.getSource().getServer();
		StringBuilder sb = new StringBuilder(plan.enabled ? "Bots are on." : "Bots are off.");
		for (Group g : plan.groups) {
			long online = g.members.stream().filter(m -> online(server, m.name) != null).count();
			sb.append("\n ").append(g.id).append(": ").append(online).append("/").append(g.members.size());
			sb.append(g.placed ? " at " + g.x + " " + g.y + " " + g.z : " not placed");
		}
		return ok(c, sb.toString());
	}

	// ---- helpers ----

	private static void run(MinecraftServer server, String command) {
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
	}

	private static void runIn(MinecraftServer server, Group g, String command) {
		run(server, "execute in " + g.dimension + " run " + command);
	}

	private static ServerPlayer online(MinecraftServer server, String name) {
		return server.getPlayerList().getPlayerByName(name);
	}

	private static ServerLevel levelOf(MinecraftServer server, Group g) {
		for (ServerLevel level : server.getAllLevels()) {
			if (level.dimension().identifier().toString().equals(g.dimension)) return level;
		}
		return null;
	}

	private boolean isReal(ServerPlayer p) {
		return !bots.containsKey(p.getScoreboardName());
	}

	/** Closest real player to a point, or null when none is within range. */
	private ServerPlayer nearestReal(ServerLevel level, double x, double y, double z, double range, boolean canFight) {
		ServerPlayer nearest = null;
		double best = range * range;
		for (ServerPlayer p : level.players()) {
			if (!isReal(p) || !p.isAlive() || p.isSpectator() || (canFight && p.isCreative())) continue;
			double d = p.distanceToSqr(x, y, z);
			if (d <= best) {
				best = d;
				nearest = p;
			}
		}
		return nearest;
	}

	/** A real player at this place. Surface places ignore height, since theirs may only be a rough guess. */
	private ServerPlayer visitor(ServerLevel level, Group g, double range) {
		if (!g.surface) return nearestReal(level, g.x, g.y, g.z, range, false);
		for (ServerPlayer p : level.players()) {
			double dx = p.getX() - g.x, dz = p.getZ() - g.z;
			if (isReal(p) && p.isAlive() && !p.isSpectator() && dx * dx + dz * dz <= range * range) return p;
		}
		return null;
	}

	/** Somewhere to stand inside the place. Falls back to the exact spot it was placed at. */
	private BlockPos spot(ServerLevel level, Group g) {
		for (int i = 0; i < 16; i++) {
			int x = g.x + rng.nextInt(g.radius * 2 + 1) - g.radius;
			int z = g.z + rng.nextInt(g.radius * 2 + 1) - g.radius;
			if (!level.hasChunk(x >> 4, z >> 4)) continue;
			if (g.surface) {
				int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
				BlockPos p = new BlockPos(x, y, z);
				if (y > level.getMinY() && level.getFluidState(p.below()).isEmpty()) return p;
				continue;
			}
			for (int dy = 3; dy >= -4; dy--) {
				BlockPos p = new BlockPos(x, g.y + dy, z);
				if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()
						&& level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)) return p;
			}
		}
		return new BlockPos(g.x, g.y, g.z);
	}

	private static String xyz(BlockPos p) {
		return p.getX() + " " + p.getY() + " " + p.getZ();
	}

	// ---- the loop ----

	private void tick(MinecraftServer server) {
		if (!plan.enabled || server.getTickCount() % 20 != 0 || !hasVexBot(server)) return;
		long now = server.getTickCount();
		boolean spawnedOne = false;
		for (Group g : plan.groups) {
			ServerLevel level = g.placed ? levelOf(server, g) : null;
			if (level == null) continue;
			boolean on = active.getOrDefault(g, false);
			double range = on ? plan.activeDistance * 1.5 : plan.activeDistance;
			boolean near = visitor(level, g, range) != null;
			if (!near) {
				if (on) deactivate(server, g);
				continue;
			}
			active.put(g, true);
			for (Member m : g.members) {
				Bot b = bots.get(m.name);
				if (b == null || b.group != g) continue;
				ServerPlayer body = online(server, m.name);
				if (body == null || !body.isAlive()) {
					// one new bot a second keeps arriving somewhere from stalling the game
					if (body == null && !spawnedOne && now >= b.spawnAt) {
						spawnedOne = true;
						spawn(server, level, b, now);
					}
					continue;
				}
				if (!b.geared) gear(server, b);
				act(server, level, b, body, now);
			}
			if (g.withers > 0) keepWithers(server, level, g, now);
			chatter(server, level, g, now);
		}
	}

	private void spawn(MinecraftServer server, ServerLevel level, Bot b, long now) {
		b.geared = false;
		b.target = null;
		b.nextMove = now + 100;
		b.spawnAt = now + 200; // try again if VexBot did not make it
		runIn(server, b.group, "vexbot spawn " + b.member.name + " " + xyz(spot(level, b.group)));
	}

	private void gear(MinecraftServer server, Bot b) {
		b.geared = true;
		String name = b.member.name;
		switch (b.member.gear) {
			case "none" -> { }
			case "random" -> run(server, "vexbot randomgear " + name);
			default -> {
				String tier = "minecraft:" + b.member.gear;
				run(server, "item replace entity " + name + " armor.head with " + tier + "_helmet");
				run(server, "item replace entity " + name + " armor.chest with " + tier + "_chestplate");
				run(server, "item replace entity " + name + " armor.legs with " + tier + "_leggings");
				run(server, "item replace entity " + name + " armor.feet with " + tier + "_boots");
				run(server, "item replace entity " + name + " hotbar.0 with " + tier + "_sword");
				run(server, "item replace entity " + name + " hotbar.1 with minecraft:golden_apple 8");
				if (b.member.role == Role.BOSS) run(server, "item replace entity " + name + " weapon.offhand with minecraft:totem_of_undying");
			}
		}
	}

	private void act(MinecraftServer server, ServerLevel level, Bot b, ServerPlayer body, long now) {
		if (b.member.role == Role.HOSTILE && b.target == null) {
			ServerPlayer p = nearestReal(level, body.getX(), body.getY(), body.getZ(), plan.hostileDistance, true);
			if (p != null) attack(server, b, p);
		}
		if (b.target != null) {
			ServerPlayer t = online(server, b.target);
			double giveUp = plan.hostileDistance * 2.0;
			if (t != null && t.isAlive() && t.level() == body.level() && t.distanceToSqr(body) < giveUp * giveUp) return;
			b.target = null;
			run(server, "vexbot attack stop " + b.member.name);
			runIn(server, b.group, "vexbot goto " + b.member.name + " " + xyz(spot(level, b.group)));
			b.nextMove = now + 600;
			return;
		}
		boolean walks = b.member.role == Role.WANDER || b.member.role == Role.HOSTILE;
		if (walks && now >= b.nextMove) {
			b.nextMove = now + 300 + rng.nextInt(600);
			runIn(server, b.group, "vexbot goto " + b.member.name + " " + xyz(spot(level, b.group)));
		}
	}

	private void attack(MinecraftServer server, Bot b, ServerPlayer p) {
		b.target = p.getScoreboardName();
		run(server, "vexbot goto " + b.member.name + " stop");
		run(server, "vexbot attack " + b.target + " " + b.member.name);
	}

	private void chatter(MinecraftServer server, ServerLevel level, Group g, long now) {
		if (now < nextLine || g.lines.isEmpty() || g.members.isEmpty()) return;
		if (visitor(level, g, g.radius + 24) == null) return;
		Member m = g.members.get(rng.nextInt(g.members.size()));
		if (m.role == Role.BOSS || online(server, m.name) == null) return;
		nextLine = now + 600 + rng.nextInt(1200);
		run(server, "vexbot say " + m.name + " " + g.lines.get(rng.nextInt(g.lines.size())));
	}

	// ---- Lakerek: AFK until someone rings a bell in his temple ----

	private void wakeBoss(ServerPlayer ringer) {
		if (!plan.enabled || !isReal(ringer) || ringer.isCreative()) return;
		MinecraftServer server = ringer.level().getServer();
		for (Bot b : bots.values()) {
			if (b.member.role != Role.BOSS || b.target != null) continue;
			ServerPlayer body = online(server, b.member.name);
			if (body == null || !body.isAlive() || body.level() != ringer.level() || body.distanceToSqr(ringer) > 48 * 48) continue;
			run(server, "vexbot say " + b.member.name + " who woke me up?");
			attack(server, b, ringer);
		}
	}

	private void onDeath(ServerPlayer p) {
		Bot b = bots.get(p.getScoreboardName());
		if (b == null || !active.getOrDefault(b.group, false)) return;
		MinecraftServer server = p.level().getServer();
		boolean boss = b.member.role == Role.BOSS;
		b.target = null;
		b.spawnAt = server.getTickCount() + 20L * (boss ? plan.bossRespawnSeconds : plan.respawnSeconds);
		if (boss) {
			run(server, "weather thunder 60s");
			for (Member m : b.group.members) {
				if (m.role != Role.BOSS && online(server, m.name) != null) run(server, "vexbot say " + m.name + " you should not have done that");
			}
		}
	}

	// ---- withers around spawn ----

	private static List<? extends Entity> withersIn(ServerLevel level) {
		return level.getEntities(EntityType.WITHER, w -> w.isAlive() && w.getTags().contains(WITHER_TAG));
	}

	private void keepWithers(MinecraftServer server, ServerLevel level, Group g, long now) {
		List<? extends Entity> withers = withersIn(level);
		double leash = g.radius * 2.0;
		for (Entity w : withers) {
			double dx = w.getX() - g.x, dz = w.getZ() - g.z;
			if (dx * dx + dz * dz > leash * leash) {
				BlockPos p = spot(level, g).above(12);
				w.teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
			}
		}
		if (withers.size() < g.withers && now >= nextWither) {
			nextWither = now + 600;
			runIn(server, g, "summon minecraft:wither " + xyz(spot(level, g).above(12)) + " {Tags:[\"" + WITHER_TAG + "\"]}");
		}
	}

	private static void killWithers(MinecraftServer server) {
		for (ServerLevel level : server.getAllLevels()) {
			for (Entity w : List.copyOf(withersIn(level))) w.discard();
		}
	}

	// ---- leaving ----

	private void deactivate(MinecraftServer server, Group g) {
		if (!active.getOrDefault(g, false)) return;
		active.put(g, false);
		for (Member m : g.members) {
			Bot b = bots.get(m.name);
			if (b == null || b.group != g) continue;
			b.target = null;
			if (online(server, m.name) != null) run(server, "vexbot kill " + m.name);
		}
		if (g.withers > 0) killWithers(server);
	}

	private void clearAll(MinecraftServer server) {
		for (Group g : plan.groups) deactivate(server, g);
	}
}
