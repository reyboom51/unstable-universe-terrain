package dev.lumoth.mixin;

import dev.lumoth.Sky;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.multiplayer.ClientLevel;

/** Distant land fades into the custom sky's horizon instead of pale blue. */
@Mixin(FogRenderer.class)
public class FogRendererMixin {
	@Inject(method = "computeFogColor", at = @At("RETURN"))
	private void lumoth$horizon(Camera camera, float partial, ClientLevel level, int distance, float darken, CallbackInfoReturnable<Vector4f> cir) {
		if (Sky.active() && camera.getFluidInCamera() == FogType.NONE) {
			Vector4f c = cir.getReturnValue();
			// Blindness and darkness make the fog black; leave that alone.
			if (c.x + c.y + c.z > .02f) c.set(.33f, .125f, .23f, c.w);
		}
	}
}
