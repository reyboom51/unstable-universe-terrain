package dev.lumoth;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

public class LumothButton extends AbstractButton {
	private final Supplier<String> label;
	private final Runnable action;
	private float glow;

	public LumothButton(int x, int y, int w, int h, Supplier<String> label, Runnable action) {
		super(x, y, w, h, Component.literal(label.get()));
		this.label = label;
		this.action = action;
	}

	public LumothButton(int x, int y, int w, int h, String label, Runnable action) {
		this(x, y, w, h, () -> label, action);
	}

	/** Other mods that shuffle the vanilla title buttons around must not move these. */
	@Override
	public void setY(int y) {}

	@Override
	public void onPress(InputWithModifiers input) {
		action.run();
		setMessage(Component.literal(label.get()));
	}

	@Override
	protected void renderContents(GuiGraphics g, int mouseX, int mouseY, float delta) {
		glow += ((isHoveredOrFocused() && active ? 1 : 0) - glow) * Math.min(1, delta * .5f);
		int x = getX(), y = getY(), r = x + width, b = y + height, main = Config.theme.main;
		if (glow > .02f) frame(g, x - 1, y - 1, r + 1, b + 1, Art.alpha(main, glow * .3f));
		g.fill(x + 1, y + 1, r - 1, b - 1, Config.night() ? 0xE0100D14 : 0xD90A2027);
		g.fill(x + 1, y + 1, r - 1, b - 1, Art.alpha(main, glow * .14f));
		frame(g, x, y, r, b, Art.alpha(Config.theme.second, .4f * (1 - glow)));
		frame(g, x, y, r, b, Art.alpha(main, glow));
		var font = Minecraft.getInstance().font;
		g.drawCenteredString(font, getMessage(), x + width / 2, y + (height - 8) / 2, !active ? 0xFF6F8587 : glow > .5f ? main : 0xFFE9FFF8);
	}

	private static void frame(GuiGraphics g, int x, int y, int r, int b, int color) {
		g.fill(x + 1, y, r - 1, y + 1, color);
		g.fill(x + 1, b - 1, r - 1, b, color);
		g.fill(x, y + 1, x + 1, b - 1, color);
		g.fill(r - 1, y + 1, r, b - 1, color);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput out) {
		defaultButtonNarrationText(out);
	}
}
