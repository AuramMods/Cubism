package dev.cubism.mixin;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(WallClimberNavigation.class)
public interface WallClimberNavigationAccess {
    @Accessor("pathToPosition")
    void cubism$setClimbTarget(@Nullable BlockPos target);
}
