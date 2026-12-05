package dev.unstable.universe.gen;

/** Small, fast, deterministic hash/value noise. Works fine at Farlands-scale coordinates. */
public final class Noise {
	private Noise() {}

	public static long hash(long seed, long x, long y, long z) {
		long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L);
		h ^= h >>> 33;
		h *= 0xff51afd7ed558ccdL;
		h ^= h >>> 33;
		h *= 0xc4ceb9fe1a85ec53L;
		h ^= h >>> 33;
		return h;
	}

	/** Uniform in [0, 1). */
	public static double rand(long seed, long x, long y, long z) {
		return (hash(seed, x, y, z) >>> 11) * 0x1.0p-53;
	}

	private static double smooth(double t) {
		return t * t * (3 - 2 * t);
	}

	private static double lerp(double a, double b, double t) {
		return a + (b - a) * t;
	}

	/** Value noise in [0, 1). */
	public static double value3(long seed, double x, double y, double z) {
		long x0 = (long) Math.floor(x), y0 = (long) Math.floor(y), z0 = (long) Math.floor(z);
		double fx = smooth(x - x0), fy = smooth(y - y0), fz = smooth(z - z0);
		double c000 = rand(seed, x0, y0, z0), c100 = rand(seed, x0 + 1, y0, z0);
		double c010 = rand(seed, x0, y0 + 1, z0), c110 = rand(seed, x0 + 1, y0 + 1, z0);
		double c001 = rand(seed, x0, y0, z0 + 1), c101 = rand(seed, x0 + 1, y0, z0 + 1);
		double c011 = rand(seed, x0, y0 + 1, z0 + 1), c111 = rand(seed, x0 + 1, y0 + 1, z0 + 1);
		double a = lerp(lerp(c000, c100, fx), lerp(c010, c110, fx), fy);
		double b = lerp(lerp(c001, c101, fx), lerp(c011, c111, fx), fy);
		return lerp(a, b, fz);
	}

	public static double value2(long seed, double x, double z) {
		long x0 = (long) Math.floor(x), z0 = (long) Math.floor(z);
		double fx = smooth(x - x0), fz = smooth(z - z0);
		double a = lerp(rand(seed, x0, 0, z0), rand(seed, x0 + 1, 0, z0), fx);
		double b = lerp(rand(seed, x0, 0, z0 + 1), rand(seed, x0 + 1, 0, z0 + 1), fx);
		return lerp(a, b, fz);
	}

	/** Fractal 2D noise in roughly [0, 1). */
	public static double fbm2(long seed, double x, double z, int octaves) {
		double sum = 0, amp = 1, norm = 0, f = 1;
		for (int i = 0; i < octaves; i++) {
			sum += value2(seed + i * 31L, x * f, z * f) * amp;
			norm += amp;
			amp *= 0.5;
			f *= 2;
		}
		return sum / norm;
	}

	public static double fbm3(long seed, double x, double y, double z, int octaves) {
		double sum = 0, amp = 1, norm = 0, f = 1;
		for (int i = 0; i < octaves; i++) {
			sum += value3(seed + i * 31L, x * f, y * f, z * f) * amp;
			norm += amp;
			amp *= 0.5;
			f *= 2;
		}
		return sum / norm;
	}
}
