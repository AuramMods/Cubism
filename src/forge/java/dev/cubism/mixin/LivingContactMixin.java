package dev.cubism.mixin;

import dev.cubism.seam.SeamContact;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LivingEntity.class)
public abstract class LivingContactMixin {
    // Sable can select the supporting block before vanilla stores the sound material.
    @ModifyVariable(method = "playBlockFallSound", at = @At("STORE"), ordinal = 0)
    private BlockState cubism$fallSoundBlock(BlockState state) {
        var contact = cubism$fallSupport();
        return contact == null ? state : contact.state();
    }

    @ModifyArg(method = "playBlockFallSound", index = 1, at = @At(value = "INVOKE", remap = false,
        target = "Lnet/minecraft/world/level/block/state/BlockState;getSoundType(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/level/block/SoundType;"))
    private BlockPos cubism$fallSoundPosition(BlockPos shown) {
        var contact = cubism$fallSupport();
        return contact == null ? shown : contact.pos();
    }

    @Unique
    private SeamContact cubism$fallSupport() {
        var living = (LivingEntity)(Object)this;
        return SeamContact.at(living.level(), living.getOnPosLegacy());
    }

    @Redirect(method = "travel", at = @At(value = "INVOKE", remap = false,
        target = "Lnet/minecraft/world/level/block/state/BlockState;getFriction(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)F"))
    private float cubism$supportFriction(BlockState state, LevelReader level, BlockPos shown, Entity entity) {
        var contact = SeamContact.at(entity.level(), shown);
        return contact == null ? state.getFriction(level, shown, entity)
            : contact.actingState().getFriction(level, contact.pos(), entity);
    }

    @ModifyArg(method = "checkFallDamage", index = 1, at = @At(value = "INVOKE", remap = false,
        target = "Lnet/minecraft/world/level/block/state/BlockState;addLandingEffects(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/LivingEntity;I)Z"))
    private BlockPos cubism$landingEffectsPosition(BlockPos shown) {
        return SeamContact.realPosition(((LivingEntity)(Object)this).level(), shown);
    }
}
