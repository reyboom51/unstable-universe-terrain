package dev.unstable.universe;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;

/** Optional gameplay rules, all off by default. */
final class Rules {
	private Rules() {}

	private static final Identifier BOOST = UnstableUniverse.id("ghast_boost");

	/** Once a second is enough: only ghasts that carry a player matter. */
	private static void ghastTick(MinecraftServer server) {
		if (server.getTickCount() % 20 != 0) return;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!(player.getVehicle() instanceof HappyGhast ghast)) continue;
			AttributeInstance speed = ghast.getAttribute(Attributes.FLYING_SPEED);
			if (speed == null) continue;
			MobEffectInstance effect = Settings.on(Settings.Option.GHAST_BOOST) ? ghast.getEffect(MobEffects.SPEED) : null;
			if (effect == null) speed.removeModifier(BOOST);
			else speed.addOrUpdateTransientModifier(new AttributeModifier(BOOST, 0.75 * (effect.getAmplifier() + 1), AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		}
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(Rules::ghastTick);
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
