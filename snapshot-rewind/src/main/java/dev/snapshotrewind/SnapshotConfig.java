package dev.snapshotrewind;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class SnapshotConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("snapshotrewind.json");
	public static SnapshotConfig INSTANCE = new SnapshotConfig();

	/** Instead of dying, the player who saved the snapshot goes straight back to it. */
	public boolean autoRewindOnDeath = false;
	/** Small "Snapshot saved" / "Rewound" text above the hotbar, with a short sound. */
	public boolean messages = true;

	public static void load() {
		if (Files.exists(FILE)) {
			try {
				SnapshotConfig read = GSON.fromJson(Files.readString(FILE), SnapshotConfig.class);
				if (read != null) INSTANCE = read;
			} catch (IOException | JsonParseException e) {
				SnapshotRewind.LOGGER.warn("Couldn't read {}, using defaults", FILE, e);
			}
		}
		save();
	}

	public static void save() {
		try {
			Files.writeString(FILE, GSON.toJson(INSTANCE));
		} catch (IOException e) {
			SnapshotRewind.LOGGER.warn("Couldn't write {}", FILE, e);
		}
	}
}
