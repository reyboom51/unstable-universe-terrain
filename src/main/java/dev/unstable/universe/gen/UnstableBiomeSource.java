package dev.unstable.universe.gen;

import java.util.stream.Stream;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Holder;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

/** Vanilla overworld biomes, except inside the Unstable regions that have a biome of their own. */
public class UnstableBiomeSource extends BiomeSource {
	public static final MapCodec<UnstableBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			BiomeSource.CODEC.fieldOf("delegate").forGetter(s -> s.delegate),
			RegistryOps.retrieveElement(Biomes.DEEP_OCEAN),
			RegistryOps.retrieveElement(Biomes.BEACH),
			RegistryOps.retrieveElement(Biomes.SNOWY_PLAINS),
			RegistryOps.retrieveElement(Biomes.CHERRY_GROVE),
			RegistryOps.retrieveElement(Biomes.FLOWER_FOREST),
			RegistryOps.retrieveElement(Biomes.DESERT),
			RegistryOps.retrieveElement(Biomes.PLAINS),
			RegistryOps.retrieveElement(Biomes.BADLANDS),
			RegistryOps.retrieveElement(Biomes.MUSHROOM_FIELDS),
			RegistryOps.retrieveElement(Biomes.PALE_GARDEN)
	).apply(i, i.stable(UnstableBiomeSource::new)));

	private final BiomeSource delegate;
	private final Holder<Biome> deepOcean, beach, snowy, cherry, flowerForest, desert, plains, badlands, mushroom, pale;

	public UnstableBiomeSource(BiomeSource delegate, Holder<Biome> deepOcean, Holder<Biome> beach, Holder<Biome> snowy,
			Holder<Biome> cherry, Holder<Biome> flowerForest, Holder<Biome> desert, Holder<Biome> plains,
			Holder<Biome> badlands, Holder<Biome> mushroom, Holder<Biome> pale) {
		this.delegate = delegate;
		this.deepOcean = deepOcean;
		this.beach = beach;
		this.snowy = snowy;
		this.cherry = cherry;
		this.flowerForest = flowerForest;
		this.desert = desert;
		this.plains = plains;
		this.badlands = badlands;
		this.mushroom = mushroom;
		this.pale = pale;
	}

	@Override
	protected MapCodec<? extends BiomeSource> codec() {
		return CODEC;
	}

	@Override
	protected Stream<Holder<Biome>> collectPossibleBiomes() {
		return Stream.concat(delegate.possibleBiomes().stream(),
				Stream.of(deepOcean, beach, snowy, cherry, flowerForest, desert, plains, badlands, mushroom, pale)).distinct();
	}

	@Override
	public Holder<Biome> getNoiseBiome(int qx, int qy, int qz, Climate.Sampler sampler) {
		int x = qx << 2, z = qz << 2;
		Zone zone = Regions.zoneAt(x, z);
		return switch (zone) {
			case GREAT_SEA -> Regions.seaDepthFactor(x, z) < 0.5 ? beach : deepOcean;
			case MIST -> snowy;
			case FAR_CHERRY -> cherry;
			case SPOKE_FLOWERFIELD -> flowerForest;
			case FAR_SAND, FAR_SANDHILLS -> desert;
			case FAR_GRASSHILLS, FAR_GRASSCHUNKS, FAR_REPEATING, SPOKE_WARTSFIELD, FAR_GRID, FAR_DECAY, FAR_PRISM, FAR_ROOTS, FAR_SHATTER -> plains;
			case FAR_HIVE, FAR_CURTAINS -> badlands;
			case FAR_OVERGROWTH -> mushroom;
			case FAR_LABYRINTH -> pale;
			default -> delegate.getNoiseBiome(qx, qy, qz, sampler);
		};
	}
}
