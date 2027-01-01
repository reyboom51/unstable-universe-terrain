package dev.toolbelt.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** Shared colors and shapes. */
public final class Ui {
	public static final int PANEL = 0xF0141824, CARD = 0xFF1D2333, CARD_HOVER = 0xFF262E43, TRACK = 0xFF38425C;
	public static final int TEXT = 0xFFF2F4FA, MUTED = 0xFF98A2BA;

	private Ui() {}

	/** Hue in degrees (any value), saturation and brightness 0 to 100. Opaque. */
	public static int hsb(float hue, int saturation, int brightness) {
		float h = Mth.positiveModulo(hue, 360) / 360;
		return 0xFF000000 | Mth.hsvToRgb(Math.min(h, 0.9999f), saturation / 100f, brightness / 100f);
	}

	/** Filled rectangle with rounded corners. */
	public static void round(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int inset = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
			g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
			g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
		}
		g.fill(x, y + r, x + w, y + h - r, color);
	}

	public static int mix(int a, int b, float t) {
		int out = 0;
		for (int shift = 0; shift < 32; shift += 8) {
			int from = a >>> shift & 255, to = b >>> shift & 255;
			out |= Math.round(from + (to - from) * t) << shift;
		}
		return out;
	}
}
