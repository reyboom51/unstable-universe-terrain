package dev.snapshotrewind;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnapshotRewind implements ModInitializer {
	public static final String MOD_ID = "snapshotrewind";
	public static final Logger LOGGER = LoggerFactory.getLogger("Snapshot Rewind");

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		SnapshotConfig.load();
		SnapshotManager.init();

		PayloadTypeRegistry.playC2S().register(ActionPayload.TYPE, ActionPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE, (payload, context) -> run(context.player(), payload.action()));

		ServerTickEvents.END_SERVER_TICK.register(SnapshotManager::endTick);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> SnapshotManager.reset());
		ServerChunkEvents.CHUNK_LOAD.register(SnapshotManager::onChunkLoad);
		ServerChunkEvents.CHUNK_UNLOAD.register(SnapshotManager::onChunkUnload);
		ServerEntityEvents.ENTITY_LOAD.register(SnapshotManager::onEntityLoad);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> SnapshotManager.onJoin(handler.player));
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) ->
				!(entity instanceof ServerPlayer player && SnapshotManager.rewindInsteadOfDeath(player)));

		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) ->
				dispatcher.register(Commands.literal("snapshot")
						.requires(SnapshotRewind::allowed)
						.then(action("save", ActionPayload.Action.SAVE))
						.then(action("rewind", ActionPayload.Action.REWIND))
						.then(action("auto", ActionPayload.Action.TOGGLE_AUTO))
						.then(Commands.literal("messages").executes(c -> {
							SnapshotConfig.INSTANCE.messages = !SnapshotConfig.INSTANCE.messages;
							SnapshotConfig.save();
							reply(c.getSource(), SnapshotConfig.INSTANCE.messages ? "messages.on" : "messages.off");
							return 1;
						}))
						.then(Commands.literal("clear").executes(c -> {
							SnapshotManager.reset();
							reply(c.getSource(), "cleared");
							return 1;
						}))
						.then(Commands.literal("status").executes(c -> {
							Component status = SnapshotManager.status(c.getSource().getServer());
							c.getSource().sendSuccess(() -> status, false);
							return 1;
						}))));
	}

	private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> action(String name, ActionPayload.Action action) {
		return Commands.literal(name).executes(c -> {
			run(c.getSource().getPlayerOrException(), action);
			return 1;
		});
	}

	private static void reply(CommandSourceStack source, String key) {
		source.sendSuccess(() -> Component.translatable("snapshotrewind." + key), false);
	}

	/** Operators, plus whoever's singleplayer world it is, even with cheats off. */
	private static boolean allowed(CommandSourceStack source) {
		if (Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(source)) return true;
		ServerPlayer player = source.getPlayer();
		return player != null && source.getServer().isSingleplayerOwner(player.nameAndId());
	}

	private static void run(ServerPlayer player, ActionPayload.Action action) {
		if (!allowed(player.createCommandSourceStack())) {
			player.displayClientMessage(Component.translatable("snapshotrewind.denied"), true);
			return;
		}
		if (action == ActionPayload.Action.TOGGLE_AUTO) {
			SnapshotConfig.INSTANCE.autoRewindOnDeath = !SnapshotConfig.INSTANCE.autoRewindOnDeath;
			SnapshotConfig.save();
			player.displayClientMessage(Component.translatable(
					SnapshotConfig.INSTANCE.autoRewindOnDeath ? "snapshotrewind.auto.on" : "snapshotrewind.auto.off"), true);
		} else {
			SnapshotManager.request(player, action);
		}
	}
}
