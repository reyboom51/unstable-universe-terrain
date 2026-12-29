package dev.unstable.universe;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Per-world options, kept in unstableuniverse.json inside the world folder.
 * A new world copies its starting values from config/unstableuniverse.json.
 */
public final class Settings {
	private Settings() {}

	private static final Logger LOG = LoggerFactory.getLogger("unstableuniverse");
	private static final String FILE = "unstableuniverse.json";

	public enum Option {
		FAR_LANDS("far_lands", 1, true, "Far Lands past 12,550,821 east and south"),
		SPOKELANDS("spokelands", 1, true, "Spokelands past 12,550,821 north and west"),
		GREAT_SEA("great_sea", 1, true, "The ocean ring at 300,000"),
		MIST("mist", 1, true, "The frozen ring at 1,000,000"),
		AMPLIFIED("amplified", 1, true, "Stretched land from 62,000 to 300,000"),
		LANDMARKS("landmarks", 1, true, "The seven big builds with loot"),
		UNDERWORLD_TOWERS("underworld_towers", 1, true, "Guarded towers in the Underworld"),
		NO_VILLAGERS("no_villagers", 0, true, "No villagers in new villages, except in the Far Lands"),
		RARE_NETHERITE("rare_netherite", 0, true, "No ancient debris this close to the middle of the Nether", 0, 1000, 5000, 10000, 50000),
		RARE_ELYTRA("rare_elytra", 0, true, "No End ship elytra this close to the middle of the End", 0, 5000, 10000, 50000, 100000),
		SKY_TRAVEL("sky_travel", 1, false, "Fly above y 500 to reach the Sky"),
		UNDERWORLD_TRAVEL("underworld_travel", 1, false, "Fall through the Nether floor to the Underworld"),
		GHAST_BOOST("ghast_boost", 0, false, "Happy ghasts with a Speed effect fly much faster"),
		DEATH_ROAR("death_roar", 0, false, "Everyone hears a roar when a player dies"),
		CHAT_RADIUS("chat_radius", 0, false, "Chat only reaches players this many blocks away (0 = everyone)", 0, 64, 128, 256, 512);

		public final String key;
		public final int def;
		/** Terrain options only change chunks that have not been generated yet. */
		public final boolean terrain;
		public final String help;
		public final int[] values;

		Option(String key, int def, boolean terrain, String help, int... values) {
			this.key = key;
			this.def = def;
			this.terrain = terrain;
			this.help = help;
			this.values = values.length == 0 ? new int[] {0, 1} : values;
		}

		public boolean isSwitch() {
			return values.length == 2;
		}

		public String show(int value) {
			return isSwitch() ? (value == 1 ? "on" : "off") : value == 0 ? "off" : value + " blocks";
		}

		public static Option byKey(String key) {
			return Arrays.stream(values()).filter(o -> o.key.equals(key)).findFirst().orElse(null);
		}
	}

	/** Replaced as a whole on every change, because world generation threads read it. */
	private static volatile int[] current = defaults();
	private static Path worldFile;

	private static int[] defaults() {
		return Arrays.stream(Option.values()).mapToInt(o -> o.def).toArray();
	}

	public static int get(Option option) {
		return current[option.ordinal()];
	}

	public static boolean on(Option option) {
		return get(option) != 0;
	}

	public static void set(Option option, int value) {
		int[] next = current.clone();
		next[option.ordinal()] = value;
		current = next;
		if (worldFile != null) write(worldFile, next);
	}

	/** The value a click in the menu moves to. */
	public static int next(Option option) {
		int now = get(option);
		for (int v : option.values) if (v > now) return v;
		return option.values[0];
	}

	/** Called before the world's dimensions exist, so generation always sees this world's options. */
	static void load(MinecraftServer server) {
		Path defaultsFile = FabricLoader.getInstance().getConfigDir().resolve(FILE);
		int[] base = read(defaultsFile, defaults());
		if (!Files.exists(defaultsFile)) write(defaultsFile, base);
		worldFile = server.getWorldPath(LevelResource.ROOT).resolve(FILE);
		current = read(worldFile, base);
		if (!Files.exists(worldFile)) write(worldFile, current);
	}

	static void unload() {
		worldFile = null;
		current = defaults();
	}

	private static int[] read(Path file, int[] fallback) {
		int[] out = fallback.clone();
		if (!Files.exists(file)) return out;
		try {
			JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
			for (Option o : Option.values()) {
				if (!json.has(o.key)) continue;
				int v = json.get(o.key).getAsInt();
				if (o.isSwitch() ? v == 0 || v == 1 : v >= 0) out[o.ordinal()] = v;
				else LOG.warn("Ignoring {} = {} in {}", o.key, v, file);
			}
		} catch (IOException | RuntimeException e) {
			LOG.error("Could not read {}; using the default options", file, e);
			return fallback.clone();
		}
		return out;
	}

	private static void write(Path file, int[] values) {
		JsonObject json = new JsonObject();
		for (Option o : Option.values()) json.addProperty(o.key, values[o.ordinal()]);
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(json));
		} catch (IOException e) {
			LOG.error("Could not save {}", file, e);
		}
	}
}
