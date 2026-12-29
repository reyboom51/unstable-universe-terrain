package dev.lumoth;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The player's own PNGs: config/lumoth/pictures/*.png, menus/*.png, inventory/*.png, badge.png and background.png. */
public final class Pictures {
	public static final Path FOLDER = Config.DIR.resolve("pictures");

	public static final Path MENUS = Config.DIR.resolve("menus");
	public static final Path INVENTORY = Config.DIR.resolve("inventory");

	public static final Path SKY = Config.DIR.resolve("sky");

	public record Picture(Identifier id, int width, int height) {}

	static final class Smooth extends DynamicTexture {
		Smooth(String name, NativeImage image) {
			super(() -> name, image);
			this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
		}
	}

	public static List<Picture> list = List.of(), menus = List.of(), inventory = List.of();
	public static Picture badge, background;
	public static int failed;
	private static boolean loaded;

	private Pictures() {}

	public static void loadOnce() {
		if (!loaded) reload();
	}

	public static void reload() {
		loaded = true;
		var textures = Minecraft.getInstance().getTextureManager();
		list.forEach(p -> textures.release(p.id));
		menus.forEach(p -> textures.release(p.id));
		inventory.forEach(p -> textures.release(p.id));
		if (badge != null) textures.release(badge.id);
		if (background != null) textures.release(background.id);
		failed = 0;
		try {
			Files.createDirectories(FOLDER);
			Files.createDirectories(MENUS);
			Files.createDirectories(INVENTORY);
			Files.createDirectories(SKY);
			Path help = Config.DIR.resolve("READ ME.txt");
			if (!Files.exists(help)) Files.writeString(help, """
					Put your own PNG pictures in the "pictures" folder. Transparent backgrounds look best.
					With more than one, the title screen switches between them in name order.

					Put pictures for the other screens (options, worlds, servers, pause)
					in the "menus" folder. They fill the whole screen, so wide ones work best.

					Put pictures for inside the inventory and chest windows in the "inventory" folder.
					Cut-out pictures (transparent background) look best there.

					Put pictures for the sky in the "sky" folder, then set Sky to "My pictures" in the
					client settings. Up to four are used, one for each side. Cut-out pictures look best.

					Optional, in this folder (next to this file):
					  badge.png       the round picture above the name (square works best)
					  background.png  the whole background (1920x1080 works best)

					Then press "Reload pictures" in the client settings, or restart the game.
					Only PNG files work. Renaming a .jpg to .png does not turn it into a PNG.
					""");
		} catch (IOException e) {
			Lumoth.LOG.error("Could not create the picture folders", e);
		}
		list = folder(FOLDER, "picture_", 1000);
		menus = folder(MENUS, "menu_", 1080);
		Sky.refresh();
		inventory = folder(INVENTORY, "inventory_", 1000);
		badge = read(Config.DIR.resolve("badge.png"), "badge", 256, true);
		background = read(Config.DIR.resolve("background.png"), "background", 1440, false);
	}

	private static List<Picture> folder(Path folder, String name, int maxHeight) {
		List<Picture> found = new ArrayList<>();
		try {
			List<Path> files;
			try (var s = Files.list(folder)) {
				files = s.filter(f -> f.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png")).sorted().limit(20).toList();
			}
			for (int i = 0; i < files.size(); i++) {
				Picture p = read(files.get(i), name + i, maxHeight, false);
				if (p != null) found.add(p);
			}
		} catch (IOException e) {
			Lumoth.LOG.error("Could not open the picture folder", e);
		}
		return List.copyOf(found);
	}

	private static Picture read(Path file, String name, int maxHeight, boolean round) {
		if (!Files.exists(file)) return null;
		NativeImage image;
		try (var in = Files.newInputStream(file)) {
			image = NativeImage.read(in);
		} catch (IOException | RuntimeException e) {
			Lumoth.LOG.warn("Skipping {}: not a readable PNG ({})", file.getFileName(), e.getMessage());
			failed++;
			return null;
		}
		if (round) image = circle(image);
		if (image.getHeight() > maxHeight || image.getWidth() > maxHeight * 2) {
			float s = Math.min(maxHeight / (float) image.getHeight(), maxHeight * 2 / (float) image.getWidth());
			image = shrink(image, Math.max(1, Math.round(image.getWidth() * s)), Math.max(1, Math.round(image.getHeight() * s)));
		}
		Identifier id = Identifier.fromNamespaceAndPath("lumoth", "custom/" + name);
		Picture p = new Picture(id, image.getWidth(), image.getHeight());
		Minecraft.getInstance().getTextureManager().register(id, new Smooth("lumoth " + name, image));
		return p;
	}

	/** Averages pixels so big pictures don't sparkle. */
	static NativeImage shrink(NativeImage in, int w, int h) {
		NativeImage out = new NativeImage(w, h, false);
		for (int y = 0; y < h; y++) {
			int y0 = (int) ((long) y * in.getHeight() / h), y1 = Math.max(y0 + 1, (int) ((long) (y + 1) * in.getHeight() / h));
			for (int x = 0; x < w; x++) {
				int x0 = (int) ((long) x * in.getWidth() / w), x1 = Math.max(x0 + 1, (int) ((long) (x + 1) * in.getWidth() / w));
				long a = 0, r = 0, g = 0, b = 0;
				for (int v = y0; v < y1; v++) for (int u = x0; u < x1; u++) {
					int c = in.getPixel(u, v), ca = c >>> 24;
					a += ca;
					r += (long) (c >> 16 & 255) * ca;
					g += (long) (c >> 8 & 255) * ca;
					b += (long) (c & 255) * ca;
				}
				int n = (y1 - y0) * (x1 - x0);
				out.setPixel(x, y, a == 0 ? 0 : (int) (a / n) << 24 | (int) (r / a) << 16 | (int) (g / a) << 8 | (int) (b / a));
			}
		}
		in.close();
		return out;
	}

	private static NativeImage circle(NativeImage in) {
		int s = Math.min(in.getWidth(), in.getHeight()), ox = (in.getWidth() - s) / 2, oy = (in.getHeight() - s) / 2;
		NativeImage out = new NativeImage(s, s, false);
		for (int y = 0; y < s; y++) for (int x = 0; x < s; x++) {
			double edge = s / 2.0 - Math.hypot(x + .5 - s / 2.0, y + .5 - s / 2.0);
			int c = in.getPixel(ox + x, oy + y);
			out.setPixel(x, y, (int) ((c >>> 24) * Math.clamp(edge, 0.0, 1.0)) << 24 | c & 0xFFFFFF);
		}
		in.close();
		return out;
	}
}
