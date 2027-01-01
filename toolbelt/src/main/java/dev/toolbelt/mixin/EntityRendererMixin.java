package dev.toolbelt.mixin;

import dev.toolbelt.Highlighter;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
	/** Uses the game's own glowing outline, which already shows through walls. */
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void toolbelt$outline(Entity entity, EntityRenderState state, float partialTick, CallbackInfo ci) {
		if (Highlighter.isOutlined(entity)) state.outlineColor = Highlighter.outline(entity);
	}
}
