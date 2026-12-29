package dev.lumoth;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Util;

/** Timing for the interface animations. Everything is time based, so it looks the same at any frame rate. */
public final class Motion {
	private static long screenOpened;
	private static Screen last;
	private static float hotbar = Float.NaN;
	private static long hotbarTime;

	private Motion() {}

	/** 0 at the start, 1 when finished, fast first and slow at the end. */
	public static float ease(long since, int delay, int duration) {
		if (!Config.animations) return 1;
		float t = Math.clamp((Util.getMillis() - since - delay) / (float) duration, 0f, 1f);
		return 1 - (1 - t) * (1 - t) * (1 - t);
	}

	/** Moves a value toward its target; seconds is how long most of the way takes. */
	public static float follow(float value, float target, long millis, float seconds) {
		return Config.animations ? target + (value - target) * (float) Math.exp(-millis / 1000f * 3 / seconds) : target;
	}

	public static void opened(Screen screen) {
		if (screen == null || screen == last) return;
		last = screen;
		screenOpened = Util.getMillis();
	}

	public static void closed() {
		last = null;
	}

	public static float screen() {
		return ease(screenOpened, 0, 180);
	}

	public static int hotbar(int target) {
		long now = Util.getMillis();
		if (Float.isNaN(hotbar) || Math.abs(hotbar - target) > 170 || now - hotbarTime > 500) hotbar = target;
		hotbar = follow(hotbar, target, now - hotbarTime, .12f);
		hotbarTime = now;
		return Math.round(hotbar);
	}
}
