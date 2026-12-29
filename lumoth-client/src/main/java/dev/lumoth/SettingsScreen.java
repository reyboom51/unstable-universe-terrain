package dev.lumoth;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

public class SettingsScreen extends Screen {
	private final Screen parent;

	public SettingsScreen(Screen parent) {
		super(Component.literal("Client Settings"));
		this.parent = parent;
	}

	private static String onOff(String label, boolean on) {
		return label + ": " + (on ? "ON" : "OFF");
	}

	@Override
	protected void init() {
		Pictures.loadOnce();
		int w = Math.min(160, width / 2 - 14), a = width / 2 - w - 4, b = width / 2 + 4, y = Math.max(52, height / 2 - 78);
		EditBox name = new EditBox(font, b, y, w, 20, Component.literal("Client name"));
		name.setMaxLength(16);
		name.setValue(Config.name);
		name.setResponder(Config::setName);
		addRenderableWidget(name);
		y += 26;
		add(a, y, w, () -> "Colors: " + Config.theme.label, () -> Config.theme = Config.Theme.values()[(Config.theme.ordinal() + 1) % Config.Theme.values().length]);
		add(b, y, w, () -> onOff("Floating lights", Config.particles), () -> Config.particles = !Config.particles);
		y += 24;
		add(a, y, w, () -> onOff("My pictures", Config.pictures), () -> Config.pictures = !Config.pictures);
		add(b, y, w, () -> "Switch every: " + Config.seconds + " s", () -> Config.seconds = Config.seconds >= 60 ? 5 : Config.seconds >= 30 ? 60 : Config.seconds >= 20 ? 30 : Config.seconds >= 10 ? 20 : 10);
		y += 24;
		add(a, y, w, () -> "Open picture folder", () -> Util.getPlatform().openPath(Config.DIR));
		add(b, y, w, () -> "Reload pictures", Pictures::reload);
		y += 24;
		add(a, y, w, () -> onOff("FPS and position", Config.hud), () -> Config.hud = !Config.hud);
		add(b, y, w, () -> onOff("Custom menu", Config.titleScreen), () -> Config.titleScreen = !Config.titleScreen);
		y += 24;
		add(a, y, w, () -> "Menu pictures: " + switch (Config.menus) { case OFF -> "OFF"; case MENUS -> "Menus only"; case ALL -> "Everywhere"; },
				() -> Config.menus = Config.Menus.values()[(Config.menus.ordinal() + 1) % 3]);
		add(b, y, w, () -> "Menu darkness: " + Config.darkness + "%", () -> Config.darkness = Config.darkness >= 80 ? 20 : Config.darkness + 10);
		y += 24;
		add(a, y, w, () -> onOff("Dark windows", Config.darkWindows), () -> {
			Config.darkWindows = !Config.darkWindows;
			DarkWindows.apply(minecraft.getResourceManager());
		});
		add(b, y, w, () -> "Done", this::onClose);
	}

	private void add(int x, int y, int w, java.util.function.Supplier<String> label, Runnable action) {
		addRenderableWidget(new LumothButton(x, y, w, 20, label, action));
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		Art.scene(g, width, height, mouseX, mouseY, false);
		g.fill(0, 0, width, height, 0x66040C11);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		String title = Config.name.toUpperCase() + " SETTINGS";
		float scale = Math.min(2f, (width - 20f) / font.width(title));
		Art.logo(g, title, (width - font.width(title) * scale) / 2, 14, scale);
		int n = Pictures.list.size() + Pictures.menus.size() + Pictures.inventory.size();
		String status = (n == 0 ? "No pictures yet" : n + (n == 1 ? " picture" : " pictures") + " loaded")
				+ (Pictures.failed > 0 ? ", " + Pictures.failed + " could not be read (must be real PNGs)" : "");
		g.drawCenteredString(font, status, width / 2, 36, Pictures.failed > 0 ? 0xFFFFA08A : 0xFFA9CFC8);
		int w = Math.min(160, width / 2 - 14);
		g.drawString(font, "Client name:", width / 2 - w - 4, Math.max(52, height / 2 - 78) + 6, 0xFFE9FFF8, true);
	}

	@Override
	public void onClose() {
		Config.save();
		minecraft.setScreen(parent);
	}
}
