package dev.cubism.mixin;

import dev.cubism.seam.SeamContact;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Entity.class)
public abstract class EntityContactMixin {
    @Redirect(method = {"move", "getBlockStateOnLegacy", "getBlockStateOn", "spawnSprintParticle"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState cubism$touchedBlock(Level level, BlockPos pos) {
        var contact = SeamContact.at(level, pos);
        return contact == null ? level.getBlockState(pos) : contact.state();
    }

    @Redirect(method = {"getBlockJumpFactor", "getBlockSpeedFactor"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState cubism$movementBlock(Level level, BlockPos pos) {
        var contact = SeamContact.at(level, pos);
        return contact == null ? level.getBlockState(pos) : contact.actingState();
    }

    @Redirect(method = "checkFallDamage", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/Block;fallOn(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;F)V"))
    private void cubism$fallOn(Block block, Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
        var contact = SeamContact.at(level, pos);
        if (contact != null) {
            state = contact.actingState();
            block = state.getBlock();
            pos = contact.pos();
        }
        block.fallOn(level, state, pos, entity, distance);
    }

    @Redirect(method = "move", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/Block;updateEntityAfterFallOn(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;)V"))
    private void cubism$bounce(Block block, BlockGetter getter, Entity entity) {
        var contact = SeamContact.at(entity.level(), entity.getOnPosLegacy());
        if (contact != null) block = contact.actingState().getBlock();
        block.updateEntityAfterFallOn(getter, entity);
    }

    private static final String STEP_ON =
        "Lnet/minecraft/world/level/block/Block;stepOn(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/Entity;)V";

    @ModifyVariable(method = "move", ordinal = 0, at = @At(value = "LOAD", ordinal = 1))
    private Block cubism$stepBlock(Block block) {
        var entity = (Entity)(Object)this;
        var contact = SeamContact.at(entity.level(), entity.getOnPosLegacy());
        return contact == null ? block : contact.actingState().getBlock();
    }

    // Blueprint's step event redirect prepends the receiver to the arguments.
    @ModifyArg(method = "move", at = @At(value = "INVOKE", target = STEP_ON))
    private BlockPos cubism$stepPosition(BlockPos pos) {
        return SeamContact.realPosition(((Entity)(Object)this).level(), pos);
    }

    @ModifyArg(method = "move", at = @At(value = "INVOKE", target = STEP_ON))
    private BlockState cubism$stepState(BlockState state) {
        var entity = (Entity)(Object)this;
        var contact = SeamContact.at(entity.level(), entity.getOnPosLegacy());
        return contact == null ? state : contact.actingState();
    }

    @ModifyArg(method = "playStepSound", index = 1, at = @At(value = "INVOKE", remap = false,
        target = "Lnet/minecraft/world/level/block/state/BlockState;getSoundType(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/level/block/SoundType;"))
    private BlockPos cubism$stepSoundPosition(BlockPos shown) {
        return SeamContact.realPosition(((Entity)(Object)this).level(), shown);
    }

    @ModifyArg(method = "spawnSprintParticle", index = 1, at = @At(value = "INVOKE", remap = false,
        target = "Lnet/minecraft/world/level/block/state/BlockState;addRunningEffects(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)Z"))
    private BlockPos cubism$runningEffectsPosition(BlockPos shown) {
        return SeamContact.realPosition(((Entity)(Object)this).level(), shown);
    }

    // Forge looks up the particle sprite's model data at the source block.
    @ModifyArg(method = "spawnSprintParticle", index = 0, at = @At(value = "INVOKE", remap = false,
        target = "Lnet/minecraft/core/particles/BlockParticleOption;setPos(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/particles/BlockParticleOption;"))
    private BlockPos cubism$runningParticleSource(BlockPos shown) {
        return SeamContact.realPosition(((Entity)(Object)this).level(), shown);
    }
}
