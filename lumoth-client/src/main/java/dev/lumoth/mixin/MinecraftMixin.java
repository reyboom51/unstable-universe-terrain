package dev.lumoth.mixin;

import dev.lumoth.LumothTitleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Minecraft.class)
public class MinecraftMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen lumoth$replaceTitle(Screen screen) {
		return LumothTitleScreen.replace((Minecraft) (Object) this, screen);
	}
}
