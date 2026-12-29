package dev.lumoth;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.dimension.DimensionType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/** Replaces the overworld sky with a textured cube: one sheet, 3 by 2 faces (north east south / west up down). */
public final class Sky {
	private static final Identifier SHEET = Identifier.fromNamespaceAndPath("lumoth", "textures/sky_night.png");
	private static final Identifier LIVE = Identifier.fromNamespaceAndPath("lumoth", "custom/sky");
	/** Corner, direction to the right and direction down of each face, seen from inside. */
	private static final int[][] FACES = {
			{-1, 1, -1, 2, 0, 0, 0, -2, 0}, {1, 1, -1, 0, 0, 2, 0, -2, 0}, {1, 1, 1, -2, 0, 0, 0, -2, 0},
			{-1, 1, 1, 0, 0, -2, 0, -2, 0}, {-1, 1, 1, 2, 0, 0, 0, 0, -2}, {-1, -1, -1, 2, 0, 0, 0, 0, 2}};
	private static GpuBuffer cube;
	private static AbstractTexture texture;
	private static boolean stale = true, broken;

	private Sky() {}

	public static void refresh() {
		stale = true;
		broken = false;
	}

	public static boolean active() {
		var level = Minecraft.getInstance().level;
		return Config.sky != Config.SkyStyle.OFF && !broken && level != null && level.dimensionType().skybox() == DimensionType.Skybox.OVERWORLD;
	}

	/** Returns false if the sky could not be prepared, so the normal one is drawn. */
	public static boolean render() {
		if (stale) load();
		if (broken) return false;
		if (cube == null) cube = build();
		var target = Minecraft.getInstance().getMainRenderTarget();
		var indices = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
		GpuBuffer indexBuffer = indices.getBuffer(36);
		var transform = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrix(), new Vector4f(1, 1, 1, 1), new Vector3f(), new Matrix4f());
		try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Lumoth sky", target.getColorTextureView(), OptionalInt.empty(),
				target.getDepthTextureView(), OptionalDouble.empty())) {
			pass.setPipeline(RenderPipelines.END_SKY);
			RenderSystem.bindDefaultUniforms(pass);
			pass.setUniform("DynamicTransforms", transform);
			pass.bindTexture("Sampler0", texture.getTextureView(), texture.getSampler());
			pass.setVertexBuffer(0, cube);
			pass.setIndexBuffer(indexBuffer, indices.type());
			pass.drawIndexed(0, 0, 36, 1);
		}
		return true;
	}

	private static GpuBuffer build() {
		try (ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize() * 24)) {
			BufferBuilder b = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
			float edge = .6f / 1024;
			for (int i = 0; i < 6; i++) {
				int[] f = FACES[i];
				for (int[] c : new int[][] {{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
					float u = c[0] == 0 ? edge : 1 - edge, v = c[1] == 0 ? edge : 1 - edge;
					b.addVertex(100f * (f[0] + c[0] * f[3] + c[1] * f[6]), 100f * (f[1] + c[0] * f[4] + c[1] * f[7]), 100f * (f[2] + c[0] * f[5] + c[1] * f[8]))
							.setUv((i % 3 + u) / 3, (i / 3 + v) / 2).setColor(-1);
				}
			}
			try (MeshData mesh = b.buildOrThrow()) {
				return RenderSystem.getDevice().createBuffer(() -> "Lumoth sky cube", GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer());
			}
		}
	}

	private static void load() {
		stale = false;
		var mc = Minecraft.getInstance();
		try (var in = mc.getResourceManager().open(SHEET)) {
			NativeImage sheet = NativeImage.read(in);
			if (Config.sky == Config.SkyStyle.PICTURES) addPictures(sheet);
			texture = new Pictures.Smooth("lumoth sky", sheet);
			mc.getTextureManager().register(LIVE, texture);
		} catch (IOException | RuntimeException e) {
			Lumoth.LOG.error("Could not prepare the sky, using the normal one", e);
			broken = true;
		}
	}

	private static void addPictures(NativeImage sheet) throws IOException {
		if (!Files.isDirectory(Pictures.SKY)) return;
		List<Path> files;
		try (var s = Files.list(Pictures.SKY)) {
			files = s.filter(f -> f.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png")).sorted().limit(4).toList();
		}
		int n = sheet.getWidth() / 3;
		for (int side = 0; side < 4 && !files.isEmpty(); side++) {
			NativeImage p;
			try (var in = Files.newInputStream(files.get(side % files.size()))) {
				p = NativeImage.read(in);
			} catch (IOException | RuntimeException e) {
				Lumoth.LOG.warn("Skipping sky picture {}: {}", files.get(side % files.size()).getFileName(), e.getMessage());
				continue;
			}
			// Stands on the horizon (the middle of the face) and fades out at the bottom.
			float s = Math.min(n * .47f / p.getHeight(), n * .8f / p.getWidth());
			p = Pictures.shrink(p, Math.max(1, Math.round(p.getWidth() * s)), Math.max(1, Math.round(p.getHeight() * s)));
			int left = side % 3 * n + (n - p.getWidth()) / 2, top = side / 3 * n + Math.round(n * .5f) - p.getHeight();
			for (int y = 0; y < p.getHeight(); y++) {
				float fade = Math.min(1, (p.getHeight() - y) / (p.getHeight() * .3f)) * .92f;
				for (int x = 0; x < p.getWidth(); x++) {
					int c = p.getPixel(x, y);
					float a = (c >>> 24) / 255f * fade;
					if (a <= 0) continue;
					int under = sheet.getPixel(left + x, top + y), out = 0xFF000000;
					for (int k = 0; k <= 16; k += 8) out |= Math.round((c >> k & 255) * a + (under >> k & 255) * (1 - a)) << k;
					sheet.setPixel(left + x, top + y, out);
				}
			}
			p.close();
		}
	}
}
