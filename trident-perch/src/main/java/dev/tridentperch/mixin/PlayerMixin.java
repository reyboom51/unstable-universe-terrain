package dev.tridentperch.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.tridentperch.Perch;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
abstract class PlayerMixin {
	/** Sneaking keeps you on the shaft, like on the edge of a block. */
	@ModifyReturnValue(method = "canFallAtLeast", at = @At("RETURN"))
	private boolean tridentperch$sneakOnTridents(boolean canFall, double dx, double dz, double drop) {
		return canFall && !Perch.hasShaftBelow((Player) (Object) this, dx, dz, drop);
	}
}
