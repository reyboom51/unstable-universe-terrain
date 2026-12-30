package dev.unstable.universe.people;

import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;

/** What a bot wears and how hard it hits. A gear name is a material, optionally with a coat colour: "iron#802020". */
final class Gear {
	private Gear() {}

	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	private static final Item[] CHAIN = {Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS};
	private static final Item[] GOLD = {Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS};
	private static final Item[] IRON = {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS};
	private static final Item[] DIAMOND = {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS};
	private static final Item[] NETHERITE = {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};

	/** Dresses a bot. Returns the damage of its weapon. */
	static float dress(Bot bot, String gear, RandomSource random) {
		int hash = gear.indexOf('#');
		int coat = hash < 0 ? -1 : Integer.parseInt(gear.substring(hash + 1), 16);
		String kind = hash < 0 ? gear : gear.substring(0, hash);
		float damage;
		switch (kind) {
			case "none" -> {
				Item[] tools = {Items.AIR, Items.AIR, Items.WOODEN_SWORD, Items.STONE_PICKAXE, Items.OAK_LOG, Items.STONE_AXE, Items.DIRT, Items.BREAD};
				Item tool = tools[random.nextInt(tools.length)];
				hold(bot, tool, false);
				if (random.nextInt(3) == 0) armor(bot, LEATHER, 0.3f, false, random);
				damage = tool == Items.WOODEN_SWORD || tool == Items.STONE_PICKAXE ? 4 : tool == Items.STONE_AXE ? 6 : 1;
			}
			case "farmer" -> {
				hold(bot, random.nextBoolean() ? Items.IRON_HOE : Items.WHEAT, false);
				damage = 3;
			}
			case "builder" -> {
				Item[] tools = {Items.IRON_AXE, Items.SPRUCE_PLANKS, Items.IRON_PICKAXE, Items.STONE_BRICKS};
				hold(bot, tools[random.nextInt(tools.length)], false);
				damage = 4;
			}
			case "trader" -> {
				hold(bot, random.nextBoolean() ? Items.EMERALD : Items.WRITABLE_BOOK, false);
				damage = 2;
			}
			case "gold" -> {
				armor(bot, GOLD, 0.8f, false, random);
				hold(bot, random.nextBoolean() ? Items.GOLDEN_SWORD : Items.CROSSBOW, false);
				damage = 5;
			}
			case "iron" -> {
				armor(bot, random.nextInt(3) == 0 ? CHAIN : IRON, 0.75f, false, random);
				hold(bot, random.nextInt(3) == 0 ? Items.IRON_AXE : Items.IRON_SWORD, false);
				damage = 6;
			}
			case "diamond" -> {
				armor(bot, DIAMOND, 0.92f, random.nextBoolean(), random);
				hold(bot, random.nextInt(4) == 0 ? Items.DIAMOND_AXE : Items.DIAMOND_SWORD, true);
				damage = 7;
			}
			case "mace" -> {
				armor(bot, NETHERITE, 1, true, random);
				hold(bot, Items.MACE, true);
				damage = 8;
			}
			default -> {
				armor(bot, NETHERITE, 1, true, random);
				hold(bot, random.nextInt(4) == 0 ? Items.NETHERITE_AXE : Items.NETHERITE_SWORD, true);
				damage = 8;
			}
		}
		if (coat >= 0) {
			for (int i : new int[] {1, kind.equals("iron") || kind.equals("gold") ? 0 : 1}) {
				ItemStack piece = new ItemStack(LEATHER[i]);
				piece.set(DataComponents.DYED_COLOR, new DyedItemColor(coat));
				bot.setItemSlot(ARMOR[i], piece);
			}
		}
		return damage;
	}

	private static void armor(Bot bot, Item[] set, float chance, boolean glint, RandomSource random) {
		for (int i = 0; i < 4; i++) if (random.nextFloat() < chance) bot.setItemSlot(ARMOR[i], stack(set[i], glint));
	}

	private static void hold(Bot bot, Item item, boolean glint) {
		if (item != Items.AIR) bot.setItemSlot(EquipmentSlot.MAINHAND, stack(item, glint));
	}

	private static ItemStack stack(Item item, boolean glint) {
		ItemStack out = new ItemStack(item);
		if (glint) out.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		return out;
	}
}
