package dev.lumoth.mixin;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Inject;
import dev.lumoth.HudPart;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import dev.lumoth.Motion;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The hotbar selection glides between slots. Only the picture moves; the held item still changes at once. */
@Mixin(Gui.class)
public class GuiMixin {
	@ModifyArg(method = "renderItemHotbar", index = 2, at = @At(value = "INVOKE", ordinal = 1,
			target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private int lumoth$glide(int x) {
		return Motion.hotbar(x);
	}

	/** The potion timers replace the plain icons in the corner. */
	@Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
	private void lumoth$effects(GuiGraphics g, DeltaTracker tick, CallbackInfo ci) {
		if (HudPart.POTIONS.on) ci.cancel();
	}
}
