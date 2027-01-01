package dev.unstable.universe.gen;

import dev.unstable.universe.Settings;
import dev.unstable.universe.Settings.Option;

/**
 * Where each region of the Unstable world sits.
 *
 * Farlands: east (+X) and south (+Z), starting at 12,550,821 like Beta's Far Lands.
 * Spokelands: north (-Z) and west (-X), from the same distance.
 * Amplified belt from 62,000, the Great Sea at 300,000, the Mist at 1,000,000 (square rings around 0,0).
 */
public final class Regions {
	private Regions() {}

	public static final int FARLANDS = 12_550_821;
	public static final int AMPLIFIED_START = 62_000;
	public static final int GREAT_SEA_START = 300_000;
	public static final int GREAT_SEA_WIDTH = 2_000;
	public static final int SHORE = 96;
	public static final int MIST_START = 1_000_000;
	public static final int MIST_END = 1_050_000;

	/** Zone start distances along the Farlands axis. */
	private static final int[] FAR_STARTS = {
			FARLANDS, 12_570_000, 12_575_000, 12_580_000, 12_600_000, 12_630_000,
			12_640_000, 12_642_000, 12_650_000, 12_800_000, 12_802_100, 12_803_000,
			12_820_000, 12_840_000, 12_860_000, 12_880_000, 12_900_000, 12_920_000, 12_940_000};
	private static final Zone[] FAR_ZONES = {
			Zone.FAR_NORMAL, Zone.FAR_FLOATING, Zone.FAR_SPIKES, Zone.FAR_REPEATING, Zone.FAR_CHERRY, Zone.FAR_GRASSHILLS,
			Zone.FAR_SANDHILLS, Zone.FAR_SAND, Zone.FAR_GRASSCHUNKS, Zone.FAR_CHUNKS, Zone.FAR_DECAY, Zone.FAR_GRID,
			Zone.FAR_HIVE, Zone.FAR_CURTAINS, Zone.FAR_PRISM, Zone.FAR_OVERGROWTH, Zone.FAR_ROOTS, Zone.FAR_LABYRINTH, Zone.FAR_SHATTER};

	public static final int SPOKE_FLOWER_LEN = 50_000;
	public static final int SPOKE_WART_LEN = 50_000;

	public static Zone zoneAt(int x, int z) {
		if (x >= FARLANDS || z >= FARLANDS) {
			if (!Settings.on(Option.FAR_LANDS)) return Zone.VANILLA;
			int d = Math.max(x, z);
			Zone zone = FAR_ZONES[0];
			for (int i = 0; i < FAR_STARTS.length; i++) {
				if (d >= FAR_STARTS[i]) zone = FAR_ZONES[i];
			}
			return zone;
		}
		if (x <= -FARLANDS || z <= -FARLANDS) {
			if (!Settings.on(Option.SPOKELANDS)) return Zone.VANILLA;
			long d = Math.max(-(long) x, -(long) z) - FARLANDS;
			long period = SPOKE_FLOWER_LEN + SPOKE_WART_LEN;
			return (d % period) < SPOKE_FLOWER_LEN ? Zone.SPOKE_FLOWERFIELD : Zone.SPOKE_WARTSFIELD;
		}
		long cheb = Math.max(Math.abs((long) x), Math.abs((long) z));
		if (cheb >= MIST_START && cheb < MIST_END && Settings.on(Option.MIST)) return Zone.MIST;
		if (cheb >= GREAT_SEA_START && cheb < GREAT_SEA_START + GREAT_SEA_WIDTH && Settings.on(Option.GREAT_SEA)) return Zone.GREAT_SEA;
		if (cheb >= AMPLIFIED_START && cheb < GREAT_SEA_START && Settings.on(Option.AMPLIFIED)) return Zone.AMPLIFIED;
		return Zone.VANILLA;
	}

	/** 0 at a Great Sea shore line, 1 once SHORE blocks inside the sea. */
	public static double seaDepthFactor(int x, int z) {
		long cheb = Math.max(Math.abs((long) x), Math.abs((long) z));
		long in = Math.min(cheb - GREAT_SEA_START, GREAT_SEA_START + GREAT_SEA_WIDTH - 1 - cheb);
		return Math.max(0, Math.min(1, in / (double) SHORE));
	}

	/** Amplification factor, easing in over the first 2,000 blocks of the belt. */
	public static double amplifyFactor(int x, int z) {
		long cheb = Math.max(Math.abs((long) x), Math.abs((long) z));
		long in = Math.min(cheb - AMPLIFIED_START, GREAT_SEA_START - 1 - cheb);
		double t = Math.max(0, Math.min(1, in / 2000.0));
		return 1 + 1.6 * t;
	}

	/** A start position for each zone, for /unstable tp. Returns {x, z}. */
	public static int[] startOf(Zone zone) {
		for (int i = 0; i < FAR_ZONES.length; i++) {
			if (FAR_ZONES[i] == zone) return new int[] {FAR_STARTS[i] + 200, 0};
		}
		return switch (zone) {
			case SPOKE_FLOWERFIELD -> new int[] {0, -FARLANDS - 200};
			case SPOKE_WARTSFIELD -> new int[] {0, -FARLANDS - SPOKE_FLOWER_LEN - 200};
			case GREAT_SEA -> new int[] {GREAT_SEA_START + GREAT_SEA_WIDTH / 2, 0};
			case AMPLIFIED -> new int[] {AMPLIFIED_START + 3000, 0};
			case MIST -> new int[] {MIST_START + 500, 0};
			default -> new int[] {0, 0};
		};
	}
}
