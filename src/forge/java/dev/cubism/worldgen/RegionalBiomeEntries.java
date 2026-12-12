package dev.cubism.worldgen;

import com.mojang.datafixers.util.Pair;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import terrablender.api.Region;
import terrablender.worldgen.IExtendedParameterList;

final class RegionalBiomeEntries {
    private RegionalBiomeEntries() {}

    static List<Pair<Climate.ParameterPoint, Holder<Biome>>> collect(Climate.ParameterList<Holder<Biome>> list) {
        var regions = (IExtendedParameterList<?>)(Object)list;
        if (!regions.isInitialized()) return list.values();
        var entries = new LinkedHashSet<>(list.values());
        // Tree zero contains the source's own parameters. Extra trees contain the installed region biomes.
        for (int i = 1; i < regions.getTreeCount(); i++) {
            @SuppressWarnings("unchecked")
            Climate.RTree<Holder<Biome>> tree = regions.getTree(i);
            if (tree != null) collect(tree.root, entries);
        }
        return List.copyOf(entries);
    }

    private static void collect(Climate.RTree.Node<Holder<Biome>> node, Set<Pair<Climate.ParameterPoint, Holder<Biome>>> entries) {
        if (node instanceof Climate.RTree.SubTree<Holder<Biome>> branch) {
            for (var child : branch.children) collect(child, entries);
        } else if (node instanceof Climate.RTree.Leaf<Holder<Biome>> leaf && !leaf.value.is(Region.DEFERRED_PLACEHOLDER)) {
            var p = node.parameterSpace;
            entries.add(Pair.of(new Climate.ParameterPoint(p[0], p[1], p[2], p[3], p[4], p[5], p[6].min()), leaf.value));
        }
    }
}
