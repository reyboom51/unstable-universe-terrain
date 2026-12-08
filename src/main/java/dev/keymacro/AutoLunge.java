package dev.keymacro;

import dev.keymacro.mixin.GameModeInvoker;
import dev.keymacro.mixin.MinecraftInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.Optional;

/**
 * Auto lunge (attribute swap): you hold a fast item (the "carrier", e.g. empty hand or a sword).
 * When the attack bar is full, in ONE tick: select the spear, jab (which triggers Lunge), then select
 * the carrier again. The attack bar refills at the carrier's speed, while the jab uses the spear's Lunge.
 */
public final class AutoLunge {
	private AutoLunge() {}

	/** Tries one lunge. Returns true if it fired. */
	public static boolean tryLunge(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null || mc.gameMode == null || mc.screen != null) return false;
		if (player.isUsingItem() || player.isSpectator()) return false;
		if (!player.getAbilities().instabuild && player.getFoodData().getFoodLevel() <= 6) return false; // Lunge needs food > 6
		if (player.getAttackStrengthScale(0.0F) < 1.0F) return false; // wait for a full attack bar

		Inventory inv = player.getInventory();
		int carrier = inv.getSelectedSlot();
		int fixedCarrier = KeyMacroConfig.INSTANCE.lungeCarrierSlot;
		if (fixedCarrier >= 1 && fixedCarrier <= 9) carrier = fixedCarrier - 1;

		int spear = findSpear(mc, inv);
		if (spear < 0) {
			player.displayClientMessage(net.minecraft.network.chat.Component.translatable("keymacro.lunge.nospear"), true);
			return false;
		}
		if (carrier == spear) {
			// Holding the spear itself: use an empty hotbar slot as the carrier (fastest refill).
			int empty = firstEmpty(inv);
			if (empty < 0) return false;
			carrier = empty;
		}

		MinecraftInvoker mci = (MinecraftInvoker) mc;
		GameModeInvoker gm = (GameModeInvoker) mc.gameMode;

		// Make sure the server knows we're on the carrier first.
		inv.setSelectedSlot(carrier);
		gm.keymacro$ensureHasSentCarriedItem();

		// Spear, jab (sends the spear slot, then the attack + lunge), back to carrier - all this tick.
		inv.setSelectedSlot(spear);
		boolean ok = mci.keymacro$startAttack();
		inv.setSelectedSlot(carrier);
		gm.keymacro$ensureHasSentCarriedItem();
		return ok;
	}

	/** Fixed slot from config, else the hotbar spear with the highest Lunge, else any spear. */
	private static int findSpear(Minecraft mc, Inventory inv) {
		int fixed = KeyMacroConfig.INSTANCE.lungeSpearSlot;
		if (fixed >= 1 && fixed <= 9) return fixed - 1;

		Optional<Holder.Reference<Enchantment>> lunge = mc.level.registryAccess()
				.lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.LUNGE);
		int best = -1;
		int bestLevel = -1;
		for (int i = 0; i < 9; i++) {
			ItemStack stack = inv.getItem(i);
			if (stack.isEmpty() || !stack.has(DataComponents.PIERCING_WEAPON)) continue;
			int level = lunge.map(h -> EnchantmentHelper.getItemEnchantmentLevel(h, stack)).orElse(0);
			if (level > bestLevel) {
				bestLevel = level;
				best = i;
			}
		}
		return best;
	}

	private static int firstEmpty(Inventory inv) {
		for (int i = 0; i < 9; i++) {
			if (inv.getItem(i).isEmpty()) return i;
		}
		return -1;
	}
}
