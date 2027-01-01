package dev.unstable.universe.gen;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import dev.unstable.universe.Settings;
import dev.unstable.universe.UnstableUniverse;

/**
 * Vanilla noise generation with the Unstable regions layered on top.
 * mode "overworld": Farlands, Spokelands, Great Sea, Mist, amplified belt, orbital array.
 * mode "nether": the Nether with no bedrock floor, so you can dig down into the Underworld.
 * mode "end": the vanilla End, so the elytra option can work there.
 * mode "sky": islands over nothing.
 * mode "underworld": an open, spiky, expanded Nether with towers and no bedrock at all.
 */
public class UnstableChunkGenerator extends NoiseBasedChunkGenerator {
	public static final MapCodec<UnstableChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource),
			NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(NoiseBasedChunkGenerator::generatorSettings),
			Codec.STRING.optionalFieldOf("mode", "overworld").forGetter(g -> g.mode)
	).apply(i, i.stable(UnstableChunkGenerator::new)));

	private static final Identifier SEED_ID = Identifier.fromNamespaceAndPath(UnstableUniverse.MOD_ID, "terrain");

	public final String mode;

	public UnstableChunkGenerator(BiomeSource biomeSource, Holder<NoiseGeneratorSettings> settings, String mode) {
		super(biomeSource, settings);
		this.mode = mode;
	}

	@Override
	protected MapCodec<? extends ChunkGenerator> codec() {
		return CODEC;
	}

	public boolean isOverworld() {
		return "overworld".equals(mode);
	}

	public boolean isNether() {
		return "nether".equals(mode);
	}

	public boolean isUnderworld() {
		return "underworld".equals(mode);
	}

	public boolean isSky() {
		return "sky".equals(mode);
	}

	public static long seedOf(RandomState randomState) {
		return randomState.getOrCreateRandomFactory(SEED_ID).at(0, 0, 0).nextLong();
	}

	/** How the chunk's columns are split between vanilla and fully custom terrain. 0 none, 1 some, 2 all. */
	private static int fullness(ChunkAccess chunk) {
		int bx = chunk.getPos().getMinBlockX(), bz = chunk.getPos().getMinBlockZ();
		int full = 0;
		int[][] probes = {{0, 0}, {15, 0}, {0, 15}, {15, 15}, {8, 8}};
		for (int[] p : probes) {
			if (Regions.zoneAt(bx + p[0], bz + p[1]).full) full++;
		}
		return full == 0 ? 0 : full == probes.length ? 2 : 1;
	}

	private static Zone centerZone(ChunkAccess chunk) {
		return Regions.zoneAt(chunk.getPos().getMinBlockX() + 8, chunk.getPos().getMinBlockZ() + 8);
	}

	@Override
	public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState,
			StructureManager structureManager, ChunkAccess chunk) {
		if (isSky()) {
			ChunkWriter w = new ChunkWriter(chunk);
			SkyGen.generate(w, seedOf(randomState));
			w.finish();
			return CompletableFuture.completedFuture(chunk);
		}
		return super.fillFromNoise(blender, randomState, structureManager, chunk).thenApply(c -> {
			long seed = seedOf(randomState);
			if (isOverworld()) {
				overworldAfterNoise(c, seed);
			} else if (isUnderworld()) {
				ChunkWriter w = new ChunkWriter(c);
				UnderworldGen.shape(w, seed);
				w.finish();
			}
			return c;
		});
	}

	private void overworldAfterNoise(ChunkAccess chunk, long seed) {
		int bx = chunk.getPos().getMinBlockX(), bz = chunk.getPos().getMinBlockZ();
		boolean any = false;
		for (int[] p : new int[][] {{0, 0}, {15, 0}, {0, 15}, {15, 15}, {8, 8}}) {
			if (Regions.zoneAt(bx + p[0], bz + p[1]) != Zone.VANILLA) any = true;
		}
		if (!any) return;
		ChunkWriter w = new ChunkWriter(chunk);
		if (fullness(chunk) > 0) FarlandsGen.generate(w, seed);
		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				int x = bx + lx, z = bz + lz;
				Zone zone = Regions.zoneAt(x, z);
				if (zone == Zone.AMPLIFIED) OverworldMods.amplify(w, lx, lz, Regions.amplifyFactor(x, z));
				else if (zone == Zone.GREAT_SEA) OverworldMods.sea(w, seed, lx, lz, x, z);
			}
		}
		w.finish();
	}

	@Override
	public void buildSurface(WorldGenRegion region, StructureManager structureManager, RandomState randomState, ChunkAccess chunk) {
		if (isSky() || isOverworld() && fullness(chunk) == 2) return;
		super.buildSurface(region, structureManager, randomState, chunk);
		if (isOverworld()) {
			if (centerZone(chunk) == Zone.MIST || Regions.zoneAt(chunk.getPos().getMinBlockX(), chunk.getPos().getMinBlockZ()) == Zone.MIST) {
				ChunkWriter w = new ChunkWriter(chunk);
				OverworldMods.mist(w, seedOf(randomState));
				w.finish();
			}
		} else if (isNether() || isUnderworld()) {
			ChunkWriter w = new ChunkWriter(chunk);
			BlockState replacement = isNether() ? Blocks.NETHERRACK.defaultBlockState() : ChunkWriter.AIR;
			for (int lx = 0; lx < 16; lx++) {
				for (int lz = 0; lz < 16; lz++) {
					// Floor bedrock. The Nether keeps its roof; the Underworld loses both.
					for (int y = w.minY; y < w.minY + 6; y++) {
						if (w.get(lx, y, lz).is(Blocks.BEDROCK)) w.set(lx, y, lz, replacement);
					}
					if (isUnderworld()) {
						for (int y = w.minY + 6; y < w.topY; y++) {
							if (w.get(lx, y, lz).is(Blocks.BEDROCK)) w.set(lx, y, lz, Blocks.BLACKSTONE.defaultBlockState());
						}
					}
				}
			}
			if (isUnderworld()) UnderworldGen.paint(w, seedOf(randomState));
			w.finish();
		}
	}

	@Override
	public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomeManager,
			StructureManager structureManager, ChunkAccess chunk) {
		if (isSky() || isOverworld() && fullness(chunk) > 0) return;
		super.applyCarvers(region, seed, randomState, biomeManager, structureManager, chunk);
	}

	@Override
	public void createStructures(RegistryAccess registryAccess, ChunkGeneratorStructureState structureState,
			StructureManager structureManager, ChunkAccess chunk, StructureTemplateManager templateManager,
			ResourceKey<Level> level) {
		if (isSky()) return;
		if (isOverworld()) {
			Zone zone = centerZone(chunk);
			if (zone.full || zone == Zone.AMPLIFIED || zone == Zone.GREAT_SEA) return;
		}
		super.createStructures(registryAccess, structureState, structureManager, chunk, templateManager, level);
	}

	@Override
	public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager) {
		super.applyBiomeDecoration(level, chunk, structureManager);
		if (isOverworld()) {
			Orbitals.place(level, chunk);
		} else if (isUnderworld()) {
			if (Settings.on(Settings.Option.UNDERWORLD_TOWERS)) UnderworldGen.decorate(level, chunk);
		}
		Landmark.placeAll(level, chunk, mode, mark -> ground(mark, level.getLevel(), level.getLevel().getChunkSource().randomState()));
		Scarcity.apply(level, chunk, mode);
	}

	private final Map<Landmark, Integer> grounds = new ConcurrentHashMap<>();

	/** The height a build stands at: the average of the land it covers, before anything is generated. */
	public int ground(Landmark mark, LevelHeightAccessor level, RandomState randomState) {
		return grounds.computeIfAbsent(mark, m -> {
			int sum = 0;
			for (int i = 0; i < 9; i++) {
				int dx = i == 8 ? 0 : (int) (Math.cos(i * Math.PI / 4) * 36), dz = i == 8 ? 0 : (int) (Math.sin(i * Math.PI / 4) * 36);
				sum += getBaseHeight(m.x + dx, m.z + dz, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState);
			}
			return Math.max(64, Math.min(150, sum / 9));
		});
	}
}
