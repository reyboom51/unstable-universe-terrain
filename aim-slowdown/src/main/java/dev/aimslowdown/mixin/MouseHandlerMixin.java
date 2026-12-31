package dev.aimslowdown.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.aimslowdown.AimSlowdown;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	/** Runs every frame, right where the game turns mouse movement into camera movement. */
	@WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
	private void aimslowdown$turn(LocalPlayer player, double dx, double dy, Operation<Void> turn) {
		double[] slowed = AimSlowdown.slow(player, dx, dy);
		turn.call(player, slowed[0], slowed[1]);
	}
}
