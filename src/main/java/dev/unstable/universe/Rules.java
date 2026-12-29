package dev.unstable.universe;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Optional gameplay rules. Both are off by default. */
final class Rules {
	private Rules() {}

	static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (!(entity instanceof ServerPlayer dead) || !Settings.on(Settings.Option.DEATH_ROAR)) return;
			var roar = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.ENDER_DRAGON_GROWL);
			for (ServerPlayer p : dead.level().getServer().getPlayerList().getPlayers()) {
				p.connection.send(new ClientboundSoundPacket(roar, SoundSource.MASTER, p.getX(), p.getY(), p.getZ(),
						1f, 0.6f, p.getRandom().nextLong()));
			}
		});
		ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, bound) -> {
			int radius = Settings.get(Settings.Option.CHAT_RADIUS);
			if (radius <= 0) return true;
			Component line = Component.translatable("chat.type.text", sender.getDisplayName(), message.decoratedContent());
			for (ServerPlayer p : sender.level().getServer().getPlayerList().getPlayers()) {
				if (p.level() == sender.level() && p.distanceToSqr(sender) <= (double) radius * radius) p.sendSystemMessage(line);
			}
			return false;
		});
	}
}
