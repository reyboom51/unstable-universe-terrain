package dev.lumoth.mixin;

import dev.lumoth.Art;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class ScreenMixin {
	@Inject(method = "renderBackground", at = @At("RETURN"))
	private void lumoth$menuPicture(GuiGraphics g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		Art.menu(g, (Screen) (Object) this);
	}
}
