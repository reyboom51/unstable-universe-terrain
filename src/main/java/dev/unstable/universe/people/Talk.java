package dev.unstable.universe.people;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Chat from the bots, and their answers to it. */
final class Talk {
	private Talk() {}

	private record Line(Bot who, String text, int at) {}

	private static final List<Line> waiting = new ArrayList<>();
	private static int now;

	static void say(Bot who, String text, int delay) {
		waiting.add(new Line(who, text, now + delay));
	}

	static void tick() {
		now++;
		for (int i = 0; i < waiting.size(); i++) {
			Line line = waiting.get(i);
			if (line.at > now) continue;
			waiting.remove(i--);
			if (!line.who.isAlive() || line.who.isRemoved()) continue;
			Component text = Component.translatable("chat.type.text", line.who.getDisplayName(), line.text);
			for (ServerPlayer p : line.who.world().players()) if (p.distanceToSqr(line.who) < 48 * 48) p.sendSystemMessage(text);
		}
	}

	static void clear() {
		waiting.clear();
	}

	/** Someone near a player who talks answers after a moment, as if typing. */
	static void heard(ServerPlayer player, String message) {
		String m = " " + message.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_ ]", "") + " ";
		Bot who = null;
		double best = 14 * 14;
		for (Bot b : Director.near(player.level(), player.position(), 32)) {
			if (m.contains(b.who.name().toLowerCase(Locale.ROOT))) {
				who = b;
				break;
			}
			if (b.distanceToSqr(player) < best) {
				best = b.distanceToSqr(player);
				who = b;
			}
		}
		if (who == null || who.doomed) return;
		String answer = answer(who, player, m);
		if (answer != null) say(who, answer, 25 + answer.length());
	}

	private static boolean any(String m, String... words) {
		for (String w : words) if (m.contains(" " + w + " ")) return true;
		return false;
	}

	private static String answer(Bot b, ServerPlayer player, String m) {
		boolean rude = b.who.role() == Person.Role.BANDIT || b.who.role() == Person.Role.SOLDIER;
		if (any(m, "follow", "come")) return b.ask(player, true) ? b.pick("ok, lead the way", "sure, coming", "right behind you") : b.pick("no", "I stay here", "not happening");
		if (any(m, "stop", "stay", "wait")) return b.ask(player, false) ? b.pick("ok, waiting here", "alright") : null;
		if (any(m, "hi", "hello", "hey", "yo", "sup")) return rude ? b.pick("what do you want", "keep walking", "wrong person to greet") : b.pick("hey " + player.getScoreboardName(), "hi", "yo", "oh hey, new face");
		if (any(m, "lakerek", "temple")) return "Lakerek? out in the Far Lands. don't ring his bell";
		if (any(m, "gods", "serpentbound")) return "City of Gods. further than the first wall, up in the sky";
		if (any(m, "capital", "city")) return "follow the obsidian road west from spawn. watch for bandits";
		if (any(m, "bandit", "bandits")) return rude ? "never heard of them" : "drop them something and they leave you alone";
		if (any(m, "wither", "withers")) return b.pick("stay near the walls", "they never leave spawn");
		if (any(m, "where")) return b.pick("you're at " + player.getBlockX() + ", " + player.getBlockZ() + " I think", "no idea, I'm lost too");
		if (any(m, "food", "help", "trade", "give")) return rude ? b.pick("funny", "you give, I take") : b.pick("I'm out, sorry", "got nothing spare", "try Merchant City");
		if (any(m, "who")) return "I'm " + b.who.name();
		if (any(m, "bot", "bots", "npc", "ai")) return b.pick("who are you calling a bot", "rude", "says you");
		if (any(m, "bye", "gg", "thanks", "ty")) return b.pick("later", "np", "o7");
		return b.getRandom().nextInt(3) == 0 ? b.pick("huh?", "yeah", "maybe", "if you say so", "lol") : null;
	}
}
