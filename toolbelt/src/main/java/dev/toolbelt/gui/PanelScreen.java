package dev.toolbelt.gui;

import dev.toolbelt.Toolbelt;
import dev.toolbelt.ToolbeltConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** A centered panel over the game. The game keeps running behind it, so color changes show right away. */
abstract class PanelScreen extends Screen {
	protected final Screen parent;
	protected final int panelWidth, panelHeight;
	protected int left, top;

	PanelScreen(Component title, Screen parent, int panelWidth, int panelHeight) {
		super(title);
		this.parent = parent;
		this.panelWidth = panelWidth;
		this.panelHeight = panelHeight;
	}

	@Override
	protected void init() {
		left = (width - panelWidth) / 2;
		top = (height - panelHeight) / 2;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		if (minecraft.level == null) super.renderBackground(g, mouseX, mouseY, delta);
		g.fill(0, 0, width, height, 0x50060810);
		Ui.round(g, left - 1, top - 1, panelWidth + 2, panelHeight + 2, 8, 0x30FFFFFF);
		Ui.round(g, left, top, panelWidth, panelHeight, 7, Ui.PANEL);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (Toolbelt.menuKey.matches(event)) {
			minecraft.setScreen(null);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	@Override
	public void removed() {
		ToolbeltConfig.save();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
