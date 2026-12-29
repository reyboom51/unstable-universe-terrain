package dev.lumoth.mixin;

import dev.lumoth.TotemPop;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@Inject(method = "displayItemActivation", at = @At("HEAD"))
	private void lumoth$pop(ItemStack stack, CallbackInfo ci) {
		if (stack.is(Items.TOTEM_OF_UNDYING)) TotemPop.start();
	}
}
