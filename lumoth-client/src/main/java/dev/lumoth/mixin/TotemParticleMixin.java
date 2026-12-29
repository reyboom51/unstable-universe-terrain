package dev.lumoth.mixin;

import dev.lumoth.Config;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.TotemParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Crimson and silver sparks instead of green and yellow. */
@Mixin(TotemParticle.class)
public class TotemParticleMixin {
	@Inject(method = "<init>", at = @At("RETURN"))
	private void lumoth$color(CallbackInfo ci) {
		if (!Config.totem) return;
		float r = (float) Math.random();
		SingleQuadParticle self = (SingleQuadParticle) (Object) this;
		if (r < .25f) self.setColor(.92f, .9f, .97f);
		else self.setColor(.7f + r * .3f, .06f + r * .14f, .16f + r * .12f);
	}
}
