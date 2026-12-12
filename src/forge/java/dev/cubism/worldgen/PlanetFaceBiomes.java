package dev.cubism.worldgen;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import dev.cubism.cube.PlanetLayout;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.fml.ModList;

final class PlanetFaceBiomes {
    static final Codec<Map<Direction, List<ResourceKey<Biome>>>> SETS = Codec.unboundedMap(Direction.CODEC, ResourceKey.codec(Registries.BIOME).listOf());

    static BiomeSource apply(BiomeSource biomes, PlanetLayout layout, Map<Direction, List<ResourceKey<Biome>>> sets) {
        return sets.isEmpty() || !(biomes instanceof MultiNoiseBiomeSource multi) ? biomes : new Source(multi, layout, sets);
    }

    private static final class Source extends MultiNoiseBiomeSource {
        private final PlanetLayout layout;
        private final Map<Direction, List<ResourceKey<Biome>>> sets;
        private volatile PlanetFaceBiomes rules;

        Source(MultiNoiseBiomeSource original, PlanetLayout layout, Map<Direction, List<ResourceKey<Biome>>> sets) {
            super(original.parameters);
            this.layout = layout;
            this.sets = sets;
        }

        private synchronized PlanetFaceBiomes loadRules() {
            // Biome tags and preset holders are bound after dimension JSON decoding.
            if (rules == null) {
                var list = parameters.map(direct -> direct, preset -> preset.value().parameters());
                var entries = ModList.get().isLoaded("terrablender") ? RegionalBiomeEntries.collect(list) : list.values();
                rules = new PlanetFaceBiomes(entries, layout, sets);
            }
            return rules;
        }

        @Override
        public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
            var selected = super.getNoiseBiome(x, y, z, sampler);
            var current = rules;
            if (current == null) current = loadRules();
            return current.pick(x, y, z, sampler, selected);
        }
    }

    private static final long SURFACE_DEPTH = Climate.quantizeCoord(0.0F);
    private static final long SURFACE_DEEP_DEPTH = Climate.quantizeCoord(1.0F);

    private final PlanetLayout layout;
    private final FaceRule[] faces;
    /** The kind of each water biome. Water changes only to water of the same kind, so an ocean does not become a shore. */
    private final Map<Holder<Biome>, Water> water = new HashMap<>();
    private final Set<Holder<Biome>> caves = new HashSet<>();

    private PlanetFaceBiomes(List<Pair<Climate.ParameterPoint, Holder<Biome>>> all, PlanetLayout layout, Map<Direction, List<ResourceKey<Biome>>> sets) {
        this.layout = layout;
        for (var entry : all) {
            var kind = Water.of(entry.getSecond());
            if (kind != null) water.put(entry.getSecond(), kind);
        }
        caves.addAll(caveBiomes(all));
        this.faces = new FaceRule[6];
        sets.forEach((direction, keys) -> faces[PlanetLayout.Face.valueOf(direction.name()).ordinal()] = rule(Set.copyOf(keys), all));
    }

    /** Biomes that only the cave layers have, which a face set does not change. */
    private static Set<Holder<Biome>> caveBiomes(List<Pair<Climate.ParameterPoint, Holder<Biome>>> biomes) {
        Set<Holder<Biome>> surface = new HashSet<>();
        Set<Holder<Biome>> caves = new HashSet<>();
        for (Pair<Climate.ParameterPoint, Holder<Biome>> entry : biomes) {
            (isSurface(entry.getFirst()) ? surface : caves).add(entry.getSecond());
        }
        caves.removeAll(surface);
        return caves;
    }

    private Holder<Biome> pick(int quartX, int quartY, int quartZ, Climate.Sampler sampler, Holder<Biome> vanilla) {
        int x = QuartPos.toBlock(quartX) + 2, y = QuartPos.toBlock(quartY) + 2, z = QuartPos.toBlock(quartZ) + 2;
        var frame = layout.region(x, z);
        if (frame == null || frame == PlanetLayout.Face.SPACE) return vanilla;
        var cube = frame.rotate(new Vec3(x - layout.offsetX(frame), y - layout.centerY(), z));
        FaceRule rule = faces[PlanetLayout.owner(cube.x, cube.y, cube.z).ordinal()];
        if (rule == null || this.caves.contains(vanilla) || vanilla.is(Tags.Biomes.IS_CAVE)) {
            return vanilla;
        }
        Water kind = this.water.get(vanilla);
        if (kind != null) {
            Climate.ParameterList<Holder<Biome>> list = rule.water.get(kind);
            return list == null || rule.waterBiomes.contains(vanilla) ? vanilla : list.findValue(sampler.sample(quartX, quartY, quartZ));
        }
        return rule.landList == null || rule.land.contains(vanilla) ? vanilla : rule.landList.findValue(sampler.sample(quartX, quartY, quartZ));
    }

    private FaceRule rule(Set<ResourceKey<Biome>> keys, List<Pair<Climate.ParameterPoint, Holder<Biome>>> all) {
        List<Pair<Climate.ParameterPoint, Holder<Biome>>> land = new ArrayList<>();
        List<Pair<Climate.ParameterPoint, Holder<Biome>>> chosenWater = new ArrayList<>();
        long minTemperature = Long.MAX_VALUE;
        long maxTemperature = Long.MIN_VALUE;
        for (Pair<Climate.ParameterPoint, Holder<Biome>> entry : all) {
            Holder<Biome> biome = entry.getSecond();
            if (biome.unwrapKey().filter(keys::contains).isEmpty() || this.caves.contains(biome) || biome.is(Tags.Biomes.IS_CAVE)) {
                continue;
            }
            if (this.water.containsKey(biome)) {
                chosenWater.add(entry);
            } else if (isSurface(entry.getFirst())) {
                land.add(entry);
                minTemperature = Math.min(minTemperature, entry.getFirst().temperature().min());
                maxTemperature = Math.max(maxTemperature, entry.getFirst().temperature().max());
            }
        }
        Map<Water, Climate.ParameterList<Holder<Biome>>> water = new EnumMap<>(Water.class);
        Set<Holder<Biome>> waterBiomes = new HashSet<>();
        for (Water kind : Water.values()) {
            // Water biomes of the set come first. A kind that the set lacks takes the water that suits its land.
            List<Pair<Climate.ParameterPoint, Holder<Biome>>> entries = this.ofKind(chosenWater, kind);
            if (entries.isEmpty() && !land.isEmpty()) {
                entries = suited(ofKind(all, kind), minTemperature, maxTemperature);
            }
            if (!entries.isEmpty()) {
                water.put(kind, new Climate.ParameterList<>(entries));
                entries.forEach(entry -> waterBiomes.add(entry.getSecond()));
            }
        }
        Set<Holder<Biome>> landBiomes = new HashSet<>();
        land.forEach(entry -> landBiomes.add(entry.getSecond()));
        return new FaceRule(landBiomes, land.isEmpty() ? null : new Climate.ParameterList<>(land), waterBiomes, water);
    }

    /**
     * The water of a kind with the temperatures of the land of the set, so frozen oceans lie beside ice and warm oceans
     * beside desert. When no water of the kind has those temperatures, the water of the nearest temperature.
     */
    private static List<Pair<Climate.ParameterPoint, Holder<Biome>>> suited(List<Pair<Climate.ParameterPoint, Holder<Biome>>> water, long min, long max) {
        long nearest = Long.MAX_VALUE;
        for (Pair<Climate.ParameterPoint, Holder<Biome>> entry : water) {
            nearest = Math.min(nearest, gap(entry.getFirst().temperature(), min, max));
        }
        long best = nearest;
        return water.stream().filter(entry -> gap(entry.getFirst().temperature(), min, max) == best).toList();
    }

    /** How far a range lies outside [min, max]: 0 when the two share more than an end point. */
    private static long gap(Climate.Parameter range, long min, long max) {
        if (range.max() > min && range.min() < max) {
            return 0;
        }
        return range.max() <= min ? min - range.max() + 1 : range.min() - max + 1;
    }

    private List<Pair<Climate.ParameterPoint, Holder<Biome>>> ofKind(List<Pair<Climate.ParameterPoint, Holder<Biome>>> entries, Water kind) {
        return entries.stream().filter(entry -> this.water.get(entry.getSecond()) == kind).toList();
    }

    /** Vanilla gives each surface biome a point at depth 0 and one at depth 1. Cave biomes have ranges between. */
    private static boolean isSurface(Climate.ParameterPoint point) {
        Climate.Parameter depth = point.depth();
        return depth.min() == depth.max() && (depth.min() == SURFACE_DEPTH || depth.min() == SURFACE_DEEP_DEPTH);
    }

    private enum Water {
        OCEAN, DEEP_OCEAN, RIVER, BEACH, SHORE;

        static Water of(Holder<Biome> biome) {
            String path = biome.unwrapKey().map(key -> key.location().getPath()).orElse("");
            boolean vanilla = biome.unwrapKey().filter(key -> key.location().getNamespace().equals("minecraft")).isPresent();
            if (biome.is(BiomeTags.IS_DEEP_OCEAN) || vanilla && path.startsWith("deep_") && path.endsWith("ocean")) {
                return DEEP_OCEAN;
            }
            if (biome.is(BiomeTags.IS_OCEAN) || vanilla && path.endsWith("ocean")) {
                return OCEAN;
            }
            if (biome.is(BiomeTags.IS_RIVER) || vanilla && path.endsWith("river")) {
                return RIVER;
            }
            if (biome.is(BiomeTags.IS_BEACH) || vanilla && path.endsWith("beach")) {
                return BEACH;
            }
            return vanilla && path.equals("stony_shore") ? SHORE : null;
        }
    }

    private record FaceRule(Set<Holder<Biome>> land, Climate.ParameterList<Holder<Biome>> landList,
                            Set<Holder<Biome>> waterBiomes, Map<Water, Climate.ParameterList<Holder<Biome>>> water) {}
}
