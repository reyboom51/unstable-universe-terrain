package dev.unstable.universe.people;

/**
 * Someone a bot can be. Offsets are from the middle of their place and count heights from its ground;
 * people met on the road have none.
 */
record Person(String name, Role role, String gear, boolean known, int dx, int h, int dz, int wander) {
	enum Role {
		/** Just joined: has next to nothing, runs from trouble. */
		NEWBIE,
		/** Goes about their day and fights back. */
		WANDER,
		/** Like WANDER, but also defends the neighbours. */
		GUARD,
		/** Robs players and newcomers. */
		BANDIT,
		/** Cindercrest: kills newcomers, leaves players alone until they hit someone. */
		SOLDIER,
		/** Rests until the bell rings or someone hits them. */
		BOSS
	}

	Person at(int dx, int h, int dz, int wander) {
		return new Person(name, role, gear, known, dx, h, dz, wander);
	}

	/** Someone invented for this mod. */
	static Person of(String name, Role role, String gear) {
		return new Person(name, role, gear, false, 0, 1, 0, 8);
	}

	/** Someone from the series: the game shows the skin that belongs to this name. */
	static Person known(String name, Role role, String gear) {
		return new Person(name, role, gear, true, 0, 1, 0, 8);
	}
}
