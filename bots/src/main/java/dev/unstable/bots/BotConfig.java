package dev.unstable.bots;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/** config/unstable-bots.json. Edit the places to match your world (for AUU, use its city coordinates). */
public class BotConfig {
	public static class Place {
		public String name;
		public int x;
		public int z;
		public int radius = 40;
	}

	public boolean enabled = true;
	public int roamers = 10;
	public int bandits = 6;
	/** Vexbot kit names. Empty means Vexbot's default gear. */
	public String roamerKit = "";
	public String banditKit = "";
	public int roamIntervalSeconds = 90;
	public int banditAggroRadius = 40;
	public List<Place> towns = List.of(place("Spawn", 0, 0), place("North Market", 0, -400), place("East Dock", 400, 0));
	public List<Place> camps = List.of(place("Bandit Hill", -600, 300), place("Red Ravine", 700, 700));
	public List<String> roamerNames = List.of("Tomas", "Nia", "Brix", "Calla", "Odo", "Pim", "Reva", "Juno", "Kade", "Wren",
			"Hollis", "Mara", "Dex", "Isla", "Fenn", "Sable");
	public List<String> banditNames = List.of("Skar", "Vex", "Ruk", "Gloom", "Thorn", "Snag", "Mire", "Crow", "Dagger", "Havoc");

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static Place place(String name, int x, int z) {
		Place p = new Place();
		p.name = name;
		p.x = x;
		p.z = z;
		return p;
	}

	public static BotConfig load(Path file) {
		try {
			if (Files.exists(file)) {
				BotConfig c = GSON.fromJson(Files.readString(file), BotConfig.class);
				if (c != null) return c;
			}
			BotConfig def = new BotConfig();
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(def));
			return def;
		} catch (IOException | RuntimeException e) {
			UnstableBots.LOG.error("Could not read {}, using defaults", file, e);
			return new BotConfig();
		}
	}
}
