package dev.unstable.universe.gen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.serialization.Codec;

/** Which terrains are switched off in a world. Stored in the world preset as a "disabled" list of terrain ids. */
public final class Toggles {
	public enum Terrain {
		AMPLIFIED, GREAT_SEA, MIST, FARLANDS, UNDERWORLD;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final Toggles ALL_ON = new Toggles(0);
	public static final Codec<Toggles> CODEC = Codec.STRING.listOf().xmap(Toggles::fromIds, Toggles::disabledIds);

	private final int disabledMask;

	private Toggles(int disabledMask) {
		this.disabledMask = disabledMask;
	}

	public static Toggles fromIds(List<String> ids) {
		int mask = 0;
		for (String id : ids) {
			for (Terrain t : Terrain.values()) {
				if (t.id().equals(id.toLowerCase(Locale.ROOT))) mask |= 1 << t.ordinal();
			}
		}
		return mask == 0 ? ALL_ON : new Toggles(mask);
	}

	public List<String> disabledIds() {
		List<String> out = new ArrayList<>();
		for (Terrain t : Terrain.values()) {
			if (!isOn(t)) out.add(t.id());
		}
		return out;
	}

	public boolean isOn(Terrain t) {
		return (disabledMask & (1 << t.ordinal())) == 0;
	}

	/** Whether a region is generated in this world. Vanilla is always on. */
	public boolean allows(Zone zone) {
		return switch (zone) {
			case VANILLA -> true;
			case AMPLIFIED -> isOn(Terrain.AMPLIFIED);
			case GREAT_SEA -> isOn(Terrain.GREAT_SEA);
			case MIST -> isOn(Terrain.MIST);
			default -> isOn(Terrain.FARLANDS);
		};
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Toggles t && t.disabledMask == disabledMask;
	}

	@Override
	public int hashCode() {
		return disabledMask;
	}
}
