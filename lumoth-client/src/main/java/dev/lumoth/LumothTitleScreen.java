package dev.lumoth;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

import java.time.LocalTime;

/** Still a TitleScreen, so the game and other mods treat it as one. */
public class LumothTitleScreen extends TitleScreen {
	/** Set by the "Vanilla Menu" button, until the game restarts or the player switches back. */
	public static boolean vanilla;
	private static final String[] LATE = {"The lantern is lit. One more world?", "Quiet hours. Mind the creepers."};
	private static final String[] MORNING = {"Good morning! The dew is still on the grass.", "Early start. Bring a torch anyway."};
	private static final String[] DAY = {"Good to see you again!", "Plenty of daylight left to build."};
	private static final String[] EVENING = {"The lanterns are coming on.", "Good evening! Is your bed nearby?"};
	private final String greeting;
	private int left, top;
	private boolean showBadge;

	public LumothTitleScreen() {
		int hour = LocalTime.now().getHour();
		String[] pick = hour < 5 || hour >= 22 ? LATE : hour < 11 ? MORNING : hour < 18 ? DAY : EVENING;
		greeting = pick[(int) (Math.random() * pick.length)];
	}

	public static Screen replace(Minecraft mc, Screen screen) {
		if (!Config.titleScreen || vanilla) return screen;
		boolean title = screen == null ? mc.level == null : screen.getClass() == TitleScreen.class;
		return title ? new LumothTitleScreen() : screen;
	}

	@Override
	protected void init() {
		Pictures.loadOnce();
		boolean mods = FabricLoader.getInstance().isModLoaded("modmenu");
		int rows = mods ? 5 : 4, step = height < 260 ? 23 : 26, bw = Math.min(170, width - 40);
		int block = 58 + rows * step;
		showBadge = height - 26 - block >= 40;
		top = Math.max(6, (height - 22 - block - (showBadge ? 42 : 0)) / 2);
		if (showBadge) top += 42;
		left = Math.max(20, width / 12);
		int y = top + 58;
		addRenderableWidget(new LumothButton(left, y, bw, 20, "Singleplayer", () -> minecraft.setScreen(new SelectWorldScreen(this))));
		var multiplayer = addRenderableWidget(new LumothButton(left, y += step, bw, 20, "Multiplayer",
				() -> minecraft.setScreen(minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this))));
		multiplayer.active = minecraft.allowsMultiplayer();
		if (mods) addRenderableWidget(new LumothButton(left, y += step, bw, 20, "Mods", this::openMods));
		addRenderableWidget(new LumothButton(left, y += step, bw, 20, Config.name + " Settings", () -> minecraft.setScreen(new SettingsScreen(this))));
		addRenderableWidget(new LumothButton(left, y + step, bw, 20, "Quit", minecraft::stop));
		addRenderableWidget(new LumothButton(6, height - 22, 52, 16, "Options", () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options))));
		addRenderableWidget(new LumothButton(62, height - 22, 76, 16, "Vanilla Menu", () -> {
			vanilla = true;
			minecraft.setScreen(new TitleScreen());
		}));
	}

	private void openMods() {
		try {
			minecraft.setScreen((Screen) Class.forName("com.terraformersmc.modmenu.api.ModMenuApi").getMethod("createModsScreen", Screen.class).invoke(null, this));
		} catch (ReflectiveOperationException e) {
			Lumoth.LOG.error("Could not open Mod Menu", e);
		}
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		Art.scene(g, width, height, mouseX, mouseY, true);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		if (showBadge) Art.badge(g, left + 18, top - 22, 40);
		String name = Config.name.toUpperCase() + " CLIENT";
		Art.logo(g, name, left, top, Math.min(3f, (width * .46f) / Math.max(1, font.width(name))));
		g.drawString(font, "for Minecraft " + SharedConstants.getCurrentVersion().name(), left, top + 29, 0xFFA9CFC8, true);
		g.drawString(font, greeting, left, top + 41, Config.theme.main, true);
		String version = Config.name + " Client " + Lumoth.version();
		g.drawString(font, version, width - font.width(version) - 6, height - 14, 0xFFA9CFC8, true);
		for (var child : children()) if (child instanceof Renderable r) r.render(g, mouseX, mouseY, delta);
	}
}
