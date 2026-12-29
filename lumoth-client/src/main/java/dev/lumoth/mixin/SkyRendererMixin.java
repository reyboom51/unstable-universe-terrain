package dev.lumoth.mixin;

import dev.lumoth.Sky;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public class SkyRendererMixin {
	@Inject(method = "renderSkyDisc", at = @At("HEAD"), cancellable = true)
	private void lumoth$sky(CallbackInfo ci) {
		if (Sky.active() && Sky.render()) ci.cancel();
	}

	@Inject(method = {"renderSunMoonAndStars", "renderSunriseAndSunset", "renderDarkDisc"}, at = @At("HEAD"), cancellable = true)
	private void lumoth$hideNormalSky(CallbackInfo ci) {
		if (Sky.active()) ci.cancel();
	}
}
