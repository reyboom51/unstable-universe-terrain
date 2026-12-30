package dev.unstable.universe.people;

import static dev.unstable.universe.people.Person.known;
import static dev.unstable.universe.people.Person.of;
import static dev.unstable.universe.people.Person.Role.BANDIT;
import static dev.unstable.universe.people.Person.Role.BOSS;
import static dev.unstable.universe.people.Person.Role.GUARD;
import static dev.unstable.universe.people.Person.Role.NEWBIE;
import static dev.unstable.universe.people.Person.Role.SOLDIER;
import static dev.unstable.universe.people.Person.Role.WANDER;

import java.util.List;

import net.minecraft.world.level.Level;

import dev.unstable.universe.UnstableUniverse;
import dev.unstable.universe.gen.Landmark;
import dev.unstable.universe.gen.Orbitals;
import dev.unstable.universe.gen.Regions;
import dev.unstable.universe.gen.Zone;

/** Who lives where, and what they say. */
final class Cast {
	private Cast() {}

	/** A place with its own people. The orbital array is the only one that isn't a landmark. */
	record Place(Landmark mark, String band, List<String> lines, List<Person> people) {
		String id() {
			return mark == null ? "orbitals" : mark.id();
		}

		int x() {
			return mark == null ? Orbitals.CONTROL_X : mark.x;
		}

		int z() {
			return mark == null ? Orbitals.CONTROL_Z : mark.z;
		}
	}

	/** The people met on the road somewhere. Roles and gear are picked together; earlier ones are not more likely. */
	record Crowd(String band, List<Person.Role> roles, List<String> gear, List<String> lines) {}

	private static final String CINDER = "netherite#8a1f14", CINDER_LOW = "diamond#8a1f14", THUG = "iron#26211c", MIST = "iron#dfeaf2", SEA = "iron#1b2a4a";

	static final List<Place> PLACES = List.of(
			new Place(Landmark.CINDERCREST, "cindercrest", List.of("nobody new gets in", "another one for the lava", "keep the gate shut", "Cindercrest owns spawn now", "that one nearly made it out", "twenty thousand and counting"), List.of(
					known("saparata", GUARD, "netherite").at(0, 1, -18, 3),
					known("ShoeBilly_", SOLDIER, CINDER).at(6, 1, -14, 5),
					of("CinderVarn", SOLDIER, CINDER).at(10, 1, 4, 8), of("CinderMott", SOLDIER, CINDER_LOW).at(-10, 1, 6, 8),
					of("CinderHask", SOLDIER, CINDER_LOW).at(-22, 1, 3, 5), of("CinderEdda", SOLDIER, CINDER_LOW).at(20, 1, -4, 5),
					of("CinderRusk", SOLDIER, CINDER_LOW).at(4, 1, 20, 6),
					of("Tomas_", NEWBIE, "none").at(-44, 1, 6, 14), of("NiaPlays", NEWBIE, "none").at(-52, 1, -14, 14),
					of("Brixton", NEWBIE, "none").at(40, 1, 32, 14), of("PimPim", NEWBIE, "none").at(-38, 1, 40, 14))),
			new Place(Landmark.OBSIDIAN_ROAD, "bandits", List.of("wrong road, buddy", "nobody leaves spawn rich", "toll's gone up", "you hear footsteps?"), List.of(
					of("Skar", BANDIT, THUG).at(150, 1, 0, 14), of("Ruk", BANDIT, THUG).at(142, 1, 3, 14),
					of("Gloomy", BANDIT, THUG).at(-60, 1, 2, 14), of("Thornn", BANDIT, THUG).at(-68, 1, -2, 14), of("Snag", BANDIT, THUG).at(-64, 1, 0, 14),
					of("CallaLily", NEWBIE, "none").at(60, 1, 0, 24), of("OdoTheNew", NEWBIE, "none").at(-180, 1, 0, 24))),
			new Place(Landmark.CAPITAL_CITY, "capital", List.of("welcome to Capital City", "taxes are due again", "stay off the spawn road", "you made it out of spawn? respect", "the council wants a wall. again"), List.of(
					of("Hollis", WANDER, "trader").at(10, 1, 4, 12), of("MaraM", WANDER, "iron").at(-10, 1, 8, 16), of("DexTrade", WANDER, "trader").at(3, 1, 30, 16),
					of("IslaB", WANDER, "builder").at(-30, 1, 2, 16), of("Fennn", WANDER, "iron").at(2, 1, -40, 16), of("Wendell", WANDER, "farmer").at(40, 1, 2, 16),
					of("CapitalGate1", GUARD, "diamond").at(82, 1, 2, 4), of("CapitalGate2", GUARD, "diamond").at(82, 1, -2, 4), of("CapitalWatch", GUARD, "diamond").at(-60, 1, 0, 14))),
			new Place(Landmark.BANDIT_CAMP, "bandits", List.of("who let you in here", "count it again", "Booster says we move at dawn", "the council's boats are easy money"), List.of(
					of("BoosterB", BANDIT, "diamond#26211c").at(3, 1, 3, 4), of("Krag", BANDIT, THUG).at(-5, 1, 2, 10), of("Mirelle", BANDIT, THUG).at(4, 1, -6, 10),
					of("Dregg", BANDIT, THUG).at(-3, 1, -8, 10), of("Vint", BANDIT, THUG).at(8, 1, 6, 12), of("OneEyeJo", BANDIT, THUG).at(0, 1, 18, 6))),
			new Place(Landmark.NORTHERN_COUNCIL, "law", List.of("papers, please", "the LAW does not sleep", "state your business", "the council is in session"), List.of(
					known("LettuceK", GUARD, "netherite#2f5d8a").at(0, 1, -18, 3), known("Morr0w_", GUARD, "netherite#2f5d8a").at(5, 1, -15, 4),
					of("LawmanCole", GUARD, "diamond#2f5d8a").at(8, 1, 4, 8), of("LawmanBirch", GUARD, "diamond#2f5d8a").at(-8, 1, 6, 8), of("LawmanAda", GUARD, "diamond#2f5d8a").at(2, 1, 22, 5),
					of("CouncilVera", WANDER, "trader").at(-4, 1, -14, 4), of("CouncilHugh", WANDER, "trader").at(4, 1, 12, 10))),
			new Place(Landmark.MERCHANT_CITY, "merchants", List.of("best prices past spawn", "no refunds", "emeralds only", "fell off the back of a donkey, honest", "that sword? one careful owner"), List.of(
					of("TraderPell", WANDER, "trader").at(7, 1, 10, 3), of("TraderIvo", WANDER, "trader").at(-7, 1, 10, 3), of("TraderSuri", WANDER, "trader").at(7, 1, -10, 3), of("TraderBo", WANDER, "trader").at(-7, 1, -10, 3),
					of("Ottilie", WANDER, "iron").at(2, 1, 32, 16), of("Barnaby", WANDER, "none").at(-32, 1, 0, 16), of("MarketGuard", GUARD, "diamond").at(0, 1, 11, 10))),
			new Place(Landmark.FAR_PEOPLE, "farlanders", List.of("which district are you?", "the test is one wither and five items", "true farmers don't kill", "warriors, to the wall", "the wall hums at night"), List.of(
					known("Parrotx2", GUARD, "netherite").at(3, 1, 4, 5), known("Wifies", WANDER, "netherite").at(-3, 1, 4, 5),
					of("BuilderJuno", WANDER, "builder").at(20, 1, 1, 12), of("BuilderSable", WANDER, "builder").at(30, 1, -1, 12),
					of("FarmerWren", WANDER, "farmer").at(-20, 1, 1, 10), of("FarmerOak", WANDER, "farmer").at(-32, 1, -1, 10), of("FarmerLil", WANDER, "farmer").at(-1, 1, 26, 10),
					of("WarriorKade", GUARD, "diamond").at(55, 1, 0, 5), of("WarriorReva", GUARD, "diamond").at(0, 1, -50, 8), of("WarriorMoss", GUARD, "diamond").at(1, 1, 46, 8))),
			new Place(Landmark.LAKEREK_TEMPLE, "temple", List.of("Lakerek is resting", "do not ring the bell", "he hears everything in here"), List.of(
					known("Lakerek", BOSS, "mace").at(0, 6, -21, 0), known("Mxsterwu", GUARD, "diamond").at(5, 5, 12, 5),
					of("TempleAcolyte", WANDER, "farmer").at(-6, 5, 4, 7), of("TempleWarden", GUARD, "diamond#e0c060").at(3, 4, 32, 5))),
			new Place(Landmark.CITY_OF_GODS, "gods", List.of("we were here on day one", "you are a guest here", "do not go past the city", "mind the edge, it is a long way down", "the first generation remembers"), List.of(
					known("Serpentbound333", GUARD, "netherite").at(0, 1, 12, 5), known("Firestar2008", WANDER, "netherite").at(14, 1, 4, 10),
					known("GeeGeeGamer", WANDER, "netherite").at(-14, 1, 2, 10), known("Nitenly", GUARD, "netherite").at(0, 1, 42, 14),
					of("FarBuilderIda", WANDER, "builder").at(42, 1, 6, 14), of("FarBuilderSol", WANDER, "builder").at(-42, 1, 0, 14),
					of("FarWarriorBryn", GUARD, "diamond").at(2, 1, 100, 6), of("FarWarriorOke", GUARD, "diamond").at(-2, 1, 100, 6),
					of("FarFarmerTess", WANDER, "farmer").at(0, 1, 62, 16), of("FarWatcher", GUARD, "netherite").at(80, 1, 2, 14))),
			new Place(Landmark.PIRATE_COVE, "pirates", List.of("all hail King Jaden", "that ship is not for sale", "hands off the treasure", "storm's coming"), List.of(
					known("Jaden_MAN", GUARD, "netherite").at(0, 7, 52, 3), of("PirateFinn", GUARD, SEA).at(6, 7, 52, 4), of("PirateMorgan", GUARD, SEA).at(4, 5, 8, 12),
					of("PirateSalt", WANDER, SEA).at(-6, 5, 4, 12), of("PirateRook", WANDER, SEA).at(0, 4, 34, 6), of("PirateCoral", WANDER, SEA).at(8, 5, -8, 12))),
			new Place(Landmark.OBSERVATORY, "stargazers", List.of("the sky blinked last night", "nothing up there but islands", "mind the ladder"), List.of(
					of("Astra", WANDER, "trader").at(0, 1, 11, 5), of("Corvin", WANDER, "iron").at(3, 1, 0, 4), of("Lumen", WANDER, "none").at(-10, 1, 4, 5))),
			new Place(Landmark.THRESHOLD, "gatekeepers", List.of("past here nothing is normal", "last gate before the wall", "come back in one piece"), List.of(
					of("GateSol", GUARD, "diamond").at(-10, 1, 3, 6), of("GateIda", GUARD, "diamond").at(-10, 1, -4, 6), of("Pilgrim", WANDER, "none").at(-14, 1, 0, 6))),
			new Place(Landmark.DROWNED_GARDEN, "divers", List.of("don't lean on the glass", "it's quiet down here", "who waters these?"), List.of(
					of("DiverLena", WANDER, "iron#2f8a8a").at(3, 1, -4, 8), of("DiverOtis", WANDER, "iron#2f8a8a").at(-4, 1, 4, 8), of("Gardener", WANDER, "farmer").at(5, 1, 6, 8))),
			new Place(Landmark.FROSTSPIRE, "mist", List.of("keep the fires lit", "how did you find us?", "nobody comes this far"), List.of(
					of("FrostEira", GUARD, MIST).at(4, 1, 12, 8), of("FrostHalden", GUARD, MIST).at(-6, 1, 10, 8), of("FrostYrsa", WANDER, MIST).at(2, 1, 16, 8), of("FrostBram", WANDER, MIST).at(-3, 1, 6, 6))),
			new Place(Landmark.SKY_HARBOR, "sky", List.of("next ship's late", "hold on to your hat", "it's a long way down"), List.of(
					of("CaptainWisp", GUARD, "diamond#d8b04a").at(4, 1, 4, 8), of("DeckhandJem", WANDER, "iron#d8b04a").at(-5, 1, 3, 8), of("DeckhandVik", WANDER, "iron#d8b04a").at(3, 1, -5, 8), of("Stowaway", NEWBIE, "none").at(-3, 1, -6, 8))),
			new Place(Landmark.EMBER_KEEP, "ember", List.of("the castle has no king", "you fell a long way", "keep your voice low"), List.of(
					of("CastleMorn", GUARD, "netherite").at(4, 1, 5, 6), of("CastleDusk", GUARD, "netherite").at(-4, 1, 5, 6), of("CastleFen", WANDER, "iron").at(0, 1, 8, 6))),
			new Place(Landmark.LAST_CITY, "lastcity", List.of("we stopped counting blocks", "nobody remembers who built it", "stay on the bridges"), List.of(
					known("PrinceZam", GUARD, "netherite").at(3, 1, 3, 5), known("ManePear", GUARD, "netherite").at(-4, 1, 3, 7), known("FlameFrags", GUARD, "netherite").at(4, 1, -5, 7),
					of("LastElder", WANDER, "trader").at(-5, 1, -4, 8), of("LastScout", WANDER, "diamond").at(6, 1, 0, 8))),
			new Place(null, "orbitals", List.of("do not stand under it", "it takes one arrow", "we are not aiming at you. yet"), List.of(
					known("Wemmbu", GUARD, "netherite").at(1, 1, 2, 3), known("eggchan", WANDER, "netherite").at(-1, 1, 2, 3))));

	private static final List<String> TALK = List.of("anyone selling food?", "this map is huge", "did you hear that?", "I'm so lost", "brb", "lag?", "who took my pickaxe", "nice day out", "anyone been to the Far Lands?",
			"don't trust anyone at spawn", "I had a base here once", "stay on the road at night");
	private static final List<String> NEW = List.of("which way is Capital City?", "RUN, WITHER", "does anyone have food", "take the obsidian road out", "I just joined, what is happening", "how do I get out of spawn", "please don't kill me");
	private static final List<String> ROB = List.of("nobody leaves spawn rich", "easy money", "check his pockets", "somebody's coming");

	private static final Crowd ROAD = new Crowd("road", List.of(WANDER, WANDER, GUARD, WANDER), List.of("iron", "none", "diamond", "builder", "farmer", "trader"), TALK);
	private static final Crowd NEWCOMERS = new Crowd("newcomers", List.of(NEWBIE), List.of("none"), NEW);
	private static final Crowd BANDITS = new Crowd("bandits", List.of(BANDIT), List.of(THUG, "iron", "none"), ROB);
	private static final Crowd CLIMBERS = new Crowd("climbers", List.of(WANDER), List.of("iron", "builder", "diamond"), List.of("don't look down", "one more peak", "who builds up here?", "lost my horse on that ledge"));
	private static final Crowd SAILORS = new Crowd("sailors", List.of(WANDER, GUARD), List.of(SEA, "iron"), List.of("all hail King Jaden", "seen any land?", "fish aren't biting", "watch the deep part"));
	private static final Crowd FROST = new Crowd("mist", List.of(WANDER, GUARD), List.of(MIST), List.of("keep the fires lit", "can't see a thing in this", "nobody comes this far"));
	private static final Crowd FARLANDERS = new Crowd("farlanders", List.of(GUARD, WANDER, WANDER), List.of("diamond", "builder", "farmer", "iron", "netherite"), List.of("warriors, to the wall", "the ground's wrong here", "I walked here. took a year", "don't fall in", "the City of Gods is further out"));
	private static final Crowd SPOKE = new Crowd("null", List.of(GUARD, WANDER), List.of("netherite#1a1026", "diamond#1a1026"), List.of("NULL is watching", "wrong door", "you are inside the line"));
	private static final Crowd NETHER = new Crowd("nether", List.of(GUARD, WANDER), List.of("gold", "diamond#7a1c1c", "iron#7a1c1c"), List.of("the Nether Kingdom sees you", "stay off the roof", "wear gold, trust me", "hot enough for you?"));
	private static final Crowd DEEP = new Crowd("under", List.of(WANDER, GUARD), List.of("iron#3a3a3a", "diamond#3a3a3a"), List.of("how did you get down here?", "there is no way back up", "keep your voice low"));
	private static final Crowd ENDERS = new Crowd("end", List.of(GUARD, WANDER), List.of("netherite#d9d3a0", "diamond#d9d3a0"), List.of("careful near the edge", "this is Spoke's land", "don't look at them", "elytra or walk"));
	private static final Crowd SKYFOLK = new Crowd("sky", List.of(WANDER, GUARD), List.of("iron#d8b04a", "diamond#d8b04a"), List.of("it's a long way down", "wind's good today", "next island over has a harbor"));

	private static final List<String> NAMES = List.of("Abel", "Brynn_", "CassMC", "Dovv", "EsmePlays", "Faro", "Gretaa", "Hugo_", "Isko", "Jory", "Kaia", "Larsy", "Mirek", "NadiaX", "Otto", "Petraa",
			"Quill", "Rhea", "Silas_", "Tessie", "Umar", "Veraa", "Wade", "Xeno", "Yarrow", "Zeke", "MossyBen", "pixelpim", "OakLeaf", "CobbleKid", "JustJules", "NotARobin", "SirPlank", "TinyTorch", "BoatBoy_",
			"Sprucey", "LunaDigs", "CreeperCal", "Redd", "BlueFox", "Mango_", "HayBale", "RailRae", "SaltyDan", "NoodleNed", "GravelGus", "TNTina", "WoolyWill", "EchoEve", "KelpKev");

	static String name(int i) {
		return NAMES.get(Math.floorMod(i, NAMES.size()));
	}

	static int names() {
		return NAMES.size();
	}

	/** Who is about at a spot. */
	static Crowd crowd(Level level, int x, int z, float roll) {
		if (level.dimension() == Level.NETHER) return NETHER;
		if (level.dimension() == Level.END) return ENDERS;
		if (level.dimension() == UnstableUniverse.UNDERWORLD) return DEEP;
		if (level.dimension() == UnstableUniverse.SKY) return SKYFOLK;
		Zone zone = Regions.zoneAt(x, z);
		if (zone == Zone.VANILLA) {
			if (Math.max(Math.abs(x), Math.abs(z)) > 10_000) return roll < 0.2 ? BANDITS : ROAD;
			return roll < 0.35 ? NEWCOMERS : roll < 0.65 ? BANDITS : ROAD;
		}
		return switch (zone) {
			case AMPLIFIED -> CLIMBERS;
			case GREAT_SEA -> SAILORS;
			case MIST -> FROST;
			case SPOKE_FLOWERFIELD, SPOKE_WARTSFIELD -> SPOKE;
			default -> roll < 0.12 ? BANDITS : FARLANDERS;
		};
	}
}
