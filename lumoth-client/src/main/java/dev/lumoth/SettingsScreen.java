package dev.lumoth;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

public class SettingsScreen extends Screen {
	private final Screen parent;
	private int tab, row;
	private long changed = Util.getMillis();

	public SettingsScreen(Screen parent) {
		super(Component.literal("Client Settings"));
		this.parent = parent;
	}

	private static String onOff(String label, boolean on) {
		return label + ": " + (on ? "ON" : "OFF");
	}

	private static <E extends Enum<E>> E next(E value) {
		E[] all = value.getDeclaringClass().getEnumConstants();
		return all[(value.ordinal() + 1) % all.length];
	}

	@Override
	protected void init() {
		Pictures.loadOnce();
		int w = Math.min(160, width / 2 - 14), a = width / 2 - w - 4, b = width / 2 + 4, y = top();
		String[] tabs = {"Menu", "Game", "HUD", "Pictures"};
		int tw = (w * 2 + 8 - 12) / 4;
		for (int i = 0; i < 4; i++) {
			int page = i;
			add(a + i * (tw + 4), y, tw, () -> (tab == page ? "> " : "") + tabs[page], () -> {
				tab = page;
				changed = Util.getMillis();
				rebuildWidgets();
			});
		}
		row = 0;
		y += 30;
		if (tab == 0) {
			EditBox name = new EditBox(font, b, y, w, 20, Component.literal("Client name"));
			name.setMaxLength(16);
			name.setValue(Config.name);
			name.setResponder(Config::setName);
			addRenderableWidget(name);
			y += 24;
			slide(a, y, w, () -> "Colors: " + Config.theme.label, () -> Config.theme = next(Config.theme));
			slide(b, y, w, () -> onOff("Animations", Config.animations), () -> Config.animations = !Config.animations);
			y += 24;
			slide(a, y, w, () -> "Background: " + Config.backdrop.label, () -> Config.backdrop = next(Config.backdrop));
			slide(b, y, w, () -> "Character: " + Config.front.label, () -> Config.front = next(Config.front));
			y += 24;
			slide(a, y, w, () -> onOff("Floating lights", Config.particles), () -> Config.particles = !Config.particles);
			slide(b, y, w, () -> onOff("Custom menu", Config.titleScreen), () -> Config.titleScreen = !Config.titleScreen);
		} else if (tab == 1) {
			slide(a, y, w, () -> "Sky: " + Config.sky.label, () -> {
				Config.sky = next(Config.sky);
				Sky.refresh();
			});
			slide(b, y, w, () -> onOff("Totem effects", Config.totem), () -> Config.totem = !Config.totem);
			y += 24;
			slide(a, y, w, () -> onOff("Dark windows", Config.darkWindows), () -> {
				Config.darkWindows = !Config.darkWindows;
				DarkWindows.apply(minecraft.getResourceManager());
			});
			slide(b, y, w, () -> onOff("Window pictures", Config.pictures), () -> Config.pictures = !Config.pictures);
		} else if (tab == 2) {
			int n = 0;
			for (HudPart part : HudPart.values()) slide(n % 2 == 0 ? a : b, y + 24 * (n++ / 2), w, () -> onOff(part.label, part.on), () -> part.on = !part.on);
			slide(b, y + 72, w, () -> "Size: " + Config.hudSize + "%", () -> Config.hudSize = Config.hudSize >= 150 ? 75 : Config.hudSize + 25);
			slide(width / 2 - w / 2, y + 96, w, () -> "Move HUD", () -> minecraft.setScreen(new HudScreen(this)));
		} else {
			slide(a, y, w, () -> "Menu pictures: " + switch (Config.menus) { case OFF -> "OFF"; case MENUS -> "Menus only"; case ALL -> "Everywhere"; }, () -> Config.menus = next(Config.menus));
			slide(b, y, w, () -> "Menu darkness: " + Config.darkness + "%", () -> Config.darkness = Config.darkness >= 80 ? 20 : Config.darkness + 10);
			y += 24;
			slide(a, y, w, () -> "Open picture folder", () -> Util.getPlatform().openPath(Config.DIR));
			slide(b, y, w, () -> "Reload pictures", Pictures::reload);
			y += 24;
			slide(a, y, w, () -> "Switch every: " + Config.seconds + " s", () -> Config.seconds = Config.seconds >= 60 ? 5 : Config.seconds >= 30 ? 60 : Config.seconds >= 20 ? 30 : Config.seconds >= 10 ? 20 : 10);
		}
		add(width / 2 - w / 2, top() + 154, w, () -> "Done", this::onClose);
	}

	private int top() {
		return Math.max(48, height / 2 - 84);
	}

	private void slide(int x, int y, int w, java.util.function.Supplier<String> label, Runnable action) {
		addRenderableWidget(new LumothButton(x, y, w, 20, label, action).enter(changed, 35 * row++));
	}

	private void add(int x, int y, int w, java.util.function.Supplier<String> label, Runnable action) {
		addRenderableWidget(new LumothButton(x, y, w, 20, label, action));
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		Art.scene(g, width, height, mouseX, mouseY, false, 1);
		g.fill(0, 0, width, height, 0x66040C11);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		String title = Config.name.toUpperCase() + " SETTINGS";
		float scale = Math.min(2f, (width - 20f) / font.width(title));
		Art.logo(g, title, (width - font.width(title) * scale) / 2, 14, scale, 1);
		int n = Pictures.list.size() + Pictures.menus.size() + Pictures.inventory.size();
		String status = (n == 0 ? "No pictures yet" : n + (n == 1 ? " picture" : " pictures") + " loaded")
				+ (Pictures.failed > 0 ? ", " + Pictures.failed + " could not be read (must be real PNGs)" : "");
		g.drawCenteredString(font, status, width / 2, 36, Pictures.failed > 0 ? 0xFFFFA08A : 0xFFA9CFC8);
		int w = Math.min(160, width / 2 - 14);
		if (tab == 0) g.drawString(font, "Client name:", width / 2 - w, top() + 36, 0xFFF1ECF6, true);
	}

	@Override
	public void onClose() {
		Config.save();
		minecraft.setScreen(parent);
	}
}
