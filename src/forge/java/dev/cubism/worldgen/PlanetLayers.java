package dev.cubism.worldgen;

import dev.cubism.cube.PlanetLayout;
import javax.annotation.Nullable;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.WorldGenerationContext;

/** Maps the two vanilla 64-block crust bands into the saved planet's stone and deepslate bands. */
public record PlanetLayers(int deepslateDepth, int coreDepth) {
    public interface Context {
        @Nullable PlanetLayers cubism$layers();
    }

    public interface Anchor {
        int cubism$vanillaY();
    }

    public interface Range {
        VerticalAnchor cubism$min();
        VerticalAnchor cubism$max();

        default double cubism$stretch(WorldGenerationContext context) {
            VerticalAnchor low = cubism$min();
            VerticalAnchor high = cubism$max();
            if (!(low instanceof Anchor min) || !(high instanceof Anchor max)) return 1;
            int original = max.cubism$vanillaY() - min.cubism$vanillaY();
            int folded = high.resolveY(context) - low.resolveY(context);
            return original > 0 && folded > 0 ? (double)folded / original : 1;
        }
    }

    private double shallow() {
        return Math.min(16, deepslateDepth * 0.5);
    }

    public double vanillaDepth(double depth) {
        double kept = shallow();
        if (depth <= kept) return depth;
        if (depth <= deepslateDepth) return kept + (depth - kept) * (64 - kept) / (deepslateDepth - kept);
        if (depth <= coreDepth) return 64 + (depth - deepslateDepth) * 64 / (coreDepth - deepslateDepth);
        return 128 + depth - coreDepth;
    }

    public int storageY(int vanillaY) {
        double depth = PlanetLayout.SURFACE_Y - (double)vanillaY;
        double kept = shallow();
        if (depth <= kept) return vanillaY;
        if (depth <= 64) depth = kept + (depth - kept) * (deepslateDepth - kept) / (64 - kept);
        else if (depth <= 128) depth = deepslateDepth + (depth - 64) * (coreDepth - deepslateDepth) / 64;
        else depth = coreDepth + depth - 128;
        return PlanetLayout.SURFACE_Y - (int)Math.round(depth);
    }
}
