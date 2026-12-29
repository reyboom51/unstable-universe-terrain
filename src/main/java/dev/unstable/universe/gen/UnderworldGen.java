package dev.unstable.universe.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The Underworld: the Nether's terrain with its roof torn open into jagged peaks,
 * blackstone and basalt spires, guarded towers, and only void beneath.
 */
public final class UnderworldGen {
	private UnderworldGen() {}

	static void shape(ChunkWriter w, long seed) {
		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				int x = w.baseX + lx, z = w.baseZ + lz;
				double base = Noise.fbm2(seed + 100, x / 50.0, z / 50.0, 3);
				double jag = Noise.value2(seed + 101, x / 7.0, z / 7.0);
				int cut = 62 + (int) (base * 50) + (jag > 0.7 ? (int) ((jag - 0.7) / 0.3 * 35) : 0);
				for (int y = Math.max(cut, w.minY); y < w.topY; y++) w.set(lx, y, lz, ChunkWriter.AIR);
				double sp = Noise.value2(seed + 102, x / 4.0, z / 4.0);
				if (sp > 0.93 && !UnderRegion.nearKeep(x, z, 80)) {
					int top = w.top(lx, lz);
					int h = 140 + (int) ((sp - 0.93) / 0.07 * 90);
					BlockState s = UnderRegion.at(x, z).spire.defaultBlockState();
					for (int y = Math.max(top, 40); y < Math.min(h, w.topY); y++) w.set(lx, y, lz, s);
				}
			}
		}
	}

	/** A guarded tower in roughly one chunk out of every 8 x 8. */
	static void decorate(WorldGenLevel level, ChunkAccess chunk) {
		int cx = chunk.getPos().x, cz = chunk.getPos().z;
		int cellX = Math.floorDiv(cx, 8), cellZ = Math.floorDiv(cz, 8);
		long seed = level.getSeed();
		int pick = (int) (Noise.rand(seed + 110, cellX, 0, cellZ) * 64);
		if (Math.floorMod(cx, 8) != pick / 8 || Math.floorMod(cz, 8) != pick % 8) return;

		int x0 = chunk.getPos().getMinBlockX() + 8, z0 = chunk.getPos().getMinBlockZ() + 8;
		int base = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x0, z0);
		if (base < 20 || base > 200) return;
		int height = 28 + (int) (Noise.rand(seed + 111, cellX, 1, cellZ) * 16);
		BlockState wall = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
		BlockState cracked = Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
		BlockState floor = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		int r = 4;
		for (int dy = -6; dy <= height + 1; dy++) {
			int y = base + dy;
			for (int dx = -r - 1; dx <= r + 1; dx++) {
				for (int dz = -r - 1; dz <= r + 1; dz++) {
					double d = Math.sqrt(dx * dx + dz * dz);
					BlockState s = null;
					if (dy == height + 1) {
						if (d > r - 0.5 && d <= r + 0.5 && (dx + dz) % 2 == 0) s = wall; // battlements
					} else if (d > r - 0.5 && d <= r + 0.5) {
						boolean window = dy > 2 && dy % 6 == 3 && (dx == 0 || dz == 0 && dx < 0); // the ladder hangs on the east wall
						boolean door = dy >= 0 && dy <= 1 && dx == 0 && dz == r;
						s = window || door ? ChunkWriterAir.AIR : (Noise.rand(seed, x0 + dx, y, z0 + dz) < 0.15 ? cracked : wall);
					} else if (d <= r - 0.5) {
						if (dy == -1 || dy == height || (dy > 0 && dy % 8 == 0 && !(dx == 3 && dz == 0))) s = floor;
						else if (dy >= 0) s = ChunkWriterAir.AIR;
						if (dy > 0 && dy <= height && dx == 3 && dz == 0) s = Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, net.minecraft.core.Direction.WEST);
					}
					if (s != null) level.setBlock(p.set(x0 + dx, y, z0 + dz), s, 2);
				}
			}
		}
		level.setBlock(p.set(x0, base + height + 1, z0), Blocks.SOUL_LANTERN.defaultBlockState(), 2);

		guard(level, x0 - 2, base + height + 1, z0);
		guard(level, x0 + 2, base + height + 1, z0);
	}

	/** A wither skeleton in enchanted diamond gear that never despawns. */
	static void guard(WorldGenLevel level, int x, int y, int z) {
		var enchants = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		Holder<Enchantment> protection = enchants.getOrThrow(Enchantments.PROTECTION);
		Holder<Enchantment> sharpness = enchants.getOrThrow(Enchantments.SHARPNESS);
		Mob guard = EntityType.WITHER_SKELETON.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
		if (guard == null) return;
		guard.snapTo(x + 0.5, y, z + 0.5, 0f, 0f);
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		ItemStack[] armor = {new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE),
				new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS)};
		for (int k = 0; k < 4; k++) {
			armor[k].enchant(protection, 2);
			guard.setItemSlot(slots[k], armor[k]);
		}
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		sword.enchant(sharpness, 1);
		guard.setItemSlot(EquipmentSlot.MAINHAND, sword);
		guard.setPersistenceRequired();
		level.addFreshEntity(guard);
	}

	/** Dresses every exposed surface in its region's blocks, after the vanilla Nether surface is in place. */
	static void paint(ChunkWriter w, long seed) {
		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				int x = w.baseX + lx, z = w.baseZ + lz;
				UnderRegion region = UnderRegion.at(x, z);
				boolean open = true;
				for (int y = w.topY - 1; y > w.minY; y--) {
					BlockState s = w.get(lx, y, lz);
					if (s.isAir()) {
						open = true;
						continue;
					}
					if (s.is(Blocks.LAVA)) {
						if (region == UnderRegion.FROST) w.set(lx, y, lz, Blocks.BLUE_ICE.defaultBlockState());
						open = false;
						continue;
					}
					if (!open) continue;
					open = false;
					if (s.is(region.spire)) continue;
					w.set(lx, y, lz, region.top.defaultBlockState());
					for (int i = 1; i <= 3; i++) {
						if (!w.get(lx, y - i, lz).isAir() && !w.get(lx, y - i, lz).is(Blocks.LAVA)) w.set(lx, y - i, lz, region.under.defaultBlockState());
					}
					if (y + 1 < w.topY) grow(w, seed, region, lx, y + 1, lz, x, z);
				}
			}
		}
	}

	private static void grow(ChunkWriter w, long seed, UnderRegion region, int lx, int y, int lz, int x, int z) {
		double r = Noise.rand(seed + 120, x, y, z);
		switch (region) {
			case FROST -> {
				if (r < 0.5) w.set(lx, y, lz, Blocks.SNOW.defaultBlockState());
			}
			case BLOOM -> {
				if (r < 0.3) w.set(lx, y, lz, Blocks.PINK_PETALS.defaultBlockState());
				else if (r < 0.36) w.set(lx, y, lz, Blocks.FLOWERING_AZALEA.defaultBlockState());
				else if (r < 0.45) w.set(lx, y, lz, Blocks.MOSS_CARPET.defaultBlockState());
			}
			case GEODE -> {
				if (r < 0.06) w.set(lx, y, lz, Blocks.AMETHYST_CLUSTER.defaultBlockState());
				else if (r < 0.065) w.set(lx, y - 1, lz, Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
			}
			case EMBER -> {
				if (r < 0.02) w.set(lx, y - 1, lz, Blocks.SHROOMLIGHT.defaultBlockState());
			}
			case SILENCE -> {
				if (r < 0.03) w.set(lx, y, lz, Blocks.SOUL_LANTERN.defaultBlockState());
			}
			default -> {}
		}
	}

	private static final class ChunkWriterAir {
		static final BlockState AIR = Blocks.AIR.defaultBlockState();
	}
}
