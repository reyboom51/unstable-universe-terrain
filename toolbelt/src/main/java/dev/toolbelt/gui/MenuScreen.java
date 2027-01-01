package dev.toolbelt.gui;

import dev.toolbelt.Module;
import dev.toolbelt.Toolbelt;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The main menu: one card per module. Click the switch to turn it on, or the card to open its settings. */
public class MenuScreen extends PanelScreen {
	private static final int HEADER = 32, ROW = 42, GAP = 6;

	public MenuScreen() {
		this(null);
	}

	public MenuScreen(Screen parent) {
		super(Component.translatable("toolbelt.title"), parent, 280, HEADER + Toolbelt.MODULES.size() * (ROW + GAP) + 6);
	}

	@Override
	protected void init() {
		super.init();
		int y = top + HEADER;
		for (Module m : Toolbelt.MODULES) {
			Switch toggle = new Switch(left + panelWidth - 48, y + ROW / 2 - 7, m.title(), m.isOn(), m.setOn(), m.color());
			// Listed before the card so it gets the click, drawn after the card so it's on top.
			addWidget(toggle);
			addRenderableWidget(new FlatButton(left + 10, y, panelWidth - 20, ROW, m.title(), () -> minecraft.setScreen(m.settings().apply(this))) {
				@Override
				protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
					Ui.round(g, getX(), getY(), width, height, 5, isHoveredOrFocused() && !toggle.isHovered() ? Ui.CARD_HOVER : Ui.CARD);
					int accent = m.isOn().getAsBoolean() ? m.color().getAsInt() : Ui.TRACK;
					Ui.round(g, getX() + 8, getY() + 9, 3, height - 18, 1, accent);
					g.drawString(font, m.title(), getX() + 19, getY() + 10, Ui.TEXT, false);
					g.drawString(font, m.description(), getX() + 19, getY() + 23, Ui.MUTED, false);
				}
			});
			addRenderableOnly(toggle);
			y += ROW + GAP;
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		g.drawString(font, title, left + 14, top + 12, Ui.TEXT, false);
		Component hint = Component.translatable("toolbelt.hint");
		g.drawString(font, hint, left + panelWidth - 14 - font.width(hint), top + 12, Ui.MUTED, false);
	}
}
