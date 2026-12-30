package dev.unstable.universe.gen;

import java.util.Locale;
import java.util.function.ToIntFunction;

import dev.unstable.universe.Settings;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The big builds. Each is a pure function from an offset to a block, so every chunk can place its own share
 * without knowing about its neighbours. Heights are absolute.
 */
public enum Landmark {
	OBSERVATORY("overworld", 2400, -2400, 60, 30, 135, 0, 93, 12, "The Observatory", "A stargazer's tower near spawn") {
		@Override
		BlockState at(int dx, int y, int dz) {
			int base = 92, h = y - base;
			double d = Math.hypot(dx, dz);
			if (h < 0) return mound(d, h, 15, Blocks.GRASS_BLOCK, Blocks.DIRT);
			if (h == 0) return d <= 15 ? s((dx + dz) % 2 == 0 ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE) : null;
			if (h <= 24) {
				BlockState t = tower(dx, h, dz, 7, 24, Blocks.STONE_BRICKS, Blocks.DARK_OAK_PLANKS);
				if (t != null) {
					if (t.isAir() && h % 8 >= 1 && h % 8 <= 3 && d > 5.2 && dx < 3 && dz < 0) return s(Blocks.BOOKSHELF);
					return t;
				}
				return d <= 15 ? AIR : null;
			}
			// A copper dome with an open slit, and the telescope pointing out of it.
			double dome = Math.sqrt(dx * dx + dz * dz + (h - 25) * (h - 25));
			boolean slit = Math.abs(dz) <= 1 && dx < 0;
			double along = -dx * 0.7071 + (h - 27) * 0.7071, off = Math.abs(dx * 0.7071 + (h - 27) * 0.7071);
			if (along > -3 && along < 15 && Math.hypot(off, dz) < 1.5) return s(along > 13 ? Blocks.TINTED_GLASS : Blocks.GOLD_BLOCK);
			if (dome <= 9.5 && dome > 8.4 && !slit) return s(Math.floorMod((int) Math.round(Math.atan2(dz, dx) * 4), 3) == 0
					? Blocks.WAXED_COPPER_BLOCK : Blocks.WAXED_OXIDIZED_COPPER);
			if (h == 25 && d <= 9.5 && d > 6) return s(Blocks.STONE_BRICKS);
			if (h == 25 && dx == 4 && dz == 4) return s(Blocks.CHEST);
			return d <= 15 ? AIR : null;
		}
	},
	THRESHOLD("overworld", Regions.FARLANDS - 300, 300, 38, 30, 165, -8, 77, 0, "The Threshold", "A gate facing the Far Lands wall") {
		@Override
		BlockState at(int dx, int y, int dz) {
			int base = 76, h = y - base;
			if (Math.abs(dx) <= 5) {
				double outer = Math.hypot(dz / 34.0, Math.max(0, h) / 88.0), inner = Math.hypot(dz / 24.0, Math.max(0, h) / 76.0);
				if (outer <= 1 && inner > 1) {
					if (inner < 1.07 && dx == 0) return s(Blocks.CRYING_OBSIDIAN);
					if (Math.abs(dx) == 5 && h > 0 && h % 9 == 4 && inner > 1.12 && outer < 0.93) return s(Blocks.SHROOMLIGHT);
					return s(Math.abs(dx) == 5 ? Blocks.DEEPSLATE_TILES : Blocks.POLISHED_DEEPSLATE);
				}
			}
			// A causeway under the arch, with an altar in the middle.
			if (Math.abs(dz) <= 4 && Math.abs(dx) <= 12) {
				if (h <= 0 && (h >= -3 || Math.abs(dx) % 6 <= 1 && Math.abs(dz) <= 2)) return s(Blocks.DEEPSLATE_BRICKS);
				if (h == 1 && dx == 0 && dz == 0) return s(Blocks.LODESTONE);
				if (h == 1 && dx == 0 && Math.abs(dz) == 2) return s(Blocks.CHEST);
				if (h == 1 && Math.abs(dz) == 4 && dx % 4 == 0) return s(Blocks.SOUL_LANTERN);
				if (h > 0 && h < 30) return AIR;
			}
			return null;
		}
	},
	DROWNED_GARDEN("overworld", 301_000, 500, 26, 8, 73, 5, 65, 0, "The Drowned Garden", "A glass dome on the floor of the Great Sea") {
		@Override
		BlockState at(int dx, int y, int dz) {
			int floor = 33;
			int m = Math.max(Math.abs(dx), Math.abs(dz));
			double d = Math.hypot(dx, dz);
			// The stair tower through the middle: walls two out, a ladder on the west side.
			if (m <= 2 && y > floor && y <= 72) {
				if (y == 72) return s(Blocks.PRISMARINE_BRICKS);
				boolean door = dx == 0 && dz == 2 && (y == floor + 1 || y == floor + 2 || y == 65 || y == 66);
				if (m == 2) return door ? AIR : s(y % 7 == 0 ? Blocks.SEA_LANTERN : Blocks.DARK_PRISMARINE);
				return dx == -1 && dz == 0 && y <= 68 ? ladder(Direction.EAST) : y == 64 && !(dx == -1 && dz == 0) ? s(Blocks.DARK_PRISMARINE) : AIR;
			}
			if (y == 64 && d <= 7) return s(d > 6 ? Blocks.DARK_PRISMARINE : Blocks.PRISMARINE_BRICKS);
			if (y == 65 && d <= 7 && d > 6 && (dx + dz) % 3 == 0) return s(Blocks.SEA_LANTERN);
			if (y >= 65) return null;
			if (y <= floor) {
				if (d > 23) return null;
				boolean path = Math.abs(dx) <= 1 || Math.abs(dz) <= 1;
				return y == floor ? s(d > 21.5 || path ? Blocks.PRISMARINE_BRICKS : Blocks.MOSS_BLOCK)
						: s(y > floor - 3 ? Blocks.DIRT : Blocks.PRISMARINE);
			}
			double r = Math.sqrt(dx * dx + dz * dz + (y - floor) * (y - floor));
			if (r > 23) return null;
			if (r > 21.8 && (y - floor) % 8 == 0 && (Math.abs(dx) <= 1 || Math.abs(dz) <= 1 || Math.abs(Math.abs(dx) - Math.abs(dz)) <= 1)) return s(Blocks.SEA_LANTERN);
			if (r > 21.8) return s(dx == 0 || dz == 0 || Math.abs(dx) == Math.abs(dz) || (y - floor) % 8 == 0 ? Blocks.PRISMARINE_BRICKS : Blocks.GLASS);
			// Four azalea trees and flowers round the tower.
			int tx = Math.abs(Math.abs(dx) - 10), tz = Math.abs(Math.abs(dz) - 10), h = y - floor;
			if (tx == 0 && tz == 0 && h <= 5) return s(Blocks.OAK_LOG);
			if (h >= 4 && tx * tx + tz * tz + (h - 6) * (h - 6) <= 8) return s((dx + y + dz) % 3 == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES)
					.setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
			if (h == 1 && Math.abs(dx) == 5 && dz == 5) return s(Blocks.CHEST);
			if (h == 1 && Math.abs(dx) > 1 && Math.abs(dz) > 1 && d < 21) {
				int f = Math.floorMod(dx * 7 + dz * 13, 9);
				if (f == 0) return s(Blocks.PINK_TULIP);
				if (f == 3) return s(Blocks.BLUE_ORCHID);
				if (f == 5) return s(Blocks.FERN);
			}
			return AIR;
		}
	},
	FROSTSPIRE("overworld", 1_000_600, 600, 66, 30, 188, 0, 99, 15, "Frostspire", "A twisted ice citadel in the Mist") {
		@Override
		BlockState at(int dx, int y, int dz) {
			int base = 98, h = y - base;
			double d = Math.hypot(dx, dz);
			if (h < 0) return mound(d, h, 24, Blocks.SNOW_BLOCK, Blocks.PACKED_ICE);
			if (h == 0) return d <= 24 ? s(d > 22 ? Blocks.BLUE_ICE : Blocks.SNOW_BLOCK) : null;
			// Four small turrets.
			int tx = Math.abs(dx) - 14, tz = Math.abs(dz) - 14;
			double td = Math.hypot(tx, tz), tr = h < 18 ? 3.4 : 3.4 * (30 - h) / 12.0;
			if (h <= 30 && td <= tr) return s(h == 14 ? Blocks.SEA_LANTERN : Blocks.PACKED_ICE);
			// Walls between the turrets, with a gate on the south side.
			int m = Math.max(Math.abs(dx), Math.abs(dz));
			boolean gate = dz == 14 && Math.abs(dx) <= 2 && h <= 5;
			if (m == 14 && h <= 9 && !gate) return s(h == 9 && (dx + dz) % 2 != 0 ? Blocks.AIR : h % 4 == 0 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE);
			if (h <= 88) {
				double r = 9 - 8 * Math.pow(h / 88.0, 1.3);
				if (d <= r + 0.5) {
					boolean inside = d <= r - 1 && h < 44;
					if (inside) {
						if (h % 11 == 0) return dx == 3 && dz == 0 ? ladder(Direction.WEST) : s(Blocks.SPRUCE_PLANKS);
						if (dx == 3 && dz == 0) return ladder(Direction.WEST);
						if (dx == 4 && dz == 0) return s(Blocks.PACKED_ICE);
						if (h == 34 && dx == -2 && dz == 0) return s(Blocks.CHEST);
						if (h % 11 == 1 && dx == -1 && Math.abs(dz) == 2) return s(Blocks.SOUL_LANTERN);
						return AIR;
					}
					if (dx == 0 && dz > 0 && h <= 3) return AIR;
					double twist = Math.atan2(dz, dx) + h * 0.12;
					return s(Math.floorMod((int) Math.floor(twist / (Math.PI / 3)), 2) == 0 ? Blocks.BLUE_ICE : h % 13 == 6 ? Blocks.SEA_LANTERN : Blocks.PACKED_ICE);
				}
			}
			return d <= 24 ? AIR : null;
		}
	},
	SKY_HARBOR("sky", 0, 0, 80, 120, 225, 0, 171, 12, "Sky Harbor", "Lighthouse and airship in the middle of the Sky") {
		@Override
		BlockState at(int dx, int y, int dz) {
			int base = 170, h = y - base;
			double d = Math.hypot(dx, dz);
			if (h <= 0) {
				double r = 26 * Math.sqrt(Math.max(0, 1 + h / 38.0)) + (h < 0 ? Noise.value2(330, dx / 4.0, dz / 4.0) * 4 - 3 : 0);
				if (d <= r) return h == 0 ? s(d > 24 || d < 9 ? Blocks.STONE_BRICKS : Noise.rand(332, dx, 0, dz) < 0.08 ? Blocks.MOSSY_COBBLESTONE : Blocks.GRASS_BLOCK)
						: s(h > -4 ? Blocks.DIRT : Blocks.STONE);
			}
			if (h > 0 && d <= 6) {
				BlockState t = tower(dx, h, dz, 4, 32, h / 6 % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.RED_CONCRETE, Blocks.SPRUCE_PLANKS);
				if (t != null) return t;
				if (h >= 33 && h <= 36 && d <= 3) return s(d < 2 ? Blocks.SEA_LANTERN : Blocks.GLASS);
				if (h == 37 && d <= 4) return s(Blocks.RED_CONCRETE);
			}
			if (h > 0 && h <= 2 && d <= 24 && d > 23 && dx < 20 && (dx + dz) % 3 == 0) return s(h == 1 ? Blocks.STONE_BRICK_WALL : Blocks.LANTERN);
			// The pier, then the airship moored at its end.
			if (dx > 20 && dx <= 47 && Math.abs(dz) <= 2) {
				if (h == 0) return s(Blocks.SPRUCE_PLANKS);
				if (h == 1 && Math.abs(dz) == 2) return s(Blocks.SPRUCE_FENCE);
				if (h == 2 && Math.abs(dz) == 2 && dx % 6 == 0) return s(Blocks.LANTERN);
			}
			int ax = dx - 53, az = dz;
			double hull = Math.sqrt(ax * ax / 36.0 + az * az / 256.0 + (h - 1) * (h - 1) / 25.0);
			if (h <= 1 && hull <= 1) {
				if (h == 1 && Math.abs(ax) == 2 && az == 10) return s(Blocks.CHEST);
				if (hull > 0.8 || h == 0) return s(h == 0 ? Blocks.SPRUCE_PLANKS : Blocks.DARK_OAK_PLANKS);
				return h == 1 ? null : AIR;
			}
			double balloon = Math.sqrt(ax * ax / 100.0 + az * az / 484.0 + (h - 24) * (h - 24) / 81.0);
			if (balloon <= 1 && balloon > 0.85) return s(Math.floorMod(az, 10) < 5 ? Blocks.ORANGE_WOOL : Blocks.WHITE_WOOL);
			if (h >= 1 && h <= 17 && Math.abs(ax) == 4 && Math.abs(az) == 7) return s(Blocks.SPRUCE_FENCE);
			return null;
		}
	},
	EMBER_KEEP("underworld", 400, 400, 34, 40, 175, 0, 97, 28, "Ember Keep", "A guarded fortress over a lava moat") {
		@Override
		BlockState at(int dx, int y, int dz) {
			int base = 96, h = y - base;
			double d = Math.hypot(dx, dz);
			int m = Math.max(Math.abs(dx), Math.abs(dz));
			if (h <= 0) {
				if (d > 33 * Math.sqrt(Math.max(0, 1 + h / 50.0))) return null;
				boolean bridge = Math.abs(dx) <= 2 && dz > 0;
				if (m >= 24 && m <= 27 && h > -3 && !bridge && d < 32) return s(Blocks.LAVA);
				return s(h == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS : h > -6 ? Blocks.BLACKSTONE : Blocks.BASALT);
			}
			// Corner towers.
			int cx = Math.abs(dx) - 19, cz = Math.abs(dz) - 19;
			double cd = Math.hypot(cx, cz);
			if (cd <= 4.5 && h <= 30) {
				if (h <= 24) return s(h % 8 == 5 && cd > 3.5 ? Blocks.SHROOMLIGHT : h % 5 == 0 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS);
				if (cd <= 4.5 - (h - 24) * 0.75) return s(Blocks.CRIMSON_HYPHAE);
			}
			boolean gate = dz == 19 && Math.abs(dx) <= 2 && h <= 6;
			if ((m == 19 || m == 18) && h <= 14 && !(dz >= 18 && Math.abs(dx) <= 2 && h <= 6) && !gate) {
				if (h == 14) return m == 19 && (dx + dz) % 2 == 0 ? s(Blocks.POLISHED_BLACKSTONE_BRICKS) : AIR;
				return s(Noise.rand(331, dx, h, dz) < 0.15 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS);
			}
			// The great hall.
			if (m <= 9) {
				BlockState hall = tower(dx, h, dz, 8, 40, Blocks.NETHER_BRICKS, Blocks.POLISHED_BLACKSTONE);
				if (hall != null) {
					if (h % 8 == 1 && h > 1 && dx == -4 && dz == 0) return s(Blocks.CHEST);
					if (h % 8 == 1 && Math.abs(dx) == 3 && Math.abs(dz) == 3) return s(Blocks.SOUL_LANTERN);
					return hall;
				}
			}
			return d <= 33 ? AIR : null;
		}
	},
	LAST_CITY("overworld", 12_811_000, 0, 104, 70, 250, 0, 141, 97, "The Last City", "A whole city hanging in the Grid") {
		private static final int BLOCK = 24;

		@Override
		BlockState at(int dx, int y, int dz) {
			int base = 140, h = y - base;
			double d = Math.hypot(dx, dz);
			if (h <= 0) {
				// A disc of rock, rough underneath, with a rim you can walk round.
				double r = 100 * Math.pow(Math.max(0, 1 + h / 62.0), 0.6) + (h < -2 ? Noise.value2(340, dx / 9.0, dz / 9.0) * 14 - 12 : 0);
				if (d > r) return null;
				if (h < 0) return s(h > -3 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE);
			}
			if (d > 100) return null;
			if (d > 95) return h == 0 ? s(Blocks.DEEPSLATE_TILES) : h == 1 && d > 99 ? s(Blocks.DEEPSLATE_TILE_WALL) : AIR;
			// The plaza: a floating heart over a ring of water.
			if (d <= 17) {
				if (h == 0) return s(d > 8 && d < 11 ? Blocks.WATER : d <= 4 ? Blocks.GOLD_BLOCK : Blocks.SMOOTH_QUARTZ);
				double heart = Math.abs(dx) * 1.6 + Math.abs(dz) * 1.6 + Math.abs(h - 18);
				if (heart <= 12) return s(heart > 10.5 ? Blocks.LIGHT_BLUE_STAINED_GLASS : Blocks.SEA_LANTERN);
				return AIR;
			}
			int cx = Math.floorDiv(dx + BLOCK / 2, BLOCK), cz = Math.floorDiv(dz + BLOCK / 2, BLOCK);
			int ix = dx - cx * BLOCK, iz = dz - cz * BLOCK;
			int m = Math.max(Math.abs(ix), Math.abs(iz));
			boolean street = m > 8;
			boolean fits = Math.hypot(cx * BLOCK, cz * BLOCK) < 82 && (cx != 0 || cz != 0);
			if (street || !fits) {
				if (h == 0) return s(m >= 11 ? Blocks.GRAY_CONCRETE : fits || street ? Blocks.STONE_BRICKS : Blocks.GRASS_BLOCK);
				if (Math.abs(ix) == 10 && Math.abs(iz) == 10 && h <= 5) return s(h == 5 ? Blocks.SEA_LANTERN : Blocks.POLISHED_BLACKSTONE_WALL);
				return AIR;
			}
			return building(cx, cz, ix, h, iz, m, d);
		}

		private static BlockState building(int cx, int cz, int ix, int h, int iz, int m, double d) {
			double kind = Noise.rand(341, cx, 0, cz);
			if (kind < 0.16) { // a park
				if (h == 0) return s(Blocks.GRASS_BLOCK);
				if (ix == 0 && iz == 0 && h <= 6) return s(Blocks.CHERRY_LOG);
				if (h >= 5 && ix * ix + iz * iz + (h - 7) * (h - 7) * 2 <= 22) return s(Blocks.CHERRY_LEAVES).setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
				return h == 1 && Math.floorMod(ix * 5 + iz * 3, 7) == 0 ? s(Blocks.PINK_PETALS) : AIR;
			}
			double centre = Math.max(0, 1 - Math.hypot(cx, cz) * BLOCK / 100);
			int floors = 3 + (int) (centre * 11 + Noise.rand(342, cx, 0, cz) * 5);
			int half = kind < 0.5 ? 8 : 7;
			// Tall buildings step in near the top.
			if (h > floors * 5 * 0.7 && floors > 7) half -= 2;
			int top = floors * 5;
			if (m > half || h > top + 1) return h == 0 ? s(Blocks.STONE_BRICKS) : m == 0 && h <= top + 9 && floors > 9 ? s(Blocks.LIGHTNING_ROD) : AIR;
			Block[][] styles = {{Blocks.WHITE_CONCRETE, Blocks.LIGHT_BLUE_STAINED_GLASS}, {Blocks.DEEPSLATE_TILES, Blocks.ORANGE_STAINED_GLASS},
					{Blocks.BRICKS, Blocks.GLASS}, {Blocks.CUT_COPPER, Blocks.LIME_STAINED_GLASS}, {Blocks.QUARTZ_BRICKS, Blocks.TINTED_GLASS}};
			Block[] style = styles[(int) (Noise.rand(343, cx, 0, cz) * styles.length)];
			if (h == top + 1) return m == half ? s(style[0]) : AIR;
			boolean slab = h % 5 == 0;
			if (m == half) {
				if (h >= 1 && h <= 3 && iz == half && Math.abs(ix) <= 1) return AIR;
				boolean pillar = Math.abs(ix) == Math.abs(iz) || Math.min(Math.abs(ix), Math.abs(iz)) % 4 == 3;
				return s(slab || pillar ? style[0] : style[1]);
			}
			if (ix == 0 && iz == -2 && h <= top) return s(style[0]); // the ladder's wall
			if (ix == 0 && iz == -1 && h >= 1 && h <= top) return ladder(Direction.SOUTH);
			if (slab) return s(ix % 4 == 0 && iz % 4 == 0 ? Blocks.OCHRE_FROGLIGHT : Blocks.SMOOTH_STONE);
			if (h == top - 4 && ix == 3 && iz == 3) return s(Blocks.CHEST);
			return AIR;
		}
	},
	CINDERCREST("overworld", 0, 0, 110, -20, 40, 0, 1, 9, "Spawn", "Cindercrest's keep, with a lava trap where new players land") {
		@Override
		BlockState at(int dx, int h, int dz) {
			return Towns.keep(dx, h, dz, true);
		}
	},
	OBSIDIAN_ROAD("overworld", -384, 0, 306, 3, -40, 5, 0, 1, 0, "The Obsidian Road", "From spawn to Capital City. Bandits work it") {
		@Override
		BlockState at(int dx, int h, int dz) {
			return Towns.road(dx, h, dz);
		}

		@Override
		public int base(ToIntFunction<Landmark> ground, int dx) {
			double t = Math.max(0, Math.min(1, (dx + 290) / 580.0));
			return (int) Math.round(ground.applyAsInt(CAPITAL_CITY) + (ground.applyAsInt(CINDERCREST) - ground.applyAsInt(CAPITAL_CITY)) * t);
		}
	},
	CAPITAL_CITY("overworld", -780, 0, 122, -20, 40, 80, 1, 0, "Capital City", "The biggest town near spawn") {
		@Override
		BlockState at(int dx, int h, int dz) {
			return Towns.town(dx, h, dz, 90, 0);
		}
	},
	BANDIT_CAMP("overworld", 420, 380, 48, -12, 30, 0, 1, 19, "Bandit Camp", "Walk in and they will want your things") {
		@Override
		BlockState at(int dx, int h, int dz) {
			return Towns.banditCamp(dx, h, dz);
		}
	},
	NORTHERN_COUNCIL("overworld", 0, -1500, 76, -20, 40, 0, 1, 34, "Northern Council", "The fortress the LAW runs") {
		@Override
		BlockState at(int dx, int h, int dz) {
			return Towns.keep(dx, h, dz, false);
		}
	},
	MERCHANT_CITY("overworld", 1600, 900, 100, -20, 40, -60, 1, 0, "Merchant City", "Stalls, traders and no refunds") {
		@Override
		BlockState at(int dx, int h, int dz) {
			return Towns.town(dx, h, dz, 68, 1);
		}
	},
	FAR_PEOPLE("overworld", Regions.FARLANDS - 420, -300, 94, -20, 40, 0, 1, 50, "Far Lands Civilization", "Builders, farmers and warriors at the foot of the wall") {
		@Override
		BlockState at(int dx, int h, int dz) {
			return Towns.farPeople(dx, h, dz);
		}
	},
	LAKEREK_TEMPLE("overworld", 12_590_000, 400, 56, 60, 115, 0, 74, 40, "Lakerek's Temple", "Ring the bell and he wakes up") {
		@Override
		BlockState at(int dx, int y, int dz) {
			return Towns.temple(dx, y - 70, dz);
		}
	},
	CITY_OF_GODS("overworld", 12_815_600, 0, 156, 60, 318, 0, 151, 104, "City of Gods", "Where the first generation of players lives") {
		@Override
		BlockState at(int dx, int y, int dz) {
			return Towns.cityOfGods(dx, y - 150, dz);
		}
	},
	PIRATE_COVE("overworld", 301_000, -700, 64, 30, 100, 0, 65, 38, "Pirate Cove", "An island and a ship in the Great Sea") {
		@Override
		BlockState at(int dx, int y, int dz) {
			return Towns.pirates(dx, y - 62, dz);
		}
	};

	static final BlockState AIR = Blocks.AIR.defaultBlockState();

	/** The generator mode of the dimension it stands in. */
	public final String mode;
	public final int x, z;
	private final int radius, radiusZ, minY, maxY;
	/** Where a teleport puts you, relative to x and z. */
	public final int arriveX, arriveY, arriveZ;
	public final String title, about;

	Landmark(String mode, int x, int z, int radius, int minY, int maxY, int arriveX, int arriveY, int arriveZ, String title, String about) {
		this(mode, x, z, radius, radius, minY, maxY, arriveX, arriveY, arriveZ, title, about);
	}

	Landmark(String mode, int x, int z, int radius, int radiusZ, int minY, int maxY, int arriveX, int arriveY, int arriveZ, String title, String about) {
		this.mode = mode;
		this.x = x;
		this.z = z;
		this.radius = radius;
		this.radiusZ = radiusZ;
		this.minY = minY;
		this.maxY = maxY;
		this.arriveX = arriveX;
		this.arriveY = arriveY;
		this.arriveZ = arriveZ;
		this.title = title;
		this.about = about;
	}

	/** The block at an offset, or null to leave the world as it is. */
	abstract BlockState at(int dx, int y, int dz);

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	static BlockState s(Block block) {
		return block.defaultBlockState();
	}

	static BlockState ladder(Direction facing) {
		return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, facing);
	}

	/** Marks blocks that only fill gaps, so a hill grows out of whatever land is already there. */
	private static final java.util.Set<Block> HILL = java.util.Set.of(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.SNOW_BLOCK, Blocks.PACKED_ICE);

	private static BlockState mound(double d, int h, int r, Block top, Block body) {
		double edge = r - h * 0.75;
		if (d > edge) return null;
		return s(d > edge - 0.75 || h == -1 ? top : body);
	}

	/** A round, hollow tower with floors every 8 blocks and a ladder on the east wall. Null outside it. */
	private static BlockState tower(int dx, int h, int dz, int r, int height, Block wall, Block floor) {
		double d = Math.hypot(dx, dz);
		if (d > r + 0.5 || h > height) return null;
		if (d > r - 0.5) {
			boolean door = h >= 1 && h <= 3 && Math.abs(dx) <= 0 && dz > 0;
			boolean window = h > 4 && h % 8 >= 3 && h % 8 <= 5 && (dx == 0 || dz == 0 && dx < 0);
			return door || window ? AIR : s(wall);
		}
		if (dx == r - 1 && dz == 0) return ladder(Direction.WEST);
		return h % 8 == 0 ? s(floor) : AIR;
	}

	private ResourceKey<LootTable> loot() {
		return switch (this) {
			case OBSERVATORY -> BuiltInLootTables.STRONGHOLD_LIBRARY;
			case THRESHOLD, SKY_HARBOR -> BuiltInLootTables.END_CITY_TREASURE;
			case DROWNED_GARDEN -> BuiltInLootTables.BURIED_TREASURE;
			case FROSTSPIRE -> BuiltInLootTables.ANCIENT_CITY;
			case LAST_CITY -> BuiltInLootTables.TRIAL_CHAMBERS_REWARD;
			case EMBER_KEEP -> BuiltInLootTables.BASTION_TREASURE;
			case CINDERCREST, NORTHERN_COUNCIL -> BuiltInLootTables.STRONGHOLD_CORRIDOR;
			case BANDIT_CAMP -> BuiltInLootTables.PILLAGER_OUTPOST;
			case OBSIDIAN_ROAD, CAPITAL_CITY, MERCHANT_CITY, FAR_PEOPLE -> BuiltInLootTables.VILLAGE_TOOLSMITH;
			case LAKEREK_TEMPLE, CITY_OF_GODS -> BuiltInLootTables.END_CITY_TREASURE;
			case PIRATE_COVE -> BuiltInLootTables.SHIPWRECK_TREASURE;
		};
	}

	private boolean touches(int bx, int bz) {
		return bx + 15 >= x - radius && bx <= x + radius && bz + 15 >= z - radiusZ && bz <= z + radiusZ;
	}

	/** Built on the land that is there, so its heights are counted from the ground instead of from zero. */
	public boolean grounded() {
		return minY < 0;
	}

	/** What to add to this build's heights at an offset. */
	public int base(ToIntFunction<Landmark> ground, int dx) {
		return grounded() ? ground.applyAsInt(this) : 0;
	}

	/** Which of the options switches it on. */
	public boolean enabled() {
		return Settings.on(this == CINDERCREST ? Settings.Option.CINDERCREST : Settings.Option.LANDMARKS);
	}

	/** Places the part of every landmark that falls inside this chunk. */
	static void placeAll(WorldGenLevel level, ChunkAccess chunk, String mode, ToIntFunction<Landmark> ground) {
		int bx = chunk.getPos().getMinBlockX(), bz = chunk.getPos().getMinBlockZ();
		for (Landmark mark : values()) {
			if (mark.enabled() && mark.mode.equals(mode) && mark.touches(bx, bz)) mark.place(level, bx, bz, ground);
			if (mark.enabled() && mark.grounded() && mark.mode.equals(mode) && mark.touches(bx - 8, bz - 8) | mark.touches(bx + 8, bz + 8) | mark.touches(bx - 8, bz + 8) | mark.touches(bx + 8, bz - 8)) mark.prune(level, bx, bz, ground);
		}
	}

	/** Trees from this chunk can lean into builds that neighbouring chunks have already placed. Cuts them back. */
	private void prune(WorldGenLevel level, int bx, int bz, ToIntFunction<Landmark> ground) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int px = Math.max(bx - 9, x - radius); px <= Math.min(bx + 24, x + radius); px++) {
			for (int pz = Math.max(bz - 9, z - radiusZ); pz <= Math.min(bz + 24, z + radiusZ); pz++) {
				if (px >= bx && px <= bx + 15 && pz >= bz && pz <= bz + 15) continue;
				int base = base(ground, px - x);
				for (int y = 0; y <= maxY; y++) {
					BlockState there = level.getBlockState(pos.set(px, y + base, pz));
					if (!there.is(BlockTags.LOGS) && !there.is(BlockTags.LEAVES) && !there.is(Blocks.VINE)) continue;
					BlockState state = at(px - x, y, pz - z);
					if (state != null && !there.is(state.getBlock())) level.setBlock(pos, state, 2);
				}
			}
		}
	}

	private void place(WorldGenLevel level, int bx, int bz, ToIntFunction<Landmark> ground) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int px = Math.max(bx, x - radius); px <= Math.min(bx + 15, x + radius); px++) {
			for (int pz = Math.max(bz, z - radiusZ); pz <= Math.min(bz + 15, z + radiusZ); pz++) {
				int base = base(ground, px - x);
				for (int y = minY; y <= maxY; y++) {
					BlockState state = at(px - x, y, pz - z);
					if (state == null) continue;
					pos.set(px, y + base, pz);
					if (grounded() && y < 0 && !state.is(Blocks.LAVA) && level.getBlockState(pos).isSolidRender() && !(this == CINDERCREST && y >= -7 && Math.abs(px - x) <= 7 && Math.abs(pz - z) <= 7)) continue;
					boolean hill = y < arriveY - 1 && HILL.contains(state.getBlock()) && (this == OBSERVATORY || this == FROSTSPIRE);
					if (hill && level.getBlockState(pos).isSolidRender()) continue;
					level.setBlock(pos, state, 2);
					if (state.is(Blocks.CHEST)) RandomizableContainer.setBlockEntityLootTable(level, level.getRandom(), pos.immutable(), loot());
				}
				if (this == EMBER_KEEP && pz == z && (px == x - 2 || px == x + 2 || px == x)) UnderworldGen.guard(level, px, 97, pz + 3);
			}
		}
	}
}
