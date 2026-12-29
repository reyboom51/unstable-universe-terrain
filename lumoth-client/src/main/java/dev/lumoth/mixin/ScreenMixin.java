package dev.lumoth.mixin;

import dev.lumoth.Art;
import dev.lumoth.Motion;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class ScreenMixin {
	@Unique
	private boolean lumoth$moved;

	@Inject(method = "renderBackground", at = @At("RETURN"))
	private void lumoth$menuPicture(GuiGraphics g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		Art.menu(g, (Screen) (Object) this);
		if ((Object) this instanceof AbstractContainerScreen<?>) {
			WindowAccessor w = (WindowAccessor) this;
			lumoth$slide(g);
			Art.window(g, w.lumoth$left(), w.lumoth$top(), w.lumoth$width(), w.lumoth$height());
		} else {
			lumoth$slide(g);
		}
	}

	/** Everything after the background glides up a little while the screen opens. */
	@Unique
	private void lumoth$slide(GuiGraphics g) {
		float t = Motion.screen();
		if (t >= 1 || lumoth$moved) return;
		lumoth$moved = true;
		g.pose().pushMatrix();
		g.pose().translate(0, (1 - t) * 12);
	}

	@Inject(method = "renderWithTooltipAndSubtitles", at = @At("RETURN"))
	private void lumoth$finish(GuiGraphics g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (lumoth$moved) {
			g.pose().popMatrix();
			lumoth$moved = false;
		}
		Screen self = (Screen) (Object) this;
		float t = Motion.screen();
		if (t < 1 && !(self instanceof AbstractContainerScreen<?>) && !(self instanceof ChatScreen)) g.fill(0, 0, self.width, self.height, Art.alpha(0x05040A, (1 - t) * .75f));
	}
}
