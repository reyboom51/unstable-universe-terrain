package dev.toolbelt;

import dev.toolbelt.ToolbeltConfig.HighlighterSettings;
import dev.toolbelt.gui.Ui;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Marks every loaded player entity through walls: a glowing outline for the nearest ones, a box for the rest. */
public final class Highlighter {
	private static final int MAX_BOXES = 2000;
	/** Past this many blocks an outline is only a few pixels, so a box that grows with distance is added. */
	private static final double FAR = 32, GROWTH = 0.012;
	private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

	private record Target(Entity entity, double distance) {}

	/** Nearest first. Refreshed every tick. */
	private static List<Target> targets = List.of();
	private static final IntOpenHashSet outlined = new IntOpenHashSet();
	/** Outlined ones the game really drew this frame. */
	private static final IntOpenHashSet drawn = new IntOpenHashSet();
	private static int lastOutlines, lastBoxes;

	private Highlighter() {}

	static void tick(Minecraft mc) {
		HighlighterSettings s = ToolbeltConfig.INSTANCE.highlighter;
		outlined.clear();
		if (!s.enabled || mc.level == null || mc.player == null) {
			targets = List.of();
			return;
		}
		List<Target> found = new ArrayList<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e == mc.player || e == mc.getCameraEntity()) continue;
			if (e instanceof Player || s.mannequins && e instanceof Mannequin) found.add(new Target(e, e.distanceTo(mc.player)));
		}
		found.sort(Comparator.comparingDouble(Target::distance));
		targets = found;
		for (int i = 0; i < Math.min(found.size(), s.maxOutlines); i++) outlined.add(found.get(i).entity.getId());
	}

	public static boolean isOutlined(Entity entity) {
		return !outlined.isEmpty() && outlined.contains(entity.getId());
	}

	/** Called while the game prepares an entity for drawing. Returns its outline color. */
	public static int outline(Entity entity) {
		drawn.add(entity.getId());
		return color(phase(entity));
	}

	private static double phase(Entity e) {
		return (e.getX() + e.getZ()) * 0.12;
	}

	/** The chosen color, opaque. With Aurora on, it drifts over time and from one entity to the next. */
	public static int color(double phase) {
		HighlighterSettings s = ToolbeltConfig.INSTANCE.highlighter;
		float hue = s.hue;
		if (s.aurora) hue += 90 * (float) (0.5 + 0.5 * Math.sin(Util.getMillis() / 1400.0 + phase));
		return Ui.hsb(hue, s.saturation, s.brightness);
	}

	/** Boxes whatever is far away or got no outline this frame (beyond the outline limit, or skipped by the game). */
	static void drawBoxes() {
		Minecraft mc = Minecraft.getInstance();
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		int boxes = 0;
		// Named here because a frame drawn during a game tick, as for some screenshots, would lose them to the tick's list.
		try (Gizmos.TemporaryCollection ignored = mc.levelRenderer.collectPerFrameGizmos()) {
			for (Target t : targets) {
				if (boxes >= MAX_BOXES) break;
				Entity e = t.entity;
				if (e.isRemoved() || t.distance < FAR && drawn.contains(e.getId())) continue;
				AABB box = e.getBoundingBox().move(e.getPosition(partial).subtract(e.position())).inflate(0.05 + Math.max(0, t.distance - FAR) * GROWTH);
				int color = color(phase(e));
				Gizmos.cuboid(box, GizmoStyle.strokeAndFill(color, 2, color & 0xFFFFFF | 0x38000000)).setAlwaysOnTop();
				boxes++;
			}
		}
		lastOutlines = drawn.size();
		lastBoxes = boxes;
		drawn.clear();
	}

	static void renderCounter(GuiGraphics g, DeltaTracker delta) {
		HighlighterSettings s = ToolbeltConfig.INSTANCE.highlighter;
		Minecraft mc = Minecraft.getInstance();
		if (!s.enabled || !s.counter || mc.player == null || mc.getDebugOverlay().showDebugScreen()) return;
		Component text;
		if (targets.isEmpty()) {
			text = Component.translatable("toolbelt.counter.none");
		} else {
			Target nearest = targets.getFirst();
			Vec3 d = nearest.entity.position().subtract(mc.player.position());
			double turn = Mth.wrapDegrees(Math.toDegrees(Math.atan2(-d.x, d.z)) - mc.player.getYRot());
			text = Component.translatable("toolbelt.counter", String.format("%,d", targets.size()),
					Math.round(nearest.distance), ARROWS[Math.floorMod(Math.round(turn / 45), 8)]);
		}
		int w = mc.font.width(text) + 20;
		Ui.round(g, 6, 6, w, 17, 4, 0xC010131C);
		Ui.round(g, 11, 12, 5, 5, 1, color(0));
		g.drawString(mc.font, text, 20, 11, Ui.TEXT, false);
	}

	public static int count() {
		return targets.size();
	}

	public static int lastOutlines() {
		return lastOutlines;
	}

	public static int lastBoxes() {
		return lastBoxes;
	}
}
