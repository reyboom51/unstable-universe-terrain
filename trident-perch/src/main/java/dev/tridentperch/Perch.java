package dev.tridentperch;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Makes the shaft of a stuck trident solid from above. It is a one-way platform: players land on it and walk along
 * its slope, but can jump up through it and are never trapped by it.
 */
public final class Perch {
	/** Shaft length behind the entity position and half its thickness, from the vanilla trident model (27 and 0.5 pixels). */
	private static final double LENGTH = 27.0 / 16.0;
	private static final double RADIUS = 0.5 / 16.0;
	/** Steeper than this and the shaft counts as a pole: you stand on its highest point under you. */
	private static final double STEEP = 1.2;
	private static final double SNAP_DOWN = 0.35;
	/** The client's copy of the trident is rotated in 1.4 degree steps, so its shaft can sit slightly off the server's. */
	private static final double TOLERANCE = 0.05;

	private Perch() {
	}

	/** Takes the movement that blocks allow and stops it on any trident shaft in the way. */
	public static Vec3 collide(Player player, Vec3 wanted, Vec3 allowed) {
		if (wanted.y > 0) return allowed;
		AABB box = player.getBoundingBox();
		List<ThrownTrident> tridents = near(player, box.expandTowards(allowed));
		if (tridents.isEmpty()) return allowed;

		double step = player.maxUpStep();
		double horizontal = allowed.horizontalDistance();
		boolean hitFloor = allowed.y > wanted.y;
		boolean startedOn = player.onGround() && !Double.isNaN(surface(tridents, box, box.minY - TOLERANCE, box.minY + TOLERANCE));
		boolean on = startedOn;
		boolean landed = false;
		double feet = box.minY;
		int samples = Mth.clamp(Mth.ceil(horizontal / 0.2), 1, 50);
		for (int i = 1; i <= samples; i++) {
			double part = (double) i / samples;
			double target = box.minY + allowed.y * part;
			boolean canStep = on || player.onGround() && horizontal > 1.0E-4;
			double top = canStep ? feet + step : box.minY + allowed.y * (i - 1) / samples + TOLERANCE;
			double bottom = on && !hitFloor ? Math.min(target, feet - SNAP_DOWN) : target;
			double found = surface(tridents, box.move(allowed.x * part, 0, allowed.z * part), bottom, top);
			on = !Double.isNaN(found);
			if (on) {
				landed = true;
				feet = found;
			}
		}
		if (!landed) return allowed;

		Vec3 result = new Vec3(allowed.x, feet - box.minY, allowed.z);
		if (player.level().noCollision(player, box.move(result).deflate(1.0E-5))) return result;
		// No headroom further along the shaft: stay put rather than drop through it.
		return startedOn ? new Vec3(0, Math.max(allowed.y, 0), 0) : allowed;
	}

	/** Whether a shaft is under the player's feet, at most {@code drop} below, after moving sideways. */
	public static boolean hasShaftBelow(Player player, double dx, double dz, double drop) {
		AABB box = player.getBoundingBox().move(dx, 0, dz);
		return !Double.isNaN(surface(near(player, box), box, box.minY - drop - TOLERANCE, box.minY + player.maxUpStep()));
	}

	public static boolean isStandingOn(Player player, ThrownTrident trident) {
		AABB box = player.getBoundingBox();
		return !Double.isNaN(surface(List.of(trident), box, box.minY - 0.1, box.minY + 0.1));
	}

	private static List<ThrownTrident> near(Player player, AABB box) {
		return player.level().getEntitiesOfClass(ThrownTrident.class, box.inflate(LENGTH + 0.5), t -> t.isInGround() && !t.isNoPhysics());
	}

	/** Highest shaft surface under the box's footprint between two heights, or NaN. */
	private static double surface(List<ThrownTrident> tridents, AABB box, double bottom, double top) {
		double best = Double.NaN;
		for (ThrownTrident trident : tridents) {
			double y = surface(trident, box);
			if (y >= bottom && y <= top && !(y <= best)) best = y;
		}
		return best;
	}

	private static double surface(ThrownTrident trident, AABB box) {
		double pitch = trident.getXRot() * Mth.DEG_TO_RAD;
		double yaw = trident.getYRot() * Mth.DEG_TO_RAD;
		// From the prongs to the end of the handle, the way the vanilla renderer draws it.
		double dx = -Math.sin(yaw) * Math.cos(pitch) * LENGTH;
		double dy = -Math.sin(pitch) * LENGTH;
		double dz = -Math.cos(yaw) * Math.cos(pitch) * LENGTH;

		// The part of the shaft, as fractions of its length, that is inside the footprint.
		double from = 0;
		double to = 1;
		double[][] axes = {{trident.getX(), dx, box.minX, box.maxX}, {trident.getZ(), dz, box.minZ, box.maxZ}};
		for (double[] a : axes) {
			double min = a[2] - RADIUS;
			double max = a[3] + RADIUS;
			if (Math.abs(a[1]) < 1.0E-6) {
				if (a[0] < min || a[0] > max) return Double.NaN;
				continue;
			}
			double t1 = (min - a[0]) / a[1];
			double t2 = (max - a[0]) / a[1];
			from = Math.max(from, Math.min(t1, t2));
			to = Math.min(to, Math.max(t1, t2));
		}
		if (from > to) return Double.NaN;

		double flat = dx * dx + dz * dz;
		double at;
		double thickness;
		if (dy * dy > STEEP * STEEP * flat) {
			at = dy > 0 ? to : from;
			thickness = RADIUS;
		} else {
			// Under the middle of the player, so the feet touch the shaft instead of hovering over a slope.
			Vec3 center = box.getCenter();
			at = Mth.clamp(((center.x - trident.getX()) * dx + (center.z - trident.getZ()) * dz) / flat, from, to);
			thickness = RADIUS * LENGTH / Math.sqrt(flat);
		}
		return trident.getY() + dy * at + thickness;
	}
}
