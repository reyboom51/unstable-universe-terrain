package dev.unstable.bots;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;

/** Who lives where in one world. Saved as unstable-bots.json inside the world folder. */
public class WorldPlan {
	public enum Role {
		/** Walks around its place. */
		WANDER,
		/** Stays put. */
		HOLD,
		/** Walks around, and also fights anyone who hits a neighbour. Called HOSTILE before 0.3. */
		@SerializedName(value = "GUARD", alternate = "HOSTILE")
		GUARD,
		/** Stays put, wakes up when a bell is rung nearby. */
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
		/** Turned on with /unstablebots enable. Its bots stay until it is disabled, however far away you are. */
		public boolean on;
		/** Whether the position below is known. */
		public boolean placed;
		/** Made in this world with /unstablebots place, so it may be deleted again. */
		public boolean custom;
		/**
		 * The name AUU knows this place by, or several with | between them to try in turn. "@x y z" is a fixed spot.
		 * When set, the position is looked up each time the place is turned on.
		 */
		public String auu;
		/** Added to the position AUU gives, for places whose arrival point is outside the walls. */
		public int auuOffsetZ;
		public String dimension = "minecraft:overworld";
		public int x, y, z;
		public int radius;
		/** True walks on the surface; false looks for floor near the placed height (indoors, caves). */
		public boolean surface;
		public int withers;
		public List<Member> members = new ArrayList<>();
		public List<String> lines = new ArrayList<>();
		/** AUU's reason for not having this place, from the last time it was asked. */
		transient String missing;
		/** Whether the floor was looked for since the position last changed. */
		transient boolean settled;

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

		Group auu(String name) {
			auu = name;
			return this;
		}
	}

	/** Guards this close to someone who gets hit join the fight. */
	public int helpDistance = 24;
	/** Bots stop chasing beyond this. */
	public int chaseDistance = 64;
	public int respawnSeconds = 60;
	public int bossRespawnSeconds = 1200;
	public List<Group> groups = defaults();

	private static List<Group> defaults() {
		List<Group> out = new ArrayList<>();
		Group spawn = new Group("spawn", 48, true, List.of("which way is Capital City?", "RUN, WITHER", "does anyone have food",
				"take the obsidian road out", "I just joined, what is happening"));
		spawn.withers = 3;
		out.add(spawn.add(Role.WANDER, "none", "Tomas_", "NiaPlays", "Brixton", "CallaLily", "OdoTheNew", "PimPim").auu("@0 100 0"));
		out.add(new Group("bandits", 40, true, List.of("drop your stuff", "wrong road, buddy", "nobody leaves spawn rich"))
				.add(Role.GUARD, "iron", "Skar", "Ruk", "Gloomy", "Thornn", "Snag").auu("@-780 90 20"));
		out.add(new Group("capital_city", 40, true, List.of("welcome to Capital City", "taxes are due again", "stay off the spawn road"))
				.add(Role.WANDER, "random", "Hollis", "MaraM", "DexTrade", "IslaB", "Fennn").auu("capital_city"));
		out.add(new Group("farlands_civilization", 40, true, List.of("which district are you?", "the test is one wither and five items",
				"true farmers don't kill", "warriors, to the wall"))
				.add(Role.WANDER, "none", "BuilderJuno", "BuilderSable", "FarmerWren", "FarmerOak")
				.add(Role.WANDER, "diamond", "WarriorKade", "WarriorReva", "WarriorMoss").auu("@-32493 100 12555790"));
		out.add(new Group("city_of_gods", 24, false, List.of("we were here on day one", "you are a guest here", "do not go past the city"))
				.add(Role.HOLD, "netherite", "Serpentbound333")
				.add(Role.WANDER, "netherite", "Firestar2008", "GeeGeeGamer")
				.add(Role.GUARD, "netherite", "Nitenly").auu("city_of_gods"));
		out.add(new Group("lakerek_temple", 8, false, List.of("Lakerek is resting", "do not ring the bell"))
				.add(Role.BOSS, "netherite", "Lakerek")
				.add(Role.HOLD, "diamond", "Mxsterwu").auu("farlands_lak_temple"));
		out.add(new Group("mist_civilization", 40, true, List.of("keep the fires lit", "how did you find us?", "nobody comes this far"))
				.add(Role.WANDER, "iron", "FrostEira", "FrostHalden", "FrostYrsa", "FrostBram", "FrostSigne").auu("mist_civilization"));
		out.add(new Group("mistral_cave", 12, false, List.of("mind the ice", "quiet, it echoes in here"))
				.add(Role.WANDER, "iron", "CaveOrrin", "CaveTilda").auu("mistral_cave"));
		Group pirates = new Group("pirate_city", 64, true, List.of("all hail King Jaden", "that ship is not for sale", "hands off the treasure"))
				.add(Role.WANDER, "netherite", "Jaden_MAN")
				.add(Role.WANDER, "random", "PirateFinn", "PirateMorgan", "PirateSalt", "PirateRook", "PirateCoral")
				.auu("sea_pirate_civilization");
		pirates.auuOffsetZ = 744; // AUU arrives at sea, north of the city
		out.add(pirates);
		out.add(new Group("wraith_island", 32, true, List.of("you should not be here", "turn back"))
				.add(Role.GUARD, "netherite", "WraithOne", "WraithTwo", "WraithThree"));
		out.add(new Group("mafia_city", 24, false, List.of("the family sees everything", "you owe us", "nobody quits the Mafia"))
				.add(Role.HOLD, "netherite", "ashswagg")
				.add(Role.GUARD, "diamond", "MafiaGold", "MafiaDiamond", "MafiaIron").auu("mafia_city"));
		out.add(new Group("null_hq", 32, true, List.of("NULL is watching", "wrong door"))
				.add(Role.HOLD, "netherite", "SpokeIsHere")
				.add(Role.GUARD, "netherite", "NullHunter1", "NullHunter2", "NullHunter3").auu("null_hq"));
		out.add(new Group("law_hq", 24, false, List.of("papers, please", "the LAW does not sleep"))
				.add(Role.HOLD, "netherite", "LettuceK")
				.add(Role.WANDER, "diamond", "LawmanCole", "LawmanBirch", "LawmanAda").auu("law_hq"));
		out.add(new Group("merchant_city", 32, false, List.of("best prices past spawn", "no refunds", "emeralds only"))
				.add(Role.WANDER, "none", "TraderPell", "TraderIvo", "TraderSuri", "TraderBo").auu("merchant_city"));
		out.add(new Group("highwater_city", 40, true, List.of("tide is up", "mind the edge"))
				.add(Role.WANDER, "none", "WaterLena", "WaterOtis", "WaterMika").auu("highwater_city"));
		out.add(new Group("steampunk_city", 32, false, List.of("do not touch that lever", "who broke the clock"))
				.add(Role.WANDER, "iron", "GearHattie", "GearRolf", "GearDot").auu("steampunk"));
		out.add(new Group("northern_council", 24, false, List.of("the council is in session", "state your business"))
				.add(Role.WANDER, "diamond", "CouncilVera", "CouncilHugh", "CouncilNils").auu("northern_council"));
		out.add(new Group("zam_empire", 40, true, List.of("long live the queen", "obsidian roof, no cannon gets through", "the empire owns spawn"))
				.add(Role.HOLD, "netherite", "PrinceZam")
				.add(Role.GUARD, "netherite", "ManePear", "Pangi", "FlameFrags")
				.add(Role.WANDER, "diamond", "Peentar", "WyLL_", "Sorhin").auu("farlands_zam_empire_intact|farlands_zam_empire_destroyed"));
		out.add(new Group("yungi_civ", 32, false, List.of("the caves will rise again", "stay off the surface", "arena opens tonight"))
				.add(Role.HOLD, "netherite", "yungyx")
				.add(Role.GUARD, "diamond", "Locturni", "Sybol")
				.add(Role.WANDER, "iron", "Chimericu", "Veaura", "cragular", "winli").auu("yungi_civ"));
		out.add(new Group("orbitals", 24, true, List.of("do not stand under it", "it takes one arrow", "we are not aiming at you. yet"))
				.add(Role.HOLD, "netherite", "Wemmbu")
				.add(Role.WANDER, "netherite", "eggchan").auu("farlands_orbitals"));
		out.add(new Group("monarch", 32, true, List.of("bow to the crown", "the king is busy"))
				.add(Role.GUARD, "diamond", "RoyalGuardCy", "RoyalGuardEm")
				.add(Role.WANDER, "none", "CourtierLin", "CourtierBas").auu("monarch"));
		out.add(new Group("null_perimeter", 32, true, List.of("the hole goes all the way down", "you are inside the line"))
				.add(Role.GUARD, "netherite", "NullPatrol1", "NullPatrol2", "NullPatrol3").auu("null_perimeter"));
		out.add(new Group("smugglers_pass", 24, true, List.of("you saw nothing", "wrong side of the mountain", "what is in the shulker? nothing"))
				.add(Role.WANDER, "random", "SmugglerVex", "SmugglerTam", "SmugglerJo").auu("smugglers_pass"));
		out.add(new Group("season2_tower", 32, true, List.of("still standing after all this time", "do not look down"))
				.add(Role.WANDER, "iron", "TowerRemy", "TowerAsh", "TowerKit").auu("@-585 100 -120"));
		out.add(new Group("grid_portal", 16, true, List.of("do not step through", "where does it go?"))
				.add(Role.WANDER, "iron", "PortalNoor", "PortalGus").auu("farlands_grid_portal"));
		out.add(new Group("cog_outpost", 16, true, List.of("the city is further on", "turn around, traveller"))
				.add(Role.GUARD, "netherite", "OutpostSol", "OutpostIda").auu("farlands_cog_outpost"));
		out.add(new Group("beanstalk", 16, true, List.of("I climbed it once", "who planted this?"))
				.add(Role.WANDER, "none", "StalkPip", "StalkMae").auu("farlands_beanstalk"));
		out.add(new Group("sculpia", 24, true, List.of("shh, it hears you", "walk on the wool"))
				.add(Role.WANDER, "iron", "SculkEda", "SculkRune", "SculkTov").auu("farlands_sculpia"));
		out.add(new Group("the_abode", 16, true, List.of("make yourself at home", "do not touch the bread"))
				.add(Role.HOLD, "diamond", "Baguettie")
				.add(Role.WANDER, "diamond", "Skunks").auu("farlands_abode"));
		out.add(new Group("memory_7", 16, true, List.of("I remember this place", "were you here before?"))
				.add(Role.WANDER, "none", "MemoryWren", "MemoryEli").auu("farlands_memory_7"));
		out.add(new Group("trial_chamber_farm", 16, true, List.of("another key, another run", "bring milk"))
				.add(Role.WANDER, "diamond", "TrialBeck", "TrialOona", "TrialFitz").auu("farlands_trial_chamber_farm"));
		out.add(new Group("the_mouth", 24, true, List.of("it moved. I swear it moved", "nobody goes in"))
				.add(Role.WANDER, "iron", "MouthDara", "MouthIke").auu("farlands_mouth"));
		out.add(new Group("tentacle_palace", 24, true, List.of("mind the arms", "it grew again last night"))
				.add(Role.WANDER, "iron", "PalaceUna", "PalaceVik", "PalaceJem").auu("farlands_tentacles"));
		out.add(new Group("the_maze", 24, true, List.of("left. no, right", "I have been here three days"))
				.add(Role.HOLD, "netherite", "JamatoP")
				.add(Role.WANDER, "none", "LostHarv", "LostNell").auu("farlands_maze"));
		out.add(new Group("underworld_ruins", 24, false, List.of("how did you get down here?", "there is no way back up", "keep your voice low"))
				.add(Role.WANDER, "iron", "UnderAsa", "UnderBren", "UnderCato").auu("underworld_ruin"));
		out.add(new Group("underworld_castle", 24, false, List.of("the castle has no king", "you fell a long way"))
				.add(Role.GUARD, "netherite", "CastleMorn", "CastleDusk")
				.add(Role.WANDER, "iron", "CastleFen").auu("underworld_castle"));
		out.add(new Group("minutetech_end_base", 24, true, List.of("do not touch the redstone", "that lever does something"))
				.add(Role.HOLD, "netherite", "MinuteTech")
				.add(Role.WANDER, "diamond", "EndTechRio", "EndTechLou").auu("end_minute_tech"));
		out.add(new Group("spoke_end_island", 24, true, List.of("Spoke is not home", "careful near the edge"))
				.add(Role.GUARD, "netherite", "SpokeGuardAl", "SpokeGuardBo").auu("end_spoke"));
		return out;
	}

	private static final List<String> NAMES = List.of("Abel", "Bryn", "Cass", "Dov", "Esme", "Faro", "Greta", "Hugo", "Isko", "Jory",
			"Kaia", "Lars", "Mirek", "Nadia", "Otto", "Petra", "Quill", "Rhea", "Silas", "Tess", "Umar", "Vera", "Wade", "Xena", "Yara", "Zeke");

	/** A new empty place, made by hand in this world. */
	Group create(String id) {
		Group g = new Group(id, 24, true, List.of("nice day out", "have you seen the others?", "I live here", "watch your step"));
		g.custom = true;
		groups.add(g);
		return g;
	}

	/** Which place this name lives in. Player names ignore capitals, so this does too. */
	Group home(String name) {
		for (Group g : groups) for (Member m : g.members) if (m.name.equalsIgnoreCase(name)) return g;
		return null;
	}

	/** A name nobody in any place has yet. */
	String freeName(Predicate<String> taken) {
		for (int n = 1; ; n++) {
			for (String base : NAMES) {
				String name = n == 1 ? base : base + n;
				if (home(name) == null && !taken.test(name)) return name;
			}
		}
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
			for (Group g : defaults()) {
				Group old = plan.group(g.id);
				if (old == null) {
					plan.groups.add(g);
				} else if (!old.placed && old.auu == null) {
					old.auu = g.auu;
					old.auuOffsetZ = g.auuOffsetZ;
				}
			}
			return plan;
		} catch (com.google.gson.JsonParseException e) {
			throw new IOException(e.getMessage(), e);
		}
	}

	void save(Path file) throws IOException {
		Files.writeString(file, GSON.toJson(this));
	}

	/** Forgiving about spelling: mafiacity, Mafia_City and mafia-city all find mafia_city. */
	Group group(String id) {
		for (Group g : groups) if (plain(g.id).equals(plain(id))) return g;
		return null;
	}

	private static String plain(String id) {
		return id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
	}
}
