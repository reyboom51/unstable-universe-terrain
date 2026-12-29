package dev.lumoth.mixin;

import dev.lumoth.Sky;
import net.minecraft.client.renderer.CloudRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(CloudRenderer.class)
public class CloudRendererMixin {
	@ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int lumoth$darkClouds(int color) {
		return Sky.active() ? color & 0xFF000000 | 0x3A2A3E : color;
	}
}
