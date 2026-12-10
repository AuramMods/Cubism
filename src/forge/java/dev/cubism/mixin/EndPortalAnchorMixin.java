package dev.cubism.mixin;

import dev.cubism.travel.PlanetTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EndPortalBlock.class)
public abstract class EndPortalAnchorMixin {
    @Redirect(method = "entityInside", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/Entity;changeDimension(Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/entity/Entity;"))
    private Entity cubism$recordPlanetDeparture(Entity entity, ServerLevel target, BlockState state, Level source,
                                                BlockPos portal, Entity traveler) {
        return PlanetTravel.crossEndPortal(entity, target, portal);
    }
}
