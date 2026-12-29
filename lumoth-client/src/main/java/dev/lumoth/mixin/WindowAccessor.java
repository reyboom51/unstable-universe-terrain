package dev.lumoth.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface WindowAccessor {
	@Accessor("leftPos")
	int lumoth$left();

	@Accessor("topPos")
	int lumoth$top();

	@Accessor("imageWidth")
	int lumoth$width();

	@Accessor("imageHeight")
	int lumoth$height();
}
