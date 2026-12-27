package dev.unstable.bots;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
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
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;

import dev.unstable.bots.WorldPlan.Group;
import dev.unstable.bots.WorldPlan.Member;
import dev.unstable.bots.WorldPlan.Role;

/**
 * Fills places in a world with the people who live there, by sending VexBot's own commands.
 * A place's bots stay from /unstablebots enable until disable, and only fight people who hit them first.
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
	/** Chunks we keep loaded while a far-away place is filling up. After that its bots keep it loaded themselves. */
	private final Map<Group, List<ChunkPos>> held = new LinkedHashMap<>();
	private WorldPlan plan = new WorldPlan();
	private boolean planBroken;
	private long nextWither;
	private long nextLine;

	@Override
	public void onInitialize() {
		ServerLifecycleEvents.SERVER_STARTED.register(this::load);
		ServerTickEvents.END_SERVER_TICK.register(this::tick);
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (!(entity instanceof ServerPlayer p)) return;
			onHit(p, source.getEntity());
			onDeath(p);
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof ServerPlayer p) onHit(p, source.getEntity());
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> plan.groups.forEach(g -> release(server, g)));
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player instanceof ServerPlayer p && level.getBlockState(hit.getBlockPos()).is(Blocks.BELL)) wakeBoss(p);
			return InteractionResult.PASS;
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> {
			dispatcher.register(root("unstablebots")
					.then(Commands.literal("stop").executes(this::disableAll))
					.then(Commands.literal("status").executes(this::status))
					.then(Commands.literal("reload").executes(c -> {
						clearAll(c.getSource().getServer());
						load(c.getSource().getServer());
						return planBroken ? fail(c, "unstable-bots.json has a mistake in it. See the log.") : ok(c, "Reloaded.");
					}))
					.then(Commands.literal("withers").then(Commands.argument("count", IntegerArgumentType.integer(0, 20))
							.executes(this::withers)))
					.then(Commands.literal("size").then(placeName()
							.then(Commands.argument("blocks", IntegerArgumentType.integer(1, 128)).executes(this::size))))
					.then(Commands.literal("people").then(placeName()
							.then(Commands.argument("count", IntegerArgumentType.integer(0, 50)).executes(this::people))))
					.then(Commands.literal("add").then(placeName().then(Commands.argument("bot", StringArgumentType.word())
							.executes(c -> add(c, "wander", "none"))
							.then(oneOf("job", "wander", "hold", "guard", "boss")
									.executes(c -> add(c, StringArgumentType.getString(c, "job"), "none"))
									.then(oneOf("gear", "none", "iron", "diamond", "netherite", "random")
											.executes(c -> add(c, StringArgumentType.getString(c, "job"), StringArgumentType.getString(c, "gear"))))))))
					.then(Commands.literal("remove").then(placeName().then(Commands.argument("bot", StringArgumentType.word())
							.suggests((c, b) -> {
								Group g = plan.group(StringArgumentType.getString(c, "place"));
								return SharedSuggestionProvider.suggest(g == null ? List.of() : g.members.stream().map(m -> m.name).toList(), b);
							})
							.executes(this::remove))))
					.then(Commands.literal("delete").then(placeName().executes(this::delete)))
					.then(Commands.literal("place").then(placeName()
							.executes(c -> place(c, BlockPos.containing(c.getSource().getPosition())))
							.then(Commands.argument("pos", BlockPosArgument.blockPos())
									.executes(c -> place(c, BlockPosArgument.getBlockPos(c, "pos")))))));
			// short form; joins the terrain mod's /unstable when that is installed too
			dispatcher.register(root("unstable"));
		});
	}

	private LiteralArgumentBuilder<CommandSourceStack> root(String name) {
		return Commands.literal(name).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(Commands.literal("enable")
						.then(Commands.literal("all").executes(this::enableAll))
						.then(placeName().executes(this::enable)))
				.then(Commands.literal("disable").executes(this::disableAll)
						.then(Commands.literal("all").executes(this::disableAll))
						.then(placeName().executes(this::disable)));
	}

	private RequiredArgumentBuilder<CommandSourceStack, String> placeName() {
		return Commands.argument("place", StringArgumentType.word())
				.suggests((c, b) -> SharedSuggestionProvider.suggest(plan.groups.stream().map(g -> g.id), b));
	}

	private static RequiredArgumentBuilder<CommandSourceStack, String> oneOf(String name, String... words) {
		return Commands.argument(name, StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(words, b));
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
		held.clear();
		nextWither = 0;
		nextLine = 0;
		for (Group g : plan.groups) {
			for (Member m : g.members) bots.put(m.name, new Bot(g, m));
		}
		findPlaces(server, plan.groups.stream().filter(g -> g.on).toList());
	}

	/** Asks AUU where these places are. Places set by hand have no AUU name and stay as they are. */
	private void findPlaces(MinecraftServer server, List<Group> groups) {
		if (!AuuPlaces.installed()) return;
		AuuPlaces auu = AuuPlaces.open(server);
		for (Group g : groups) {
			if (g.auu == null) continue;
			AuuPlaces.Spot s = null;
			if (g.auu.startsWith("@")) {
				String[] p = g.auu.substring(1).split(" ");
				s = new AuuPlaces.Spot("minecraft:overworld", Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]), true, null);
			} else if (auu != null) {
				s = auu.find(g.auu);
			}
			g.missing = s == null ? null : s.missing();
			if (s == null || g.missing != null) {
				// a wrong old position is worse than none: AUU may have this build switched off here
				if (auu != null) g.placed = false;
				continue;
			}
			g.x = s.x();
			g.y = s.y();
			g.z = s.z() + g.auuOffsetZ;
			g.surface = s.surface();
			g.dimension = s.dimension();
			g.placed = true;
			g.settled = false;
		}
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
		ServerLevel level = src.getLevel();
		// under a roof or in a cave its people stay on that floor; under open sky they walk the ground
		if (level.dimensionType().hasCeiling()) {
			g.surface = false;
		} else if (level.hasChunk(p.getX() >> 4, p.getZ() >> 4)) {
			g.surface = p.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()) - 1;
		}
		g.x = p.getX();
		g.y = p.getY();
		g.z = p.getZ();
		g.dimension = level.dimension().identifier().toString();
		g.placed = true;
		g.settled = false;
	}

	/** Why a place can't be turned on, or null when it can. */
	private String problem(CommandContext<CommandSourceStack> c, Group g) {
		if (!hasVexBot(c.getSource().getServer())) return "VexBot is not installed.";
		if (g == null) return "Unknown place. Press Tab to see the names, or stand somewhere and make it with /unstablebots place <name>.";
		if (g.placed) return null;
		return g.missing != null
				? "AUU says: " + g.missing + " Or stand somewhere and run /unstablebots place " + g.id + "."
				: "I don't know where " + g.id + " is. Stand there and run /unstablebots place " + g.id + ".";
	}

	private int enable(CommandContext<CommandSourceStack> c) {
		Group g = plan.group(StringArgumentType.getString(c, "place"));
		if (g != null) findPlaces(c.getSource().getServer(), List.of(g)); // a build may have been switched on since
		String problem = problem(c, g);
		if (problem != null) return fail(c, problem);
		g.on = true;
		if (!save(c)) return 0;
		return ok(c, g.id + " is on: " + g.members.size() + " bots are arriving at " + where(g)
				+ ". They stay until you run /unstablebots disable " + g.id + ".");
	}

	private int enableAll(CommandContext<CommandSourceStack> c) {
		findPlaces(c.getSource().getServer(), plan.groups);
		int places = 0, people = 0;
		for (Group g : plan.groups) {
			if (problem(c, g) != null) continue;
			g.on = true;
			places++;
			people += g.members.size();
		}
		if (places == 0) return fail(c, "No place is ready. Stand somewhere and run /unstablebots place <name>.");
		return save(c) ? ok(c, places + " places are on, " + people + " bots in total. If the game lags, disable some.") : 0;
	}

	private int disable(CommandContext<CommandSourceStack> c) {
		Group g = plan.group(StringArgumentType.getString(c, "place"));
		if (g == null) return fail(c, "Unknown place. Press Tab to see the names.");
		clear(c.getSource().getServer(), g);
		g.on = false;
		return save(c) ? ok(c, g.id + " is off.") : 0;
	}

	private int disableAll(CommandContext<CommandSourceStack> c) {
		clearAll(c.getSource().getServer());
		for (Group g : plan.groups) g.on = false;
		return save(c) ? ok(c, "All bots are off.") : 0;
	}

	private static String where(Group g) {
		String dim = g.dimension.replace("minecraft:", "");
		return g.x + " " + g.y + " " + g.z + (dim.equals("overworld") ? "" : " in " + dim);
	}

	/** Moves a place here, or makes a new one when nobody has used the name yet. */
	private int place(CommandContext<CommandSourceStack> c, BlockPos pos) {
		String id = StringArgumentType.getString(c, "place");
		if (!id.matches("[A-Za-z0-9_-]*[A-Za-z0-9][A-Za-z0-9_-]*") || id.length() > 32 || id.equalsIgnoreCase("all")) {
			return fail(c, "Pick another name: letters, numbers, _ and - only, and not \"all\".");
		}
		MinecraftServer server = c.getSource().getServer();
		Group g = plan.group(id);
		boolean fresh = g == null;
		if (fresh) {
			g = plan.create(id);
			for (int i = 0; i < 4; i++) join(g, freeName(server), Role.WANDER, "none");
		} else {
			clear(server, g);
		}
		moveTo(g, c.getSource(), pos);
		g.auu = null;
		if (!save(c)) return 0;
		return ok(c, fresh
				? "Made " + g.id + " at " + where(g) + " with " + g.members.size() + " people. Run /unstablebots enable " + g.id + " to bring them in."
				: g.id + " is now at " + where(g) + ".");
	}

	private int size(CommandContext<CommandSourceStack> c) {
		Group g = plan.group(StringArgumentType.getString(c, "place"));
		if (g == null) return fail(c, "Unknown place. Press Tab to see the names.");
		g.radius = IntegerArgumentType.getInteger(c, "blocks");
		return save(c) ? ok(c, "People in " + g.id + " now walk up to " + g.radius + " blocks from its middle.") : 0;
	}

	private int people(CommandContext<CommandSourceStack> c) {
		Group g = plan.group(StringArgumentType.getString(c, "place"));
		if (g == null) return fail(c, "Unknown place. Press Tab to see the names.");
		MinecraftServer server = c.getSource().getServer();
		int count = IntegerArgumentType.getInteger(c, "count");
		// leaders are listed first, so they are the last to go
		while (g.members.size() > count) leave(server, g, g.members.getLast());
		while (g.members.size() < count) join(g, freeName(server), Role.WANDER, "none");
		return save(c) ? ok(c, g.id + " has " + count + " people.") : 0;
	}

	private int add(CommandContext<CommandSourceStack> c, String job, String gear) {
		Group g = plan.group(StringArgumentType.getString(c, "place"));
		if (g == null) return fail(c, "Unknown place. Press Tab to see the names.");
		String name = StringArgumentType.getString(c, "bot");
		if (!name.matches("[A-Za-z0-9_]{1,16}")) return fail(c, "Bot names are up to 16 letters, numbers and _.");
		if (!List.of("wander", "hold", "guard", "boss").contains(job)) return fail(c, "The job is wander, hold, guard or boss.");
		if (!List.of("none", "iron", "diamond", "netherite", "random").contains(gear)) {
			return fail(c, "The gear is none, iron, diamond, netherite or random.");
		}
		MinecraftServer server = c.getSource().getServer();
		Group home = plan.home(name);
		if (home != null && home != g) return fail(c, name + " already lives in " + home.id + ". Remove them there first.");
		if (home == null && online(server, name) != null) return fail(c, name + " is already in this world.");
		// adding someone again changes their job and gear
		if (home == g) leave(server, g, member(g, name));
		join(g, name, Role.valueOf(job.toUpperCase(Locale.ROOT)), gear);
		return save(c) ? ok(c, name + " lives in " + g.id + " now.") : 0;
	}

	private int remove(CommandContext<CommandSourceStack> c) {
		Group g = plan.group(StringArgumentType.getString(c, "place"));
		if (g == null) return fail(c, "Unknown place. Press Tab to see the names.");
		Member m = member(g, StringArgumentType.getString(c, "bot"));
		if (m == null) return fail(c, "Nobody by that name lives in " + g.id + ".");
		leave(c.getSource().getServer(), g, m);
		return save(c) ? ok(c, m.name + " left " + g.id + ".") : 0;
	}

	private int delete(CommandContext<CommandSourceStack> c) {
		Group g = plan.group(StringArgumentType.getString(c, "place"));
		if (g == null) return fail(c, "Unknown place. Press Tab to see the names.");
		if (!g.custom) return fail(c, g.id + " comes with the mod. Use /unstablebots disable " + g.id + " instead.");
		MinecraftServer server = c.getSource().getServer();
		clear(server, g);
		for (Member m : List.copyOf(g.members)) leave(server, g, m);
		plan.groups.remove(g);
		return save(c) ? ok(c, g.id + " is gone.") : 0;
	}

	private String freeName(MinecraftServer server) {
		return plan.freeName(name -> online(server, name) != null);
	}

	private static Member member(Group g, String name) {
		for (Member m : g.members) if (m.name.equalsIgnoreCase(name)) return m;
		return null;
	}

	private void join(Group g, String name, Role role, String gear) {
		g.add(role, gear, name);
		bots.put(name, new Bot(g, g.members.getLast()));
	}

	private void leave(MinecraftServer server, Group g, Member m) {
		dismiss(server, g, m);
		g.members.remove(m);
		Bot b = bots.get(m.name);
		if (b != null && b.group == g) bots.remove(m.name);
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
		StringBuilder sb = new StringBuilder("Places:");
		List<String> off = new ArrayList<>();
		for (Group g : plan.groups) {
			long online = g.members.stream().filter(m -> online(server, m.name) != null).count();
			if (!g.on && online == 0) {
				off.add(g.id);
				continue;
			}
			sb.append("\n ").append(g.id).append(g.on ? " ON: " : " off: ").append(online).append("/").append(g.members.size());
			sb.append(g.placed ? " at " + where(g) : g.missing != null ? " (AUU says: " + g.missing + ")" : " not placed");
		}
		if (!off.isEmpty()) sb.append("\n Off: ").append(String.join(", ", off));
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

	/** A real player at this place, at any height. */
	private ServerPlayer visitor(ServerLevel level, Group g, double range) {
		for (ServerPlayer p : level.players()) {
			double dx = p.getX() - g.x, dz = p.getZ() - g.z;
			if (isReal(p) && p.isAlive() && !p.isSpectator() && dx * dx + dz * dz <= range * range) return p;
		}
		return null;
	}

	/** Somewhere to stand inside the place. Falls back to the exact spot it was placed at. */
	private BlockPos spot(ServerLevel level, Group g) {
		if (!g.settled && level.hasChunk(g.x >> 4, g.z >> 4)) settle(level, g);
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
				if (standable(level, p)) return p;
			}
		}
		return new BlockPos(g.x, g.y, g.z);
	}

	/** AUU gives rough heights for indoor places, and a hand-placed one may be in mid-air: move it to a floor. */
	private static void settle(ServerLevel level, Group g) {
		g.settled = true;
		if (g.surface) return;
		BlockPos p = new BlockPos(g.x, g.y, g.z);
		// from the air it is the floor below, even when the roof is nearer
		for (int d = 0; d <= 48 && level.getBlockState(p.below(d)).isAir(); d++) {
			if (!standable(level, p.below(d))) continue;
			g.y -= d;
			return;
		}
		for (int d = 1; d <= 48; d++) {
			for (int dy : new int[] {-d, d}) {
				if (!standable(level, p.above(dy))) continue;
				g.y += dy;
				return;
			}
		}
	}

	private static boolean standable(ServerLevel level, BlockPos p) {
		return level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()
				&& level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP);
	}

	private static String xyz(BlockPos p) {
		return p.getX() + " " + p.getY() + " " + p.getZ();
	}

	// ---- the loop ----

	private void tick(MinecraftServer server) {
		if (server.getTickCount() % 20 != 0 || !hasVexBot(server)) return;
		long now = server.getTickCount();
		boolean spawnedOne = false;
		for (Group g : plan.groups) {
			ServerLevel level = g.on && g.placed ? levelOf(server, g) : null;
			if (level == null) continue;
			boolean waiting = false;
			for (Member m : g.members) {
				Bot b = bots.get(m.name);
				if (b == null || b.group != g) continue;
				ServerPlayer body = online(server, m.name);
				if (body == null) {
					if (now < b.spawnAt) continue;
					waiting = true;
					// one new bot a second keeps arriving somewhere from stalling the game
					if (!spawnedOne && ready(level, g)) {
						spawnedOne = true;
						spawn(server, level, b, now);
					}
					continue;
				}
				if (!body.isAlive()) continue;
				if (!b.geared) gear(server, b);
				act(server, level, b, body, now);
			}
			if (!waiting && g.members.stream().allMatch(m -> online(server, m.name) != null)) release(server, g);
			if (g.withers > 0) keepWithers(server, level, g, now);
			chatter(server, level, g, now);
		}
	}

	/** Asks for the middle of a place to load, and says whether it has. Loading happens in the background. */
	private boolean ready(ServerLevel level, Group g) {
		int cx = g.x >> 4, cz = g.z >> 4;
		List<ChunkPos> chunks = held.get(g);
		if (chunks == null) {
			chunks = new ArrayList<>();
			for (int x = cx - 1; x <= cx + 1; x++) {
				// only remember chunks nobody else had forced, so letting go never undoes someone's forceload
				for (int z = cz - 1; z <= cz + 1; z++) if (level.setChunkForced(x, z, true)) chunks.add(new ChunkPos(x, z));
			}
			held.put(g, chunks);
		}
		return level.hasChunk(cx, cz);
	}

	private void release(MinecraftServer server, Group g) {
		List<ChunkPos> chunks = held.remove(g);
		ServerLevel level = chunks == null ? null : levelOf(server, g);
		if (level != null) for (ChunkPos c : chunks) level.setChunkForced(c.x, c.z, false);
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
		if (body.level() != level) { // wandered through a portal, or came back to life at world spawn
			b.target = null;
			run(server, "vexbot attack stop " + b.member.name);
			runIn(server, b.group, "tp " + b.member.name + " " + xyz(spot(level, b.group)));
			return;
		}
		if (b.target != null) {
			ServerPlayer t = online(server, b.target);
			double giveUp = plan.chaseDistance;
			if (t != null && t.isAlive() && t.level() == body.level() && t.distanceToSqr(body) < giveUp * giveUp) return;
			calm(server, level, b, now);
			return;
		}
		boolean walks = b.member.role == Role.WANDER || b.member.role == Role.GUARD;
		if (walks && now >= b.nextMove) {
			b.nextMove = now + 300 + rng.nextInt(600);
			runIn(server, b.group, "vexbot goto " + b.member.name + " " + xyz(spot(level, b.group)));
		}
	}

	private void calm(MinecraftServer server, ServerLevel level, Bot b, long now) {
		b.target = null;
		b.nextMove = now + 600;
		run(server, "vexbot attack stop " + b.member.name);
		runIn(server, b.group, "vexbot goto " + b.member.name + " " + xyz(spot(level, b.group)));
	}

	/** Someone hit a bot: it fights back, and guards of the same place standing close by help it. */
	private void onHit(ServerPlayer victim, Entity by) {
		Bot hit = bots.get(victim.getScoreboardName());
		if (hit == null || !(by instanceof ServerPlayer p) || !isReal(p) || p.isCreative() || !p.isAlive()) return;
		MinecraftServer server = victim.level().getServer();
		for (Member m : hit.group.members) {
			Bot b = bots.get(m.name);
			if (b == null || b.group != hit.group || b.target != null) continue;
			if (b != hit && m.role != Role.GUARD) continue;
			ServerPlayer body = online(server, m.name);
			if (body == null || !body.isAlive() || body.level() != p.level()) continue;
			if (body.distanceToSqr(victim) <= (double) plan.helpDistance * plan.helpDistance) attack(server, b, p);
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

	// ---- Lakerek: AFK until someone rings a bell in his temple, or hits him ----

	private void wakeBoss(ServerPlayer ringer) {
		if (!isReal(ringer)) return;
		MinecraftServer server = ringer.level().getServer();
		for (Bot b : bots.values()) {
			if (b.member.role != Role.BOSS || b.target != null) continue;
			ServerPlayer body = online(server, b.member.name);
			if (body == null || !body.isAlive() || body.level() != ringer.level() || body.distanceToSqr(ringer) > 48 * 48) continue;
			run(server, "vexbot say " + b.member.name + " who woke me up? hit me if you want a fight");
			run(server, "vexbot lookat " + b.member.name + " " + ringer.getScoreboardName());
		}
	}

	private void onDeath(ServerPlayer p) {
		Bot b = bots.get(p.getScoreboardName());
		if (b == null || !b.group.on) return;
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

	private void clear(MinecraftServer server, Group g) {
		release(server, g);
		for (Member m : g.members) dismiss(server, g, m);
		if (g.on && g.withers > 0) killWithers(server);
	}

	private void dismiss(MinecraftServer server, Group g, Member m) {
		Bot b = bots.get(m.name);
		if (b == null || b.group != g) return;
		if (g.on && online(server, m.name) != null) run(server, "vexbot kill " + m.name);
		b.target = null;
		b.spawnAt = 0;
	}

	private void clearAll(MinecraftServer server) {
		for (Group g : plan.groups) clear(server, g);
	}
}
