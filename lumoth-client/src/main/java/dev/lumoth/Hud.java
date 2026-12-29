package dev.lumoth;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

/** Draws the HUD blocks. Everything shown is the player's own information. */
public final class Hud {
	private static final Deque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
	private static final float[] pressed = new float[7];
	private static long lastFrame;

	/** Where a block is on screen, in GUI units. */
	public record Box(float x, float y, float w, float h) {
		public boolean has(double px, double py) {
			return px >= x && px <= x + w && py >= y && py <= y + h;
		}
	}

	private Hud() {}

	/** Counts real presses of the attack and use keys, whatever they are bound to. */
	public static void clicked(boolean attack) {
		(attack ? left : right).addLast(System.nanoTime());
	}

	public static int cps(boolean attack) {
		Deque<Long> q = attack ? left : right;
		while (!q.isEmpty() && System.nanoTime() - q.peekFirst() > 1_000_000_000L) q.removeFirst();
		return q.size();
	}

	public static float scale() {
		return Config.hudSize / 100f;
	}

	public static Box box(HudPart part, int screenW, int screenH, boolean sample) {
		int[] size = size(part, sample);
		float w = size[0] * scale(), h = size[1] * scale();
		return new Box(3 + part.x * Math.max(0, screenW - 6 - w), 3 + part.y * Math.max(0, screenH - 6 - h), w, h);
	}

	public static void render(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen() || mc.screen instanceof HudScreen) return;
		for (HudPart part : HudPart.values()) if (part.on) draw(g, part, false);
	}

	public static void draw(GuiGraphics g, HudPart part, boolean sample) {
		Box b = box(part, g.guiWidth(), g.guiHeight(), sample);
		if (b.w <= 0) return;
		g.pose().pushMatrix();
		g.pose().translate(b.x, b.y);
		g.pose().scale(scale(), scale());
		switch (part) {
			case KEYS -> keys(g);
			case ARMOR -> armor(g, sample, b.x + b.w / 2 > g.guiWidth() / 2f);
			case POTIONS -> potions(g, sample);
			default -> line(g, text(part, sample));
		}
		g.pose().popMatrix();
	}

	private static Font font() {
		return Minecraft.getInstance().font;
	}

	private static int[] size(HudPart part, boolean sample) {
		return switch (part) {
			case KEYS -> new int[] {64, 82};
			case ARMOR -> {
				int n = items(sample).size(), w = 0;
				for (ItemStack s : items(sample)) w = Math.max(w, font().width(durability(s)));
				yield new int[] {n == 0 ? 0 : 24 + w, n * 18 + 2};
			}
			case POTIONS -> {
				List<Row> rows = rows(sample);
				int w = 0;
				for (Row r : rows) w = Math.max(w, Math.max(font().width(r.name), font().width(r.time)));
				yield new int[] {rows.isEmpty() ? 0 : 30 + w, rows.size() * 23 - 1};
			}
			default -> new int[] {font().width(text(part, sample)) + 11, 14};
		};
	}

	private static void panel(GuiGraphics g, int w, int h) {
		g.fill(0, 0, w, h, Config.night() ? 0x99100D14 : 0x990A2027);
		g.fill(0, 0, 1, h, Config.theme.second);
	}

	private static String text(HudPart part, boolean sample) {
		Minecraft mc = Minecraft.getInstance();
		return switch (part) {
			case FPS -> mc.getFps() + " FPS";
			case PING -> {
				var info = mc.player == null || mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
				yield (info == null ? sample ? "24" : "-" : "" + info.getLatency()) + " ms";
			}
			case POSITION -> mc.player == null ? "120 64 -35" : mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ();
			default -> cps(true) + " | " + cps(false) + " CPS";
		};
	}

	private static void line(GuiGraphics g, String text) {
		panel(g, font().width(text) + 11, 14);
		g.drawString(font(), text, 6, 3, 0xFFF1ECF6, true);
	}

	private static void keys(GuiGraphics g) {
		var o = Minecraft.getInstance().options;
		long now = net.minecraft.util.Util.getMillis(), dt = Math.min(100, now - lastFrame);
		lastFrame = now;
		KeyMapping[] keys = {o.keyUp, o.keyLeft, o.keyDown, o.keyRight, o.keyAttack, o.keyUse, o.keyJump};
		int[][] at = {{22, 0, 20, 20}, {0, 22, 20, 20}, {22, 22, 20, 20}, {44, 22, 20, 20}, {0, 44, 31, 20}, {33, 44, 31, 20}, {0, 66, 64, 16}};
		for (int i = 0; i < 7; i++) {
			pressed[i] = Motion.follow(pressed[i], keys[i].isDown() ? 1 : 0, dt, .1f);
			int x = at[i][0], y = at[i][1], w = at[i][2], h = at[i][3];
			g.fill(x, y, x + w, y + h, Config.night() ? 0x99100D14 : 0x990A2027);
			g.fill(x, y, x + w, y + h, Art.alpha(Config.theme.second, pressed[i] * .75f));
			g.fill(x, y + h - 1, x + w, y + h, Art.alpha(Config.theme.second, .7f));
			if (i == 6) {
				g.fill(x + 18, y + 7, x + w - 18, y + 9, 0xFFF1ECF6);
				continue;
			}
			String name = i == 4 ? "L " + cps(true) : i == 5 ? "R " + cps(false) : keys[i].getTranslatedKeyMessage().getString().toUpperCase();
			if (font().width(name) > w - 2) name = font().plainSubstrByWidth(name, w - 2);
			g.drawString(font(), name, x + (w - font().width(name) + 1) / 2, y + (h - 8) / 2, 0xFFF1ECF6, true);
		}
	}

	private static List<ItemStack> items(boolean sample) {
		var player = Minecraft.getInstance().player;
		List<ItemStack> list = new ArrayList<>();
		if (player != null) for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND}) {
			ItemStack s = player.getItemBySlot(slot);
			if (!s.isEmpty() && (slot != EquipmentSlot.MAINHAND || s.isDamageableItem())) list.add(s);
		}
		if (list.isEmpty() && sample) for (var item : List.of(Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS)) list.add(new ItemStack(item));
		return list;
	}

	private static String durability(ItemStack s) {
		return s.isDamageableItem() ? "" + (s.getMaxDamage() - s.getDamageValue()) : "";
	}

	private static void armor(GuiGraphics g, boolean sample, boolean rightSide) {
		List<ItemStack> items = items(sample);
		int w = size(HudPart.ARMOR, sample)[0], y = 1;
		panel(g, w, items.size() * 18 + 2);
		for (ItemStack s : items) {
			String left = durability(s);
			float part = s.isDamageableItem() ? 1 - s.getDamageValue() / (float) s.getMaxDamage() : 1;
			int color = part > .5f ? 0xFFF1ECF6 : part > .2f ? 0xFFFFC062 : 0xFFFF5566;
			g.renderItem(s, rightSide ? w - 18 : 3, y + 1);
			g.drawString(font(), left, rightSide ? w - 20 - font().width(left) : 21, y + 5, color, true);
			y += 18;
		}
	}

	private record Row(MobEffectInstance effect, String name, String time, boolean ending) {}

	private static List<Row> rows(boolean sample) {
		Minecraft mc = Minecraft.getInstance();
		List<MobEffectInstance> effects = new ArrayList<>();
		if (mc.player != null) effects.addAll(mc.player.getActiveEffects());
		if (effects.isEmpty() && sample) {
			effects.add(new MobEffectInstance(net.minecraft.world.effect.MobEffects.STRENGTH, 1790, 1));
			effects.add(new MobEffectInstance(net.minecraft.world.effect.MobEffects.SPEED, 170, 1));
		}
		effects.sort(Comparator.comparingInt(e -> e.isInfiniteDuration() ? Integer.MAX_VALUE : e.getDuration()));
		List<Row> rows = new ArrayList<>();
		for (MobEffectInstance e : effects) {
			if (!e.showIcon()) continue;
			String name = e.getEffect().value().getDisplayName().getString() + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "");
			rows.add(new Row(e, name, MobEffectUtil.formatDuration(e, 1, 20).getString(), !e.isInfiniteDuration() && e.getDuration() < 200));
			if (rows.size() == 8) break;
		}
		return rows;
	}

	private static void potions(GuiGraphics g, boolean sample) {
		List<Row> rows = rows(sample);
		int w = size(HudPart.POTIONS, sample)[0], y = 0;
		for (Row r : rows) {
			g.fill(0, y, w, y + 22, Config.night() ? 0x99100D14 : 0x990A2027);
			g.fill(0, y, 1, y + 22, Config.theme.second);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Gui.getMobEffectSprite(r.effect.getEffect()), 4, y + 2, 18, 18);
			g.drawString(font(), r.name, 25, y + 3, 0xFFF1ECF6, true);
			g.drawString(font(), r.time, 25, y + 12, r.ending ? 0xFFFF5566 : 0xFFB9B1C6, true);
			y += 23;
		}
	}
}
