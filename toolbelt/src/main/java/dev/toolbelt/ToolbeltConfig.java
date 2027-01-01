package dev.toolbelt;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Mth;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Saved in config/toolbelt.json. */
public final class ToolbeltConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("toolbelt.json");

	public static ToolbeltConfig INSTANCE = new ToolbeltConfig();

	public HighlighterSettings highlighter = new HighlighterSettings();

	public static final class HighlighterSettings {
		public boolean enabled = false;
		/** 0 to 359. */
		public int hue = 168;
		/** 0 to 100. */
		public int saturation = 55;
		/** 0 to 100. */
		public int brightness = 100;
		/** Colors drift softly from the chosen hue towards a neighboring one. */
		public boolean aurora = true;
		/** Shows how many are loaded and where the nearest one is. */
		public boolean counter = true;
		/** Also highlights mannequins, which look like players but are their own entity type. */
		public boolean mannequins = true;
		/** The nearest ones get a glowing outline. The rest get a cheaper box, so big crowds stay playable. */
		public int maxOutlines = 300;

		public void resetColor() {
			HighlighterSettings d = new HighlighterSettings();
			hue = d.hue;
			saturation = d.saturation;
			brightness = d.brightness;
			aurora = d.aurora;
		}
	}

	public static void load() {
		ToolbeltConfig c = null;
		if (Files.exists(FILE)) {
			try (Reader r = Files.newBufferedReader(FILE)) {
				c = GSON.fromJson(r, ToolbeltConfig.class);
			} catch (Exception e) {
				Toolbelt.LOGGER.warn("Could not read {}, using defaults", FILE, e);
			}
		}
		if (c == null) c = new ToolbeltConfig();
		if (c.highlighter == null) c.highlighter = new HighlighterSettings();
		HighlighterSettings h = c.highlighter;
		h.hue = Mth.clamp(h.hue, 0, 359);
		h.saturation = Mth.clamp(h.saturation, 0, 100);
		h.brightness = Mth.clamp(h.brightness, 0, 100);
		h.maxOutlines = Mth.clamp(h.maxOutlines, 0, 5000);
		INSTANCE = c;
	}

	public static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			try (Writer w = Files.newBufferedWriter(FILE)) {
				GSON.toJson(INSTANCE, w);
			}
		} catch (Exception e) {
			Toolbelt.LOGGER.warn("Could not save {}", FILE, e);
		}
	}
}
