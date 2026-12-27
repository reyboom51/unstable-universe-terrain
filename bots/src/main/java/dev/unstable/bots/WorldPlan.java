package dev.unstable.bots;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/** Who lives where in one world. Saved as unstable-bots.json inside the world folder. */
public class WorldPlan {
	public enum Role {
		/** Walks around its place. */
		WANDER,
		/** Stays put. */
		HOLD,
		/** Walks around and attacks real players who come close. */
		HOSTILE,
		/** Stays put until a bell is rung nearby, then fights whoever rang it. */
		BOSS
	}

	public static class Member {
		public String name;
		public Role role;
		/** none, iron, diamond, netherite, or random (VexBot's random gear). */
		public String gear;

		Member(String name, Role role, String gear) {
			this.name = name;
			this.role = role;
			this.gear = gear;
		}
	}

	public static class Group {
		public String id;
		/** Off until someone runs /unstablebots place while standing there. */
		public boolean placed;
		public String dimension = "minecraft:overworld";
		public int x, y, z;
		public int radius;
		/** True walks on the surface; false looks for floor near the placed height (indoors, caves). */
		public boolean surface;
		public int withers;
		public List<Member> members = new ArrayList<>();
		public List<String> lines = new ArrayList<>();

		Group(String id, int radius, boolean surface, List<String> lines) {
			this.id = id;
			this.radius = radius;
			this.surface = surface;
			this.lines.addAll(lines);
		}

		Group add(Role role, String gear, String... names) {
			for (String n : names) members.add(new Member(n, role, gear));
			return this;
		}
	}

	public boolean enabled;
	/** Bots appear when a real player is this close to a place, and leave at 1.5 times this distance. */
	public int activeDistance = 128;
	public int hostileDistance = 32;
	public int respawnSeconds = 60;
	public int bossRespawnSeconds = 1200;
	public List<Group> groups = defaults();

	private static List<Group> defaults() {
		List<Group> out = new ArrayList<>();
		Group spawn = new Group("spawn", 48, true, List.of("which way is Capital City?", "RUN, WITHER", "does anyone have food",
				"take the obsidian road out", "I just joined, what is happening"));
		spawn.withers = 3;
		out.add(spawn.add(Role.WANDER, "none", "Tomas_", "NiaPlays", "Brixton", "CallaLily", "OdoTheNew", "PimPim"));
		out.add(new Group("bandits", 40, true, List.of("drop your stuff", "wrong road, buddy", "nobody leaves spawn rich"))
				.add(Role.HOSTILE, "iron", "Skar", "Ruk", "Gloomy", "Thornn", "Snag"));
		out.add(new Group("capital_city", 40, true, List.of("welcome to Capital City", "taxes are due again", "stay off the spawn road"))
				.add(Role.WANDER, "random", "Hollis", "MaraM", "DexTrade", "IslaB", "Fennn"));
		out.add(new Group("farlands_civilization", 40, true, List.of("which district are you?", "the test is one wither and five items",
				"true farmers don't kill", "warriors, to the wall"))
				.add(Role.WANDER, "none", "BuilderJuno", "BuilderSable", "FarmerWren", "FarmerOak")
				.add(Role.WANDER, "diamond", "WarriorKade", "WarriorReva", "WarriorMoss"));
		out.add(new Group("city_of_gods", 24, false, List.of("we were here on day one", "you are a guest here", "do not go past the city"))
				.add(Role.HOLD, "netherite", "Serpentbound333")
				.add(Role.WANDER, "netherite", "Firestar2008", "GeeGeeGamer")
				.add(Role.HOSTILE, "netherite", "Nitenly"));
		out.add(new Group("lakerek_temple", 8, false, List.of("Lakerek is resting", "do not ring the bell"))
				.add(Role.BOSS, "netherite", "Lakerek")
				.add(Role.HOLD, "diamond", "Mxsterwu"));
		out.add(new Group("mist_civilization", 40, true, List.of("keep the fires lit", "how did you find us?", "nobody comes this far"))
				.add(Role.WANDER, "iron", "FrostEira", "FrostHalden", "FrostYrsa", "FrostBram", "FrostSigne"));
		out.add(new Group("mistral_cave", 12, false, List.of("mind the ice", "quiet, it echoes in here"))
				.add(Role.WANDER, "iron", "CaveOrrin", "CaveTilda"));
		out.add(new Group("pirate_city", 40, true, List.of("all hail King Jaden", "that ship is not for sale", "hands off the treasure"))
				.add(Role.HOLD, "netherite", "Jaden_MAN")
				.add(Role.WANDER, "random", "PirateFinn", "PirateMorgan", "PirateSalt", "PirateRook", "PirateCoral"));
		out.add(new Group("wraith_island", 32, true, List.of("you should not be here", "turn back"))
				.add(Role.HOSTILE, "netherite", "WraithOne", "WraithTwo", "WraithThree"));
		return out;
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/** Throws if the file exists but can't be read, so a typo never wipes someone's edits. */
	static WorldPlan load(Path file) throws IOException {
		if (!Files.exists(file)) return new WorldPlan();
		try {
			WorldPlan plan = GSON.fromJson(Files.readString(file), WorldPlan.class);
			if (plan == null || plan.groups == null) throw new IOException("empty file");
			for (Group g : plan.groups) {
				if (g.id == null || g.members == null) throw new IOException("a group has no id or members");
				if (g.dimension == null) g.dimension = "minecraft:overworld";
				if (g.lines == null) g.lines = new ArrayList<>();
				g.radius = Math.max(1, g.radius);
				for (Member m : g.members) {
					if (m.name == null || !m.name.matches("[A-Za-z0-9_]{1,16}")) throw new IOException("bad bot name: " + m.name);
					if (m.role == null) m.role = Role.WANDER;
					if (m.gear == null) m.gear = "none";
				}
			}
			// worlds saved by an older version get the places added since, not placed yet
			for (Group g : defaults()) if (plan.group(g.id) == null) plan.groups.add(g);
			return plan;
		} catch (com.google.gson.JsonParseException e) {
			throw new IOException(e.getMessage(), e);
		}
	}

	void save(Path file) throws IOException {
		Files.writeString(file, GSON.toJson(this));
	}

	Group group(String id) {
		for (Group g : groups) if (g.id.equals(id)) return g;
		return null;
	}
}
