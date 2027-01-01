package dev.toolbelt.gui;

import dev.toolbelt.Highlighter;
import dev.toolbelt.ToolbeltConfig;
import dev.toolbelt.ToolbeltConfig.HighlighterSettings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class HighlighterScreen extends PanelScreen {
	private static final int SIDE = 84;
	/** Hue, saturation, brightness. */
	private static final int[][] PRESETS = {{168, 55, 100}, {200, 62, 100}, {262, 52, 100}, {328, 55, 100}, {12, 62, 100}, {44, 68, 100}, {0, 0, 100}};

	public HighlighterScreen(Screen parent) {
		super(Component.translatable("toolbelt.highlighter"), parent, 306, 206);
	}

	@Override
	protected void init() {
		super.init();
		HighlighterSettings s = ToolbeltConfig.INSTANCE.highlighter;
		addRenderableWidget(new FlatButton(left + 10, top + 9, 18, 16, Component.literal("<"), this::onClose));
		addRenderableWidget(new Switch(left + panelWidth - 38, top + 10, title, () -> s.enabled, v -> s.enabled = v, () -> Highlighter.color(0)));

		int x = left + SIDE + 24, w = panelWidth - SIDE - 36, y = top + 36;
		addRenderableWidget(new ColorSlider(x, y, w, Component.translatable("toolbelt.hue"), 359, "°",
				() -> s.hue, v -> s.hue = v, v -> Ui.hsb(v, 75, 100)));
		addRenderableWidget(new ColorSlider(x, y + 25, w, Component.translatable("toolbelt.saturation"), 100, "%",
				() -> s.saturation, v -> s.saturation = v, v -> Ui.hsb(s.hue, v, s.brightness)));
		addRenderableWidget(new ColorSlider(x, y + 50, w, Component.translatable("toolbelt.brightness"), 100, "%",
				() -> s.brightness, v -> s.brightness = v, v -> Ui.hsb(s.hue, s.saturation, v)));

		int step = (w - 16) / (PRESETS.length - 1);
		for (int i = 0; i < PRESETS.length; i++) {
			int[] p = PRESETS[i];
			addRenderableWidget(new FlatButton(x + i * step, y + 78, 16, 16, Component.translatable("toolbelt.preset", i + 1), () -> {
				s.hue = p[0];
				s.saturation = p[1];
				s.brightness = p[2];
			}) {
				@Override
				protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
					boolean picked = s.hue == p[0] && s.saturation == p[1] && s.brightness == p[2];
					if (picked || isHoveredOrFocused()) Ui.round(g, getX() - 2, getY() - 2, 20, 20, 6, picked ? 0xFFFFFFFF : 0x70FFFFFF);
					if (picked) Ui.round(g, getX() - 1, getY() - 1, 18, 18, 5, 0xFF141824);
					Ui.round(g, getX(), getY(), 16, 16, 5, Ui.hsb(p[0], p[1], p[2]));
				}
			});
		}

		addOption("aurora", x, y + 103, w, () -> s.aurora, v -> s.aurora = v);
		addOption("show_counter", x, y + 122, w, () -> s.counter, v -> s.counter = v);
		addOption("mannequins", x, y + 141, w, () -> s.mannequins, v -> s.mannequins = v);
		addRenderableWidget(new FlatButton(left + 12, top + panelHeight - 28, SIDE, 16, Component.translatable("toolbelt.reset"), s::resetColor));
	}

	private void addOption(String id, int x, int y, int w, BooleanSupplier get, Consumer<Boolean> set) {
		Component name = Component.translatable("toolbelt." + id);
		addRenderableOnly((g, mouseX, mouseY, delta) -> g.drawString(font, name, x, y + 3, Ui.TEXT, false));
		addRenderableWidget(new Switch(x + w - 26, y, name, get, set, () -> Highlighter.color(0)));
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		g.drawString(font, title, left + 36, top + 13, Ui.TEXT, false);
		int boxTop = top + 36, boxHeight = panelHeight - 36 - 34;
		Ui.round(g, left + 12, boxTop, SIDE, boxHeight, 5, 0xFF0C0F18);
		int color = Highlighter.color(0), cx = left + 12 + SIDE / 2, y = boxTop + 18;
		person(g, cx, y, 2, color & 0xFFFFFF | 0x40000000);
		person(g, cx, y, 1, color);
		person(g, cx, y, 0, 0xFF2A3146);
		g.drawCenteredString(font, String.format("#%06X", color & 0xFFFFFF), cx, boxTop + boxHeight - 16, color);
	}

	/** A small player shape, grown by some pixels so bigger copies behind it look like an outline. */
	private static void person(GuiGraphics g, int cx, int y, int grow, int color) {
		// Split into pieces that don't overlap, so see-through colors stay even.
		g.fill(cx - 10 - grow, y - grow, cx + 10 + grow, y + 20 - grow, color);
		g.fill(cx - 20 - grow, y + 20 - grow, cx + 20 + grow, y + 50 + grow, color);
		g.fill(cx - 10 - grow, y + 50 + grow, cx + 10 + grow, y + 80 + grow, color);
	}
}
