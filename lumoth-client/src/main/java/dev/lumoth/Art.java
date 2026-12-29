package dev.lumoth;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;

/** Drawing shared by the title and settings screens. */
public final class Art {
	private static final Identifier BACKGROUND = id("background"), MOTH = id("moth"), MOTH_BLINK = id("moth_blink"), BADGE = id("badge"), RING = id("ring");

	private Art() {}

	private static Identifier id(String name) {
		return Identifier.fromNamespaceAndPath("lumoth", "textures/" + name + ".png");
	}

	public static int alpha(int color, float a) {
		return (int) (Math.clamp(a, 0f, 1f) * 255) << 24 | color & 0xFFFFFF;
	}

	/** Draws a whole texture, w by h logical units, centred on x, y. */
	private static void image(GuiGraphics g, Identifier id, float cx, float cy, float w, float h, float a) {
		if (a <= 0.004f) return;
		var pose = g.pose();
		pose.pushMatrix();
		pose.translate(cx - w / 2, cy - h / 2);
		pose.scale(w / 256f, h / 256f);
		g.blit(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0f, 0f, 256, 256, 256, 256, alpha(0xFFFFFF, a));
		pose.popMatrix();
	}

	public static void scene(GuiGraphics g, int w, int h, int mouseX, int mouseY, boolean showPicture) {
		float time = Util.getMillis() / 1000f;
		float px = (mouseX / (float) w - .5f), py = (mouseY / (float) h - .5f);
		Pictures.Picture own = Pictures.background;
		float iw = own == null ? 1920 : own.width(), ih = own == null ? 1080 : own.height();
		float s = Math.max(w / iw, h / ih) * 1.03f;
		image(g, own == null ? BACKGROUND : own.id(), w / 2f - px * w * .012f, h / 2f - py * h * .012f, iw * s, ih * s, 1);
		if (own != null) g.fill(0, 0, w, h, 0x59040C11);
		if (showPicture && w > 300) {
			float bob = (float) Math.sin(time * 1.3) * h * .008f, x = w * .735f + px * w * .012f, boxW = w * .47f, boxH = h * .88f;
			if (Config.pictures && !Pictures.list.isEmpty()) {
				int n = Pictures.list.size();
				float t = time / Config.seconds, in = n == 1 ? 1 : Math.min(1, (t % 1) * Config.seconds / .8f);
				int now = (int) (t % n);
				if (in < 1) picture(g, Pictures.list.get((now + n - 1) % n), x, h * .54f + bob, boxW, boxH, 1 - in);
				picture(g, Pictures.list.get(now), x, h * .54f + bob, boxW, boxH, in);
			} else {
				float m = Math.min(boxW / 1000, h * .82f / 1100);
				image(g, time % 5 < .16 ? MOTH_BLINK : MOTH, x, h * .53f + bob, 1000 * m, 1100 * m, 1);
			}
		}
		if (Config.particles) motes(g, w, h, time);
	}

	private static void picture(GuiGraphics g, Pictures.Picture p, float x, float y, float boxW, float boxH, float a) {
		float s = Math.min(boxW / p.width(), boxH / p.height());
		image(g, p.id(), x, y, p.width() * s, p.height() * s, a);
	}

	private static void motes(GuiGraphics g, int w, int h, float time) {
		for (int i = 0; i < 46; i++) {
			float a = (i * .6180339f) % 1, b = (i * .7548777f) % 1, speed = 3 + b * 7;
			float x = a * w + (float) Math.sin(time * (.3 + b * .5) + i) * 9, y = h + 6 - (b * h + time * speed) % (h + 12);
			float glow = .35f + .35f * (float) Math.sin(time * (1 + a) + i * 2);
			int color = i % 3 == 0 ? Config.theme.second : Config.theme.main, xi = (int) x, yi = (int) y, size = i % 4 == 0 ? 2 : 1;
			g.fill(xi - 1, yi - 1, xi + size + 1, yi + size + 1, alpha(color, glow * .25f));
			g.fill(xi, yi, xi + size, yi + size, alpha(color, glow + .25f));
		}
	}

	public static void badge(GuiGraphics g, float cx, float cy, float size) {
		if (Pictures.badge != null) {
			image(g, Pictures.badge.id(), cx, cy, size * .88f, size * .88f, 1);
			image(g, RING, cx, cy, size, size, 1);
		} else {
			image(g, BADGE, cx, cy, size, size, 1);
		}
	}

	/** Big text that fades from the main colour to the second one. Returns its width. */
	public static float logo(GuiGraphics g, String text, float x, float y, float scale) {
		Font font = Minecraft.getInstance().font;
		var pose = g.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		pose.scale(scale, scale);
		int total = Math.max(1, font.width(text)), at = 0;
		for (int cp : text.codePoints().toArray()) {
			String c = Character.toString(cp);
			g.drawString(font, c, at, 0, ARGB.srgbLerp(at / (float) total, Config.theme.main, Config.theme.second), true);
			at += font.width(c);
		}
		pose.popMatrix();
		return total * scale;
	}
}
