package dev.unstable.bots;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Fills the world with bot players by sending VexBot's own commands: roamers walk between towns,
 * bandits sit at camps and attack real players who come close. Nothing of VexBot is copied or bundled.
 */
public class UnstableBots implements ModInitializer {
	public static final Logger LOG = LoggerFactory.getLogger("unstablebots");

	private static class Bot {
		final String name;
		final boolean bandit;
		BotConfig.Place home;
		String target; // real player a bandit is attacking
		long nextRoam;

		Bot(String name, boolean bandit) {
			this.name = name;
			this.bandit = bandit;
		}
	}

	private final Random rng = new Random();
	private final Map<String, Bot> bots = new HashMap<>();
	private BotConfig config = new BotConfig();
	private long started = -1;
	private boolean spawned;

	@Override
	public void onInitialize() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			config = BotConfig.load(FabricLoader.getInstance().getConfigDir().resolve("unstable-bots.json"));
			bots.clear();
			spawned = false;
			started = -1;
		});
		ServerTickEvents.END_SERVER_TICK.register(this::tick);
		CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
				Commands.literal("unstablebots").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
						.then(Commands.literal("status").executes(c -> {
							long present = bots.keySet().stream().filter(n -> c.getSource().getServer().getPlayerList().getPlayerByName(n) != null).count();
							c.getSource().sendSuccess(() -> Component.literal(present + " of " + bots.size() + " bots online"), false);
							return 1;
						}))
						.then(Commands.literal("reload").executes(c -> {
							config = BotConfig.load(FabricLoader.getInstance().getConfigDir().resolve("unstable-bots.json"));
							c.getSource().sendSuccess(() -> Component.literal("Config reloaded. New counts apply after a restart."), false);
							return 1;
						}))));
	}

	private void run(MinecraftServer server, String command) {
		CommandSourceStack src = server.createCommandSourceStack().withSuppressedOutput();
		server.getCommands().performPrefixedCommand(src, command);
	}

	private int surfaceY(ServerLevel level, int x, int z) {
		level.getChunk(x >> 4, z >> 4);
		return level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
	}

	private int[] pointIn(ServerLevel level, BotConfig.Place p) {
		int x = p.x + rng.nextInt(p.radius * 2 + 1) - p.radius;
		int z = p.z + rng.nextInt(p.radius * 2 + 1) - p.radius;
		return new int[] {x, surfaceY(level, x, z), z};
	}

	private void spawnAll(MinecraftServer server) {
		ServerLevel level = server.overworld();
		if (config.towns.isEmpty() || config.camps.isEmpty()) return;
		List<Bot> list = new ArrayList<>();
		for (int i = 0; i < config.roamers; i++) list.add(new Bot(pick(config.roamerNames, i), false));
		for (int i = 0; i < config.bandits; i++) list.add(new Bot("[B]" + pick(config.banditNames, i), true));
		for (Bot b : list) {
			b.home = b.bandit ? config.camps.get(rng.nextInt(config.camps.size())) : config.towns.get(rng.nextInt(config.towns.size()));
			b.nextRoam = started + 20L * config.roamIntervalSeconds + rng.nextInt(20 * 60);
			bots.put(b.name, b);
		}
		for (Bot b : bots.values()) spawnBot(server, level, b);
	}

	private static String pick(List<String> names, int i) {
		String base = names.get(i % names.size());
		return i < names.size() ? base : base + (i / names.size() + 1);
	}

	private void spawnBot(MinecraftServer server, ServerLevel level, Bot b) {
		int[] p = pointIn(level, b.home);
		String kit = b.bandit ? config.banditKit : config.roamerKit;
		run(server, "vexbot spawn " + b.name + " " + p[0] + " " + p[1] + " " + p[2] + (kit.isBlank() ? "" : " " + kit));
	}

	private void tick(MinecraftServer server) {
		if (!config.enabled) return;
		long now = server.getTickCount();
		if (started < 0) started = now;
		if (now % 20 != 0) return;
		if (!spawned) {
			// wait for VexBot's command tree and the spawn chunks
			if (now - started < 200 || server.getCommands().getDispatcher().getRoot().getChild("vexbot") == null) return;
			spawned = true;
			spawnAll(server);
			return;
		}
		ServerLevel level = server.overworld();
		for (Bot b : bots.values()) {
			ServerPlayer bot = server.getPlayerList().getPlayerByName(b.name);
			if (bot == null) {
				if (now % 600 == 0) spawnBot(server, level, b); // respawn every 30 s while missing
				continue;
			}
			if (b.bandit) tickBandit(server, level, b, bot);
			else if (now >= b.nextRoam) {
				BotConfig.Place dest = config.towns.get(rng.nextInt(config.towns.size()));
				int[] p = pointIn(level, dest);
				run(server, "vexbot goto " + b.name + " " + p[0] + " " + p[1] + " " + p[2]);
				b.nextRoam = now + 20L * config.roamIntervalSeconds + rng.nextInt(20 * 60);
			}
		}
	}

	private void tickBandit(MinecraftServer server, ServerLevel level, Bot b, ServerPlayer bot) {
		ServerPlayer nearest = null;
		double best = (double) config.banditAggroRadius * config.banditAggroRadius;
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			if (bots.containsKey(p.getGameProfile().name()) || p.isSpectator() || p.level() != bot.level()) continue;
			double d = p.distanceToSqr(bot);
			if (d < best) {
				best = d;
				nearest = p;
			}
		}
		if (nearest != null) {
			String name = nearest.getGameProfile().name();
			if (!name.equals(b.target)) {
				b.target = name;
				run(server, "vexbot attack " + name + " " + b.name);
			}
		} else if (b.target != null) {
			b.target = null;
			run(server, "vexbot attack stop " + b.name);
			int[] p = pointIn(level, b.home);
			run(server, "vexbot goto " + b.name + " " + p[0] + " " + p[1] + " " + p[2]);
		}
	}
}
