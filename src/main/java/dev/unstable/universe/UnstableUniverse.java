package dev.unstable.universe;

import java.util.Arrays;
import java.util.Set;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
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
import net.minecraft.world.level.levelgen.Heightmap;

import dev.unstable.universe.gen.Orbitals;
import dev.unstable.universe.gen.Regions;
import dev.unstable.universe.gen.UnstableBiomeSource;
import dev.unstable.universe.gen.UnstableChunkGenerator;
import dev.unstable.universe.gen.Zone;

public class UnstableUniverse implements ModInitializer {
	public static final String MOD_ID = "unstableuniverse";
	public static final ResourceKey<Level> UNDERWORLD = ResourceKey.create(Registries.DIMENSION, id("underworld"));

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("unstable"), UnstableChunkGenerator.CODEC);
		Registry.register(BuiltInRegistries.BIOME_SOURCE, id("unstable"), UnstableBiomeSource.CODEC);

		UseItemCallback.EVENT.register(OrbitalCannons::onUse);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			OrbitalCannons.tick(server);
			underworldTick(server);
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				Commands.literal("unstable")
						.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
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
		return level.getChunkSource().getGenerator() instanceof UnstableChunkGenerator g && g.isNether()
				&& g.toggles.isOn(dev.unstable.universe.gen.Toggles.Terrain.UNDERWORLD);
	}

	private static void underworldTick(MinecraftServer server) {
		ServerLevel nether = server.getLevel(Level.NETHER);
		ServerLevel under = server.getLevel(UNDERWORLD);
		if (nether == null || under == null || !isUnstableNether(nether)) return;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.level() != nether || player.getY() > nether.getMinY() - 6) continue;
			int x = player.getBlockX(), z = player.getBlockZ();
			sendTo(player, under, x, z, "You fell through the bottom of the Nether into the Underworld.");
		}
	}

	private static void sendTo(ServerPlayer player, ServerLevel level, int x, int z, String message) {
		level.getChunk(x >> 4, z >> 4);
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
		if (y <= level.getMinY() + 1) {
			y = 150;
			player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 40));
		}
		player.resetFallDistance();
		player.teleportTo(level, x + 0.5, y + 1, z + 0.5, Set.<Relative>of(), player.getYRot(), player.getXRot(), false);
		player.resetFallDistance();
		if (message != null) player.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.DARK_RED));
	}

	// ---- commands ----

	private static String[] tpTargets() {
		String[] zones = Arrays.stream(Zone.values()).filter(z -> z != Zone.VANILLA).map(Zone::id).toArray(String[]::new);
		String[] all = Arrays.copyOf(zones, zones.length + 2);
		all[zones.length] = "orbitals";
		all[zones.length + 1] = "underworld";
		return all;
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
		ctx.getSource().sendSystemMessage(Component.literal(sb.toString()));
		return 1;
	}

	private static int tp(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		MinecraftServer server = ctx.getSource().getServer();
		String name = StringArgumentType.getString(ctx, "zone");
		if (name.equals("orbitals")) {
			player.teleportTo(server.overworld(), Orbitals.CONTROL_X + 0.5, Orbitals.BASE_Y + 1, Orbitals.CONTROL_Z + 2.5,
					Set.<Relative>of(), -90f, 0f, false);
			player.sendSystemMessage(Component.literal("Orbital array. Cast a fishing rod onto a station's pressure plate to link it.")
					.withStyle(ChatFormatting.GOLD));
			return 1;
		}
		if (name.equals("underworld")) {
			ServerLevel under = server.getLevel(UNDERWORLD);
			if (under == null) {
				ctx.getSource().sendFailure(Component.literal("The Underworld dimension is missing."));
				return 0;
			}
			sendTo(player, under, player.getBlockX(), player.getBlockZ(), null);
			return 1;
		}
		Zone zone = Arrays.stream(Zone.values()).filter(z -> z.id().equals(name)).findFirst().orElse(null);
		if (zone == null || zone == Zone.VANILLA) {
			ctx.getSource().sendFailure(Component.literal("Unknown region: " + name));
			return 0;
		}
		int[] p = Regions.startOf(zone);
		sendTo(player, server.overworld(), p[0], p[1], null);
		return 1;
	}

	private static int giveRod(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		String type = StringArgumentType.getString(ctx, "type");
		int station = type.equals("nuke") ? 1 : 0;
		ItemStack rod = new ItemStack(Items.FISHING_ROD);
		OrbitalCannons.setRod(rod, station, OrbitalCannons.LOADED, 0);
		player.getInventory().add(rod);
		return 1;
	}

	private static int strike(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
		ServerLevel level = ctx.getSource().getLevel();
		ServerPlayer player = ctx.getSource().getPlayer();
		if (StringArgumentType.getString(ctx, "type").equals("nuke")) OrbitalCannons.nuke(level, pos, player);
		else OrbitalCannons.stab(level, pos, player);
		ctx.getSource().sendSuccess(() -> Component.literal("Orbital strike fired at " + pos.toShortString()), true);
		return 1;
	}
}
