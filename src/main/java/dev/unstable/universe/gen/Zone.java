package dev.unstable.universe.gen;

import java.util.Locale;

/** Every region of the Unstable world. "Full" zones are generated entirely by this mod. */
public enum Zone {
	VANILLA(false),
	AMPLIFIED(false),
	GREAT_SEA(false),
	MIST(false),
	FAR_NORMAL(true),
	FAR_FLOATING(true),
	FAR_SPIKES(true),
	FAR_REPEATING(true),
	FAR_CHERRY(true),
	FAR_GRASSHILLS(true),
	FAR_SANDHILLS(true),
	FAR_SAND(true),
	FAR_GRASSCHUNKS(true),
	FAR_CHUNKS(true),
	FAR_DECAY(true),
	FAR_GRID(true),
	SPOKE_FLOWERFIELD(true),
	SPOKE_WARTSFIELD(true);

	public final boolean full;

	Zone(boolean full) {
		this.full = full;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
