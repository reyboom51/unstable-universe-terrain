package dev.keymacro;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Saved in config/keymacro.json. Keys use Minecraft key names, e.g. key.keyboard.x, key.keyboard.2, key.mouse.left. */
public final class KeyMacroConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("keymacro.json");

	public String firstKey = "key.keyboard.x";
	public String secondKey = "key.keyboard.2";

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
		if (INSTANCE.firstKey == null) INSTANCE.firstKey = "key.keyboard.x";
		if (INSTANCE.secondKey == null) INSTANCE.secondKey = "key.keyboard.2";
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
