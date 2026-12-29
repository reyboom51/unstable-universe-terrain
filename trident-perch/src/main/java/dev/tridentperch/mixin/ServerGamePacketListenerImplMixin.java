package dev.tridentperch.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.tridentperch.Perch;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin {
	/** Servers kick players who float in mid-air; standing on a trident isn't floating. */
	@ModifyReturnValue(method = "noBlocksAround", at = @At("RETURN"))
	private boolean tridentperch$notFloating(boolean floating, Entity entity) {
		return floating && !(entity instanceof Player player && Perch.hasShaftBelow(player, 0, 0, 0.55));
	}
}
