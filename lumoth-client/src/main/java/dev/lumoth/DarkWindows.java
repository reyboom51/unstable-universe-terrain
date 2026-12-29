package dev.lumoth;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Recolours the player's own container window textures while the game loads: grey turns into dark glass,
 * coloured parts stay. Nothing from the game is shipped with the mod, and it follows the active resource packs.
 */
public final class DarkWindows {
	private static final Set<Identifier> replaced = new HashSet<>();

	private DarkWindows() {}

	public static void apply(ResourceManager manager) {
		var textures = Minecraft.getInstance().getTextureManager();
		for (Identifier id : replaced) textures.registerAndLoad(id, new SimpleTexture(id));
		replaced.clear();
		if (!Config.darkWindows) return;
		Map<Identifier, Resource> found = manager.listResources("textures/gui", id -> id.getNamespace().equals("minecraft") && id.getPath().endsWith(".png")
				&& (id.getPath().startsWith("textures/gui/container/") || id.getPath().equals("textures/gui/recipe_book.png")));
		found.forEach((id, resource) -> {
			try (var in = resource.open()) {
				NativeImage image = NativeImage.read(in);
				for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) image.setPixel(x, y, dark(image.getPixel(x, y)));
				textures.register(id, new DynamicTexture(() -> "lumoth dark " + id, image));
				replaced.add(id);
			} catch (IOException | RuntimeException e) {
				Lumoth.LOG.warn("Could not darken {}", id, e);
			}
		});
		Lumoth.LOG.info("Darkened {} window textures", replaced.size());
	}

	static int dark(int c) {
		int a = c >>> 24, r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
		int max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
		if (a < 200 || max - min > 24) return c;
		if (max > 225) return 0xF0544B66; // light edge
		if (max > 170) return 0x4D110E16; // window: the picture shows through
		if (max > 110) return 0xA608060C; // slot
		if (max > 30) return 0xE62A2434; // shaded edge
		return 0xE6000000 | c & 0xFFFFFF;
	}
}
