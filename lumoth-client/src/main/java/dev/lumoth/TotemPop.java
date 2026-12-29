package dev.lumoth;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Util;

/** A short crimson flash and a burst of embers when the player's own totem saves them. */
public final class TotemPop {
	private static long popped = Long.MIN_VALUE / 2;

	private TotemPop() {}

	public static void start() {
		if (Config.totem) popped = Util.getMillis();
	}

	public static void render(GuiGraphics g) {
		float t = (Util.getMillis() - popped) / 1000f;
		if (t < 0 || t > 1.6f || !Config.totem) return;
		int w = g.guiWidth(), h = g.guiHeight();
		float flash = Math.max(0, 1 - t / .55f), edge = Math.max(0, 1 - t / 1.3f);
		g.fill(0, 0, w, h, Art.alpha(0xB3142E, flash * flash * .42f));
		int depth = h / 4;
		for (int i = 0; i < 12; i++) {
			int a = depth * i / 12, b = depth * (i + 1) / 12, c = Art.alpha(0xD0203F, edge * edge * .55f * (1 - i / 12f));
			g.fill(0, a, w, b, c);
			g.fill(0, h - b, w, h - a, c);
			g.fill(a, 0, b, h, c);
			g.fill(w - b, 0, w - a, h, c);
		}
		for (int i = 0; i < 90; i++) {
			float r1 = i * .6180339f % 1, r2 = i * .7548777f % 1, life = .7f + r2 * .9f;
			if (t > life) continue;
			double angle = r1 * Math.PI * 2;
			float far = (.12f + .5f * r2) * h * (1 - (float) Math.exp(-3.2 * t));
			int x = Math.round(w / 2f + (float) Math.cos(angle) * far * 1.35f), y = Math.round(h / 2f + (float) Math.sin(angle) * far + 46 * t * t);
			int size = i % 5 == 0 ? 3 : i % 2 == 0 ? 2 : 1, color = i % 4 == 0 ? 0xF1ECF6 : i % 4 == 1 ? 0xFF8A5C : 0xE0304F;
			float a = 1 - t / life;
			g.fill(x - 1, y - 1, x + size + 1, y + size + 1, Art.alpha(color, a * .25f));
			g.fill(x, y, x + size, y + size, Art.alpha(color, a));
		}
	}
}
