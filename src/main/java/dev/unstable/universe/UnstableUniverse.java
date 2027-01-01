package dev.unstable.universe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import dev.unstable.universe.gen.Landmark;
import dev.unstable.universe.gen.Orbitals;
import dev.unstable.universe.gen.Regions;
import dev.unstable.universe.gen.SkyGen;
import dev.unstable.universe.gen.UnderRegion;
import dev.unstable.universe.gen.UnderworldBiomeSource;
import dev.unstable.universe.gen.UnstableBiomeSource;
import dev.unstable.universe.gen.UnstableChunkGenerator;
import dev.unstable.universe.gen.Zone;
import dev.unstable.universe.people.Director;

public class UnstableUniverse implements ModInitializer {
	public static final String MOD_ID = "unstableuniverse";
	public static final ResourceKey<Level> SKY = ResourceKey.create(Registries.DIMENSION, id("sky"));
	public static final Predicate<CommandSourceStack> OPERATOR = Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);
	public static final ResourceKey<Level> UNDERWORLD = ResourceKey.create(Registries.DIMENSION, id("underworld"));

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("unstable"), UnstableChunkGenerator.CODEC);
		Registry.register(BuiltInRegistries.BIOME_SOURCE, id("unstable"), UnstableBiomeSource.CODEC);
		Registry.register(BuiltInRegistries.BIOME_SOURCE, id("underworld"), UnderworldBiomeSource.CODEC);

		ServerLifecycleEvents.SERVER_STARTING.register(Settings::load);
		ServerLifecycleEvents.SERVER_STARTING.register(Builds::load);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> Builds.unload());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> Settings.unload());
		Rules.register();
		Director.register();

		UseItemCallback.EVENT.register(OrbitalCannons::onUse);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			OrbitalCannons.tick(server);
			underworldTick(server);
			skyTick(server);
			Builds.tick(server);
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				Commands.literal("unstable")
						.requires(OPERATOR)
						.executes(UnstableUniverse::openMenu)
						.then(Commands.literal("menu").executes(UnstableUniverse::openMenu))
						.then(Commands.literal("build")
								.then(Commands.literal("list").executes(UnstableUniverse::listBuilds))
								.then(Commands.literal("stop").executes(c -> {
									int stopped = Builds.stop();
									c.getSource().sendSuccess(() -> Component.literal(stopped == 0 ? "Nothing was being placed." : "Stopped. Blocks already placed stay."), true);
									return stopped;
								}))
								.then(Commands.literal("place").then(Commands.argument("file", StringArgumentType.string())
										.suggests((c, b) -> SharedSuggestionProvider.suggest(Builds.files().stream().map(UnstableUniverse::quoted), b))
										.executes(c -> Builds.place(c.getSource(), StringArgumentType.getString(c, "file"), BlockPos.containing(c.getSource().getPosition())) ? 1 : 0)
										.then(Commands.argument("pos", BlockPosArgument.blockPos())
												.executes(c -> Builds.place(c.getSource(), StringArgumentType.getString(c, "file"), BlockPosArgument.getBlockPos(c, "pos")) ? 1 : 0)))))
						.then(Commands.literal("settings").executes(UnstableUniverse::listSettings))
						.then(Commands.literal("set").then(Commands.argument("option", StringArgumentType.word())
								.suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Settings.Option.values()).map(o -> o.key), b))
								.then(Commands.argument("value", IntegerArgumentType.integer(0, 30_000_000))
										.executes(UnstableUniverse::set))))
						.then(Commands.literal("people").executes(c -> {
							String people = Director.describe(c.getSource().getLevel(), c.getSource().getPosition());
							c.getSource().sendSystemMessage(Component.literal(people));
							return 1;
						}))
						.then(Commands.literal("zones").executes(UnstableUniverse::listZones))
						.then(Commands.literal("tp").then(Commands.argument("zone", StringArgumentType.word())
								.suggests((c, b) -> SharedSuggestionProvider.suggest(tpTargets(), b))
								.executes(UnstableUniverse::tp)))
						.then(Commands.literal("rod").then(Commands.argument("type", StringArgumentType.word())
								.suggests((c, b) -> SharedSuggestionProvider.suggest(new String[] {"stab", "nuke"}, b))
								.executes(UnstableUniverse::giveRod)))
						.then(Commands.literal("strike").then(Commands.argument("type", StringArgumentType.word())
								.suggests((c, b) -> SharedSuggestionProvider.suggest(new String[] {"stab", "nuke"}, b))
								.then(Commands.argument("pos", BlockPosArgument.blockPos())
										.executes(UnstableUniverse::strike))))));
	}

	// ---- Underworld: fall out of the bottom of the Nether and you land in it ----

	private static boolean isUnstableNether(ServerLevel level) {
		return level.getChunkSource().getGenerator() instanceof UnstableChunkGenerator g && g.isNether();
	}

	private static void underworldTick(MinecraftServer server) {
		ServerLevel nether = server.getLevel(Level.NETHER);
		ServerLevel under = server.getLevel(UNDERWORLD);
		if (nether == null || under == null || !isUnstableNether(nether) || !Settings.on(Settings.Option.UNDERWORLD_TRAVEL)) return;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.level() != nether || player.getY() > nether.getMinY() - 6) continue;
			int x = player.getBlockX(), z = player.getBlockZ();
			sendTo(player, under, x, z, "You fell through the bottom of the Nether into the Underworld.");
		}
	}

	// ---- the Sky: fly high enough and you reach it; fall off and you come back down ----

	private static final int SKY_ENTRY = 500;

	private static void skyTick(MinecraftServer server) {
		ServerLevel sky = server.getLevel(SKY);
		ServerLevel over = server.overworld();
		if (sky == null || !(over.getChunkSource().getGenerator() instanceof UnstableChunkGenerator)) return;
		for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
			if (player.isDeadOrDying()) continue;
			if (player.level() == over && player.getY() > SKY_ENTRY && !player.isSpectator() && Settings.on(Settings.Option.SKY_TRAVEL)) {
				int[] p = SkyGen.nearestIsland(UnstableChunkGenerator.seedOf(sky.getChunkSource().randomState()), player.getBlockX(), player.getBlockZ());
				sendTo(player, sky, p[0], p[1], "You broke through into the Sky.");
			} else if (player.level() == sky && player.getY() < sky.getMinY() - 10) {
				player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 90));
				player.resetFallDistance();
				player.teleportTo(over, player.getX(), 400, player.getZ(), Set.<Relative>of(), player.getYRot(), player.getXRot(), false);
				player.sendSystemMessage(Component.literal("You fell out of the Sky.").withStyle(ChatFormatting.AQUA));
			}
		}
	}

	/** A column near a position whose top block can be stood on, or the position itself. */
	private static BlockPos footing(ServerLevel level, int x, int z) {
		for (int r = 0; r <= 48; r += 6) {
			for (int dx = -r; dx <= r; dx += 6) {
				for (int dz = -r; dz <= r; dz += 6) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
					level.getChunk((x + dx) >> 4, (z + dz) >> 4);
					int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x + dx, z + dz);
					if (y <= level.getMinY() + 1) continue;
					BlockState ground = level.getBlockState(new BlockPos(x + dx, y - 1, z + dz));
					if (ground.getFluidState().isEmpty() && !ground.is(Blocks.MAGMA_BLOCK)) return new BlockPos(x + dx, y, z + dz);
				}
			}
		}
		return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
	}

	private static void sendTo(ServerPlayer player, ServerLevel level, int x, int z, String message) {
		level.getChunk(x >> 4, z >> 4);
		BlockPos spot = footing(level, x, z);
		x = spot.getX();
		z = spot.getZ();
		int y = spot.getY();
		if (y <= level.getMinY() + 1) {
			y = 150;
			player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 40));
		}
		player.resetFallDistance();
		player.teleportTo(level, x + 0.5, y, z + 0.5, Set.<Relative>of(), player.getYRot(), player.getXRot(), false);
		player.resetFallDistance();
		if (message != null) player.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.DARK_RED));
	}

	// ---- commands ----

	private static List<String> tpTargets() {
		List<String> all = new ArrayList<>(List.of("orbitals", "underworld", "sky"));
		for (Zone zone : Zone.values()) if (zone != Zone.VANILLA) all.add(zone.id());
		for (UnderRegion region : UnderRegion.values()) all.add("under_" + region.id());
		for (Landmark mark : Landmark.values()) all.add(mark.id());
		return all;
	}

	private static String quoted(String name) {
		return name.matches("[0-9A-Za-z_.+-]+") ? name : '"' + name + '"';
	}

	private static int listBuilds(CommandContext<CommandSourceStack> ctx) {
		List<String> files = Builds.files();
		StringBuilder sb = new StringBuilder(files.isEmpty() ? "No builds yet. Put .litematic or .schem files in config/unstableuniverse/builds" : "Builds you can place:");
		for (String file : files) sb.append("\n ").append(file);
		for (Builds.Placed p : Builds.placed()) sb.append("\nIn this world: ").append(p.name()).append(" at ").append(p.x()).append(", ").append(p.z()).append(" in ").append(p.dimension());
		ctx.getSource().sendSystemMessage(Component.literal(sb.toString()));
		return files.size();
	}

	private static int openMenu(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		UniverseMenu.open(ctx.getSource().getPlayerOrException(), UniverseMenu.Page.HOME);
		return 1;
	}

	private static int listSettings(CommandContext<CommandSourceStack> ctx) {
		StringBuilder sb = new StringBuilder("Options for this world:");
		for (Settings.Option o : Settings.Option.values()) {
			sb.append("\n ").append(o.key).append(" = ").append(Settings.get(o)).append("  ").append(o.help);
		}
		ctx.getSource().sendSystemMessage(Component.literal(sb.toString()));
		return 1;
	}

	private static int set(CommandContext<CommandSourceStack> ctx) {
		Settings.Option o = Settings.Option.byKey(StringArgumentType.getString(ctx, "option"));
		int value = IntegerArgumentType.getInteger(ctx, "value");
		if (o == null || o.isSwitch() && value > 1) {
			ctx.getSource().sendFailure(Component.literal(o == null ? "Unknown option. See /unstable settings" : o.key + " takes 0 or 1."));
			return 0;
		}
		Settings.set(o, value);
		ctx.getSource().sendSuccess(() -> Component.literal(o.key + " is now " + o.show(value)
				+ (o.terrain ? ". Only new chunks change." : ".")), true);
		return 1;
	}

	private static int listZones(CommandContext<CommandSourceStack> ctx) {
		StringBuilder sb = new StringBuilder("Unstable regions (x, z):");
		for (Zone zone : Zone.values()) {
			if (zone == Zone.VANILLA) continue;
			int[] p = Regions.startOf(zone);
			sb.append("\n ").append(zone.id()).append(": ").append(p[0]).append(", ").append(p[1]);
		}
		sb.append("\n orbitals: ").append(Orbitals.CONTROL_X).append(", ").append(Orbitals.CONTROL_Z)
				.append(" at y ").append(Orbitals.BASE_Y);
		sb.append("\n underworld: dig through the floor of the Nether");
		sb.append("\n sky: fly above y ").append(SKY_ENTRY);
		for (Landmark mark : Landmark.values()) {
			sb.append("\n ").append(mark.id()).append(": ").append(mark.x).append(", ").append(mark.z);
			if (!mark.mode.equals("overworld")) sb.append(" in the ").append(mark.mode);
		}
		ctx.getSource().sendSystemMessage(Component.literal(sb.toString()));
		return 1;
	}

	private static int tp(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		String problem = travel(player, StringArgumentType.getString(ctx, "zone"));
		if (problem == null) return 1;
		ctx.getSource().sendFailure(Component.literal(problem));
		return 0;
	}

	/** Takes a player to a named place. Returns what went wrong, or null. */
	static String travel(ServerPlayer player, String name) {
		MinecraftServer server = player.level().getServer();
		ServerLevel over = server.overworld(), under = server.getLevel(UNDERWORLD), sky = server.getLevel(SKY);
		if (name.startsWith("build:")) {
			Builds.Placed placed = Builds.find(name.substring(6));
			ServerLevel level = placed == null ? null : Builds.level(server, placed);
			if (level == null) return "That build is gone.";
			player.resetFallDistance();
			player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 30));
			player.teleportTo(level, placed.x() + 0.5, placed.y() + 1, placed.z() + 0.5, Set.<Relative>of(), player.getYRot(), player.getXRot(), false);
			return null;
		}
		if (!(over.getChunkSource().getGenerator() instanceof UnstableChunkGenerator)) {
			return "This world was not made with the Unstable world type.";
		}
		if (name.equals("orbitals")) {
			player.teleportTo(over, Orbitals.CONTROL_X + 0.5, Orbitals.BASE_Y + 1, Orbitals.CONTROL_Z + 2.5,
					Set.<Relative>of(), -90f, 0f, false);
			player.sendSystemMessage(Component.literal("Orbital array. Cast a fishing rod onto a station's pressure plate to link it.")
					.withStyle(ChatFormatting.GOLD));
			return null;
		}
		if (name.equals("sky")) {
			if (sky == null) return "The Sky dimension is missing.";
			int[] p = SkyGen.nearestIsland(UnstableChunkGenerator.seedOf(sky.getChunkSource().randomState()), player.getBlockX(), player.getBlockZ());
			sendTo(player, sky, p[0], p[1], null);
			return null;
		}
		if (name.equals("underworld")) {
			if (under == null) return "The Underworld dimension is missing.";
			sendTo(player, under, player.getBlockX(), player.getBlockZ(), null);
			return null;
		}
		for (UnderRegion region : UnderRegion.values()) {
			if (!name.equals("under_" + region.id())) continue;
			if (under == null) return "The Underworld dimension is missing.";
			// Far out in the Overworld there is no matching patch to look for, so start from the middle.
			boolean there = player.level() == under;
			int[] p = region.nearest(there ? player.getBlockX() : 0, there ? player.getBlockZ() : 0);
			sendTo(player, under, p[0], p[1], null);
			return null;
		}
		for (Landmark mark : Landmark.values()) {
			if (!mark.id().equals(name)) continue;
			ServerLevel level = mark.mode.equals("sky") ? sky : mark.mode.equals("underworld") ? under : over;
			if (level == null) return "That dimension is missing.";
			if (!mark.enabled()) return "That place is switched off in this world.";
			int base = level.getChunkSource().getGenerator() instanceof UnstableChunkGenerator g ? mark.base(m -> g.ground(m, level, level.getChunkSource().randomState()), mark.arriveX) : 0;
			player.resetFallDistance();
			player.teleportTo(level, mark.x + mark.arriveX + 0.5, mark.arriveY + base, mark.z + mark.arriveZ + 0.5, Set.<Relative>of(), mark.arriveZ == 0 ? -90f : 180f, 0f, false);
			return null;
		}
		for (Zone zone : Zone.values()) {
			if (zone == Zone.VANILLA || !zone.id().equals(name)) continue;
			int[] p = Regions.startOf(zone);
			if (Regions.zoneAt(p[0], p[1]) != zone) return "That region is switched off in this world.";
			sendTo(player, over, p[0], p[1], null);
			return null;
		}
		return "Unknown place: " + name;
	}

	private static int giveRod(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		String type = StringArgumentType.getString(ctx, "type");
		int station = type.equals("nuke") ? 1 : 0;
		ItemStack rod = new ItemStack(Items.FISHING_ROD);
		OrbitalCannons.setRod(rod, station, OrbitalCannons.LOADED, 0);
		player.getInventory().add(rod);
		return 1;
	}

	private static int strike(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
		ServerLevel level = ctx.getSource().getLevel();
		ServerPlayer player = ctx.getSource().getPlayer();
		if (StringArgumentType.getString(ctx, "type").equals("nuke")) OrbitalCannons.nuke(level, pos, player);
		else OrbitalCannons.stab(level, pos, player);
		ctx.getSource().sendSuccess(() -> Component.literal("Orbital strike fired at " + pos.toShortString()), true);
		return 1;
	}
}
