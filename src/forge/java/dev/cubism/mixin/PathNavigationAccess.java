package dev.cubism.mixin;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(PathNavigation.class)
public interface PathNavigationAccess {
    @Accessor("mob")
    Mob cubism$getMob();

    @Accessor("targetPos")
    void cubism$setTargetPos(@Nullable BlockPos target);

    @Accessor("hasDelayedRecomputation")
    void cubism$setDelayedRecomputation(boolean pending);

    @Invoker("canUpdatePath")
    boolean cubism$canUpdatePath();
}
