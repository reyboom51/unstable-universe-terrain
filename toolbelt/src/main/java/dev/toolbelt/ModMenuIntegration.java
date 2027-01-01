package dev.toolbelt;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.toolbelt.gui.MenuScreen;

/** Adds a settings button in Mod Menu (only loaded when Mod Menu is installed). */
public class ModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return MenuScreen::new;
	}
}
