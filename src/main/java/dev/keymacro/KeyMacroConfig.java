package dev.keymacro;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Saved in config/keymacro.json. Keys use Minecraft key names, e.g. key.keyboard.x, key.keyboard.2, key.mouse.left. */
public final class KeyMacroConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("keymacro.json");

	public static final int MAX_STEPS = 8;

	/** Keys pressed in order, all in one tick. Default = attribute swap: X, attack (left click), 2. */
	public List<String> steps = defaultSteps();

	/** Old 1.0.0 settings, only read to migrate. */
	public String firstKey;
	public String secondKey;

	public static List<String> defaultSteps() {
		return new ArrayList<>(List.of("key.keyboard.x", "key.mouse.left", "key.keyboard.2"));
	}

	public static KeyMacroConfig INSTANCE = new KeyMacroConfig();

	public static void load() {
		try {
			if (Files.exists(FILE)) {
				try (Reader r = Files.newBufferedReader(FILE)) {
					KeyMacroConfig c = GSON.fromJson(r, KeyMacroConfig.class);
					if (c != null) INSTANCE = c;
				}
			}
		} catch (Exception e) {
			KeyMacroClient.LOGGER.warn("Could not read {}, using defaults", FILE, e);
		}
		if (INSTANCE.steps == null) {
			// Migrate a 1.0.0 config: first key, attack, second key.
			if (INSTANCE.firstKey != null && INSTANCE.secondKey != null) {
				INSTANCE.steps = new ArrayList<>(List.of(INSTANCE.firstKey, "key.mouse.left", INSTANCE.secondKey));
			} else {
				INSTANCE.steps = defaultSteps();
			}
		}
		INSTANCE.steps = new ArrayList<>(INSTANCE.steps);
		INSTANCE.steps.removeIf(java.util.Objects::isNull);
		while (INSTANCE.steps.size() > MAX_STEPS) INSTANCE.steps.remove(INSTANCE.steps.size() - 1);
		INSTANCE.firstKey = null;
		INSTANCE.secondKey = null;
		save();
	}

	public static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			try (Writer w = Files.newBufferedWriter(FILE)) {
				GSON.toJson(INSTANCE, w);
			}
		} catch (Exception e) {
			KeyMacroClient.LOGGER.warn("Could not save {}", FILE, e);
		}
	}

	public static InputConstants.Key key(String name) {
		try {
			return InputConstants.getKey(name);
		} catch (Exception e) {
			return InputConstants.UNKNOWN;
		}
	}
}
