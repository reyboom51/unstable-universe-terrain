package dev.lumoth;

import java.util.Locale;
import java.util.Properties;

/** One movable block of the HUD. Positions are fractions of the free space, so they survive window resizes. */
public enum HudPart {
	FPS("FPS", 0, 0), PING("Ping", 0, .075f), POSITION("Position", 0, .15f), CPS("Clicks per second", 0, .225f),
	KEYS("Keystrokes", 0, .62f), ARMOR("Armor", 1, .55f), POTIONS("Potion timers", 1, .22f);

	public final String label;
	public final float defaultX, defaultY;
	public float x, y;
	public boolean on = true;

	HudPart(String label, float x, float y) {
		this.label = label;
		this.x = defaultX = x;
		this.y = defaultY = y;
	}

	private String key() {
		return "hud." + name().toLowerCase(Locale.ROOT);
	}

	public void reset() {
		x = defaultX;
		y = defaultY;
	}

	void load(Properties p, boolean fallback) {
		reset();
		on = fallback;
		String[] v = p.getProperty(key(), "").split(",");
		if (v.length != 3) return;
		try {
			float px = Float.parseFloat(v[1].trim()), py = Float.parseFloat(v[2].trim());
			if (!Float.isFinite(px) || !Float.isFinite(py)) return;
			on = v[0].trim().equals("on");
			x = Math.clamp(px, 0f, 1f);
			y = Math.clamp(py, 0f, 1f);
		} catch (NumberFormatException e) {
			Lumoth.LOG.warn("Ignoring a broken HUD position for {}", label);
		}
	}

	void save(Properties p) {
		p.setProperty(key(), (on ? "on" : "off") + "," + x + "," + y);
	}
}
