package dev.snapshotrewind;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.world.item.ItemCooldowns;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The parts of a player that aren't in their save data: item cooldowns, statistics and advancements. */
record ProgressState(Map<Identifier, Integer> cooldowns, Object2IntMap<Stat<?>> stats, Map<Identifier, Set<String>> advancements) {

	static ProgressState of(ServerPlayer player) {
		ItemCooldowns itemCooldowns = player.getCooldowns();
		Map<Identifier, Integer> cooldowns = new HashMap<>();
		itemCooldowns.cooldowns.forEach((group, c) -> cooldowns.put(group, c.endTime() - itemCooldowns.tickCount));

		Map<Identifier, Set<String>> advancements = new HashMap<>();
		for (AdvancementHolder advancement : player.level().getServer().getAdvancements().getAllAdvancements()) {
			AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);
			if (!progress.hasProgress()) continue;
			Set<String> done = new HashSet<>();
			progress.getCompletedCriteria().forEach(done::add);
			advancements.put(advancement.id(), done);
		}
		return new ProgressState(cooldowns, new Object2IntOpenHashMap<>(player.getStats().stats), advancements);
	}

	void restore(ServerPlayer player) {
		ItemCooldowns itemCooldowns = player.getCooldowns();
		for (Identifier group : List.copyOf(itemCooldowns.cooldowns.keySet())) itemCooldowns.removeCooldown(group);
		cooldowns.forEach((group, ticks) -> {
			if (ticks > 0) itemCooldowns.addCooldown(group, ticks);
		});

		for (Stat<?> stat : List.copyOf(player.getStats().stats.keySet())) {
			player.getStats().setValue(player, stat, stats.getOrDefault(stat, 0));
		}

		for (AdvancementHolder advancement : player.level().getServer().getAdvancements().getAllAdvancements()) {
			AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);
			if (!progress.hasProgress()) continue;
			Set<String> before = advancements.getOrDefault(advancement.id(), Set.of());
			List<String> earnedSince = new ArrayList<>();
			for (String criterion : progress.getCompletedCriteria()) {
				if (!before.contains(criterion)) earnedSince.add(criterion);
			}
			for (String criterion : earnedSince) player.getAdvancements().revoke(advancement, criterion);
		}
	}
}
