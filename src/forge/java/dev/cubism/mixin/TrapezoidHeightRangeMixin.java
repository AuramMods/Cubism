package dev.cubism.mixin;

import dev.cubism.worldgen.PlanetLayers;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.heightproviders.TrapezoidHeight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TrapezoidHeight.class)
public interface TrapezoidHeightRangeMixin extends PlanetLayers.Range {
    @Override @Accessor("minInclusive") VerticalAnchor cubism$min();
    @Override @Accessor("maxInclusive") VerticalAnchor cubism$max();
}
