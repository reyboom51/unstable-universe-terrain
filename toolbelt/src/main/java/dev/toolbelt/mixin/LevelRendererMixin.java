package dev.toolbelt.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.toolbelt.Highlighter;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
	/**
	 * The game skips entities in places it has not drawn yet, such as sealed caves. Optional (require = 0): if another
	 * mod replaces this code, those entities get a box instead of an outline.
	 */
	@ModifyExpressionValue(method = "extractVisibleEntities", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/LevelRenderer;isSectionCompiledAndVisible(Lnet/minecraft/core/BlockPos;)Z"))
	private boolean toolbelt$drawInHiddenPlaces(boolean visible, @Local Entity entity) {
		return visible || Highlighter.isOutlined(entity);
	}
}
