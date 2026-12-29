package dev.lumoth;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;

import java.util.function.Supplier;

public class LumothButton extends AbstractButton {
	private final Supplier<String> label;
	private final Runnable action;
	private float glow;
	private long drawn, born;
	private int delay;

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

	/** Slides in from the left when the screen appears. */
	public LumothButton enter(long since, int delay) {
		born = since;
		this.delay = delay;
		return this;
	}

	@Override
	protected void renderContents(GuiGraphics g, int mouseX, int mouseY, float delta) {
		long now = Util.getMillis();
		glow = Motion.follow(glow, isHoveredOrFocused() && active ? 1 : 0, Math.min(100, now - drawn), .16f);
		drawn = now;
		float in = born == 0 ? 1 : Motion.ease(born, delay, 380);
		if (in < .02f) return;
		int x = getX(), y = getY(), r = x + width, b = y + height, main = Config.theme.main, base = Config.night() ? 0x100D14 : 0x0A2027;
		g.pose().pushMatrix();
		g.pose().translate((in - 1) * 36 + (width > 90 ? glow * 3 : 0), 0);
		if (glow > .02f) {
			frame(g, x - 1, y - 1, r + 1, b + 1, Art.alpha(main, glow * .3f * in));
			frame(g, x - 2, y - 2, r + 2, b + 2, Art.alpha(main, glow * .12f * in));
		}
		g.fill(x + 1, y + 1, r - 1, b - 1, Art.alpha(base, .87f * in));
		g.fill(x + 1, y + 1, x + 1 + (int) ((width - 2) * glow), b - 1, Art.alpha(Config.theme.second, glow * .22f * in));
		frame(g, x, y, r, b, Art.alpha(Config.theme.second, .4f * (1 - glow) * in));
		frame(g, x, y, r, b, Art.alpha(main, glow * in));
		int bar = Math.round((height - 6) / 2f * glow);
		if (bar > 0) g.fill(x + 3, y + height / 2 - bar, x + 5, y + height / 2 + bar, Art.alpha(main, in));
		int text = !active ? 0xFF6F8587 : ARGB.srgbLerp(glow, 0xFFF1ECF6, main);
		g.drawCenteredString(Minecraft.getInstance().font, getMessage(), x + width / 2, y + (height - 8) / 2, Art.alpha(text, in));
		g.pose().popMatrix();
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
