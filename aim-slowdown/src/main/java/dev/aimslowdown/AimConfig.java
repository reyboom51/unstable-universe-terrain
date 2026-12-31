package dev.aimslowdown;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;

/** Saved in config/aimslowdown.json. */
public final class AimConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("aimslowdown.json");
	public static final int MAX_SLOWDOWN = 90;
	public static final int MIN_RANGE = 3, MAX_RANGE = 64;
	/** Things nobody aims at, so they start switched off. They can still be switched on. */
	private static final Set<String> OFF_AT_FIRST = Set.of("item", "experience_orb", "marker", "text_display", "item_display",
			"block_display", "area_effect_cloud", "lightning_bolt", "arrow", "spectral_arrow", "trident", "snowball", "egg",
			"ender_pearl", "experience_bottle", "splash_potion", "lingering_potion", "eye_of_ender", "firework_rocket",
			"fishing_bobber", "falling_block", "llama_spit", "evoker_fangs", "ominous_item_spawner", "wind_charge",
			"painting", "item_frame", "glow_item_frame", "leash_knot");

	public static AimConfig INSTANCE = new AimConfig();

	public boolean enabled = true;
	/** How much slower the mouse gets, in percent. */
	public int slowdown = 40;
	public int range = 24;
	/** Entities switched on or off by the player; the rest use the default. */
	public Map<String, Boolean> entities = new TreeMap<>();
	/** Entities with their own slowdown instead of the main one. */
	public Map<String, Integer> customSlowdown = new TreeMap<>();

	private final transient Map<EntityType<?>, Double> speeds = new IdentityHashMap<>();

	public static String id(EntityType<?> type) {
		return EntityType.getKey(type).toString();
	}

	public boolean isOn(EntityType<?> type) {
		Boolean picked = entities.get(id(type));
		if (picked != null) return picked;
		var key = EntityType.getKey(type);
		return !(key.getNamespace().equals("minecraft") && OFF_AT_FIRST.contains(key.getPath()));
	}

	/** 1 = normal mouse speed, 0.6 = 40% slower. */
	public double speed(EntityType<?> type) {
		return speeds.computeIfAbsent(type, t -> isOn(t) ? 1 - customSlowdown.getOrDefault(id(t), slowdown) / 100.0 : 1.0);
	}

	/** Call after changing anything. */
	public void changed() {
		speeds.clear();
	}

	public void setAll(Predicate<EntityType<?>> on) {
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) entities.put(id(type), on.test(type));
		changed();
	}

	public static void load() {
		if (Files.exists(FILE)) {
			try (Reader r = Files.newBufferedReader(FILE)) {
				AimConfig c = GSON.fromJson(r, AimConfig.class);
				if (c != null) INSTANCE = c;
			} catch (Exception e) {
				AimSlowdown.LOGGER.warn("Could not read {}, using defaults", FILE, e);
			}
		}
		AimConfig c = INSTANCE;
		if (c.entities == null) c.entities = new TreeMap<>();
		if (c.customSlowdown == null) c.customSlowdown = new TreeMap<>();
		c.entities.values().removeIf(v -> v == null);
		c.customSlowdown.values().removeIf(v -> v == null);
		c.customSlowdown.replaceAll((k, v) -> Mth.clamp(v, 0, MAX_SLOWDOWN));
		c.slowdown = Mth.clamp(c.slowdown, 0, MAX_SLOWDOWN);
		c.range = Mth.clamp(c.range, MIN_RANGE, MAX_RANGE);
	}

	public static void save() {
		INSTANCE.changed();
		try {
			Files.createDirectories(FILE.getParent());
			try (Writer w = Files.newBufferedWriter(FILE)) {
				GSON.toJson(INSTANCE, w);
			}
		} catch (Exception e) {
			AimSlowdown.LOGGER.warn("Could not save {}", FILE, e);
		}
	}
}
