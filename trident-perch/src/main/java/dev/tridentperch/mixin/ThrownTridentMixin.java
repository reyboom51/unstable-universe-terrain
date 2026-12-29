package dev.tridentperch.mixin;

import dev.tridentperch.Perch;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ThrownTrident.class)
abstract class ThrownTridentMixin extends AbstractArrow {
	private ThrownTridentMixin(EntityType<? extends AbstractArrow> type, Level level) {
		super(type, level);
	}

	/** Vanilla collects a trident as soon as you come near it. A stuck one now waits until you sneak beside it. */
	@Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
	private void tridentperch$sneakToPickUp(Player player, CallbackInfo ci) {
		if (isInGround() && !isNoPhysics() && (!player.isShiftKeyDown() || Perch.isStandingOn(player, (ThrownTrident) (Object) this))) ci.cancel();
	}

	/** Vanilla removes a stuck trident after a minute. Ones thrown by players now stay; ones from drowned still go. */
	@Inject(method = "tickDespawn", at = @At("HEAD"), cancellable = true)
	private void tridentperch$stay(CallbackInfo ci) {
		if (pickup != Pickup.DISALLOWED) ci.cancel();
	}
}
