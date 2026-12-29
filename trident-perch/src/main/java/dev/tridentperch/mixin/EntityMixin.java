package dev.tridentperch.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.tridentperch.Perch;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
abstract class EntityMixin {
	@ModifyReturnValue(method = "collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"))
	private Vec3 tridentperch$standOnTridents(Vec3 allowed, Vec3 wanted) {
		return (Object) this instanceof Player player ? Perch.collide(player, wanted, allowed) : allowed;
	}
}
