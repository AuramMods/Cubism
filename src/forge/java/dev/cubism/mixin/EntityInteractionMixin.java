package dev.cubism.mixin;

import dev.cubism.seam.PlanetInteraction;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(MultiPlayerGameMode.class)
public abstract class EntityInteractionMixin {
    @ModifyVariable(method = "interactAt", at = @At("HEAD"), argsOnly = true)
    private EntityHitResult cubism$hitInOwnerFrame(EntityHitResult hit, Player player, Entity entity) {
        if (entity.level() != player.level()) return hit;
        var change = PlanetInteraction.frameChange(player.level(), player.blockPosition(), entity.blockPosition());
        if (change == null) return hit;
        // Forge events and the packet both subtract the entity's storage-space position.
        var layout = change.layout();
        var point = layout.toStorage(change.to(), layout.toCube(change.from(), hit.getLocation()));
        return new EntityHitResult(hit.getEntity(), point);
    }
}
