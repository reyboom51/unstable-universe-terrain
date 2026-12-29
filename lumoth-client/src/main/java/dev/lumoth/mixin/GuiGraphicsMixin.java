package dev.lumoth.mixin;

import dev.lumoth.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Window titles are dark grey, which can't be read on dark windows. */
@Mixin(GuiGraphics.class)
public class GuiGraphicsMixin {
	@ModifyVariable(method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V", at = @At("HEAD"), argsOnly = true, ordinal = 2)
	private int lumoth$readableTitle(int color) {
		return color == 0xFF404040 && Config.darkWindows && Minecraft.getInstance().screen instanceof AbstractContainerScreen ? 0xFFD9D2E6 : color;
	}
}
