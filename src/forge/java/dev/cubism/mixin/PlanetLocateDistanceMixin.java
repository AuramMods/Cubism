package dev.cubism.mixin;

import com.mojang.datafixers.util.Pair;
import dev.cubism.cube.PlanetSurfacePaths;
import dev.cubism.network.PlanetLayouts;
import java.time.Duration;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.commands.LocateCommand;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LocateCommand.class)
public abstract class PlanetLocateDistanceMixin {
    @Shadow
    private static float dist(int x1, int z1, int x2, int z2) { throw new AssertionError(); }

    @Redirect(method = "showLocateResult(Lnet/minecraft/commands/CommandSourceStack;Lnet/minecraft/core/BlockPos;Lcom/mojang/datafixers/util/Pair;Ljava/lang/String;ZLjava/lang/String;Ljava/time/Duration;)I",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/commands/LocateCommand;dist(IIII)F"))
    private static float cubism$surfaceDistance(int x1, int z1, int x2, int z2,
            CommandSourceStack source, BlockPos origin, Pair<BlockPos, ? extends Holder<?>> found,
            String message, boolean includeY, String name, Duration elapsed) {
        var layout = PlanetLayouts.of(source.getLevel());
        if (layout == null || !message.equals("commands.locate.structure.success")) return dist(x1, z1, x2, z2);
        return (float)Math.sqrt(PlanetSurfacePaths.distanceSqr(layout, Vec3.atCenterOf(origin), Vec3.atCenterOf(found.getFirst())));
    }
}
