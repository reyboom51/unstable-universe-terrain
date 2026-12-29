package dev.lumoth;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModMetadata;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/** Settings, saved in config/lumoth/settings.properties. */
public final class Config {
	private static final ModMetadata META = FabricLoader.getInstance().getModContainer("lumoth").orElseThrow().getMetadata();
	private static final String FOLDER = META.containsCustomValue("lumoth:folder") ? META.getCustomValue("lumoth:folder").getAsString() : "lumoth";
	public static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve(FOLDER);
	public static final String DEFAULT_NAME = META.getName().replace(" Client", "");

	public enum Theme {
		NIGHT("Night", 0xFFE2DCEB, 0xFFD0455F), LANTERN("Lantern", 0xFFFFC062, 0xFF7FE0C6), MOON("Moon", 0xFFE6ECF5, 0xFF8FA9C9), TIDE("Tide", 0xFF7FE0C6, 0xFF6FA8FF),
		ROSE("Rose", 0xFFFF9DB5, 0xFFFFD3A0), PLUM("Plum", 0xFFC9A2FF, 0xFFFF9ED8), LEAF("Leaf", 0xFFA8E07F, 0xFFFFE08A);

		public final String label;
		public final int main, second;

		Theme(String label, int main, int second) {
			this.label = label;
			this.main = main;
			this.second = second;
		}
	}

	public enum Menus { OFF, MENUS, ALL }

	/** The dark theme has its own scene and button colour. */
	public static boolean night() {
		return theme == Theme.NIGHT;
	}

	public enum Backdrop {
		PICTURE("My picture"), HALL("Ruined hall"), GARDEN("Lantern garden");

		public final String label;

		Backdrop(String label) {
			this.label = label;
		}
	}

	public enum Front {
		PICTURES("My pictures"), MOTH("Moth"), NONE("None");

		public final String label;

		Front(String label) {
			this.label = label;
		}
	}

	public enum SkyStyle {
		OFF("Normal"), NIGHT("Dark night"), PICTURES("My pictures");

		public final String label;

		SkyStyle(String label) {
			this.label = label;
		}
	}

	public static Backdrop backdrop = Backdrop.PICTURE;
	public static Front front = Front.PICTURES;
	public static SkyStyle sky = SkyStyle.NIGHT;
	public static Menus menus = Menus.MENUS;
	public static int darkness = 50, hudSize = 100;
	public static String name = DEFAULT_NAME;
	public static Theme theme = Theme.NIGHT;
	public static boolean titleScreen = true, particles = true, pictures = true, totem = true, darkWindows = true, animations = true;
	public static int seconds = 10;

	private Config() {}

	/** Brings settings and pictures over from the folder used before a rename. Runs once; the player's own files win over ones shipped with the mod, and the old folder is left alone. */
	public static void migrate(Path old, Path now) {
		if (old.equals(now) || !Files.isDirectory(old) || Files.exists(now.resolve("settings.properties"))) return;
		try (var files = Files.walk(old)) {
			for (Path from : (Iterable<Path>) files.filter(Files::isRegularFile)::iterator) {
				Path to = now.resolve(old.relativize(from).toString());
				Files.createDirectories(to.getParent());
				Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING);
			}
			Lumoth.LOG.info("Copied settings and pictures from {}", old);
		} catch (IOException | UncheckedIOException e) {
			Lumoth.LOG.error("Could not copy the old settings", e);
		}
	}

	private static void read(Properties p, Path file) {
		if (!Files.exists(file)) return;
		try (var in = Files.newBufferedReader(file)) {
			p.load(in);
		} catch (IOException | IllegalArgumentException e) {
			Lumoth.LOG.warn("Could not read {}", file, e);
		}
	}

	public static void load() {
		migrate(FabricLoader.getInstance().getConfigDir().resolve("lumoth"), DIR);
		Properties p = new Properties();
		read(p, DIR.resolve("defaults.properties"));
		read(p, DIR.resolve("settings.properties"));
		String saved = p.getProperty("name", DEFAULT_NAME);
		setName(saved.equals("Lumoth") ? DEFAULT_NAME : saved);
		theme = pick(p, "theme", Theme.NIGHT);
		menus = pick(p, "menuBackgrounds", Menus.MENUS);
		backdrop = pick(p, "titleBackground", Backdrop.PICTURE);
		front = pick(p, "titleCharacter", Front.PICTURES);
		sky = pick(p, "sky", SkyStyle.NIGHT);
		animations = !"false".equals(p.getProperty("animations"));
		try {
			darkness = Math.clamp(Integer.parseInt(p.getProperty("menuDarkness", "50").trim()), 0, 90);
		} catch (NumberFormatException e) {
			darkness = 50;
		}
		titleScreen = !"false".equals(p.getProperty("titleScreen"));
		particles = !"false".equals(p.getProperty("particles"));
		pictures = !"false".equals(p.getProperty("pictures"));
		darkWindows = !"false".equals(p.getProperty("darkWindows"));
		totem = !"false".equals(p.getProperty("totemEffects"));
		boolean oldHud = !"false".equals(p.getProperty("hud"));
		for (HudPart part : HudPart.values()) part.load(p, oldHud);
		try {
			hudSize = Math.clamp(Integer.parseInt(p.getProperty("hudSize", "100").trim()), 50, 200);
		} catch (NumberFormatException e) {
			hudSize = 100;
		}
		try {
			seconds = Math.clamp(Integer.parseInt(p.getProperty("secondsPerPicture", "10").trim()), 3, 120);
		} catch (NumberFormatException e) {
			seconds = 10;
		}
	}

	private static <E extends Enum<E>> E pick(Properties p, String key, E fallback) {
		try {
			return Enum.valueOf(fallback.getDeclaringClass(), p.getProperty(key, fallback.name()).trim());
		} catch (IllegalArgumentException e) {
			return fallback;
		}
	}

	public static void setName(String value) {
		String s = value == null ? "" : value.strip();
		name = s.isEmpty() ? DEFAULT_NAME : s.substring(0, Math.min(16, s.length()));
	}

	public static void save() {
		Properties p = new Properties();
		p.setProperty("name", name);
		p.setProperty("theme", theme.name());
		p.setProperty("menuBackgrounds", menus.name());
		p.setProperty("titleBackground", backdrop.name());
		p.setProperty("titleCharacter", front.name());
		p.setProperty("sky", sky.name());
		p.setProperty("animations", "" + animations);
		p.setProperty("menuDarkness", "" + darkness);
		p.setProperty("titleScreen", "" + titleScreen);
		p.setProperty("particles", "" + particles);
		p.setProperty("pictures", "" + pictures);
		p.setProperty("darkWindows", "" + darkWindows);
		p.setProperty("totemEffects", "" + totem);
		p.setProperty("hudSize", "" + hudSize);
		for (HudPart part : HudPart.values()) part.save(p);
		p.setProperty("secondsPerPicture", "" + seconds);
		try {
			Files.createDirectories(DIR);
			try (var out = Files.newBufferedWriter(DIR.resolve("settings.properties"))) {
				p.store(out, "Client settings (also editable in game)");
			}
		} catch (IOException e) {
			Lumoth.LOG.error("Could not save settings", e);
		}
	}
}
