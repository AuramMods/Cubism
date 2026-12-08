package dev.cubism.mixin;

import dev.cubism.worldgen.PlanetLayers;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.heightproviders.UniformHeight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(UniformHeight.class)
public interface UniformHeightRangeMixin extends PlanetLayers.Range {
    @Override @Accessor("minInclusive") VerticalAnchor cubism$min();
    @Override @Accessor("maxInclusive") VerticalAnchor cubism$max();
}
