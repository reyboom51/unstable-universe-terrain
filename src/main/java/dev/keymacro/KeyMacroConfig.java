package dev.keymacro;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Saved in config/keymacro.json.
 * A step is one of: "slot:1" .. "slot:9" (select that hotbar slot), "attack" (left click),
 * "use" (right click), or a Minecraft key name like "key.keyboard.q" (does whatever that key is bound to).
 */
public final class KeyMacroConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("keymacro.json");
	public static final int MAX_STEPS = 8;
	public static final int MAX_DELAY = 10;
	private static final int CURRENT_VERSION = 2;

	public int configVersion = CURRENT_VERSION;
	/** Ticks to wait between steps (20 ticks = 1 second). 0 = all steps in the same tick. */
	public int delayTicks = 1;
	public List<String> steps = defaultSteps();
	/** Auto lunge: spear hotbar slot 1-9, or 0 = find the best Lunge spear automatically. */
	public int lungeSpearSlot = 0;
	/** Auto lunge: carrier hotbar slot 1-9, or 0 = whatever you're holding. */
	public int lungeCarrierSlot = 0;

	public static KeyMacroConfig INSTANCE = new KeyMacroConfig();

	public static List<String> defaultSteps() {
		return new ArrayList<>(List.of("slot:9", "attack", "slot:2"));
	}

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
		if (INSTANCE.configVersion < CURRENT_VERSION || INSTANCE.steps == null || INSTANCE.steps.isEmpty()) {
			// Older versions pressed keys only; start fresh with the slot-based default.
			INSTANCE.steps = defaultSteps();
			INSTANCE.delayTicks = 1;
			INSTANCE.configVersion = CURRENT_VERSION;
		}
		INSTANCE.steps = new ArrayList<>(INSTANCE.steps);
		INSTANCE.steps.removeIf(Objects::isNull);
		while (INSTANCE.steps.size() > MAX_STEPS) INSTANCE.steps.remove(INSTANCE.steps.size() - 1);
		INSTANCE.lungeSpearSlot = Math.max(0, Math.min(9, INSTANCE.lungeSpearSlot));
		INSTANCE.lungeCarrierSlot = Math.max(0, Math.min(9, INSTANCE.lungeCarrierSlot));
		INSTANCE.delayTicks = Math.max(0, Math.min(MAX_DELAY, INSTANCE.delayTicks));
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

	/** Hotbar index 0-8 for a "slot:N" step, or -1. */
	public static int slotOf(String step) {
		if (step != null && step.startsWith("slot:")) {
			try {
				int n = Integer.parseInt(step.substring(5).trim());
				if (n >= 1 && n <= 9) return n - 1;
			} catch (NumberFormatException ignored) {
			}
		}
		return -1;
	}

	public static InputConstants.Key key(String name) {
		try {
			return InputConstants.getKey(name);
		} catch (Exception e) {
			return InputConstants.UNKNOWN;
		}
	}

	public static Component describe(String step) {
		int slot = slotOf(step);
		if (slot >= 0) return Component.translatable("keymacro.step.slot", slot + 1);
		if ("attack".equals(step)) return Component.translatable("keymacro.step.attack");
		if ("use".equals(step)) return Component.translatable("keymacro.step.use");
		return Component.translatable("keymacro.step.key", key(step).getDisplayName());
	}
}
