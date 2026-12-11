package dev.cubism.mixin;

import dev.cubism.seam.PlanetCrossing;
import dev.cubism.seam.PlanetInteraction;
import dev.cubism.seam.PlanetMobTargeting;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GroundPathNavigation.class)
public abstract class GroundPathNavigationMixin extends PathNavigation {
    protected GroundPathNavigationMixin(Mob mob, Level level) {
        super(mob, level);
    }

    @Redirect(method = "createPath(Lnet/minecraft/world/entity/Entity;I)Lnet/minecraft/world/level/pathfinder/Path;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;blockPosition()Lnet/minecraft/core/BlockPos;"))
    private BlockPos cubism$pathToFoldedEntity(Entity target) {
        return PlanetMobTargeting.blockInFrame(mob, target);
    }

    @Inject(method = "createPath(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/pathfinder/Path;",
        at = @At("HEAD"), cancellable = true)
    private void cubism$keepFoldedTargetHeight(BlockPos target, int reachRange, CallbackInfoReturnable<Path> result) {
        var folded = PlanetInteraction.foldedTarget(level, target);
        if (folded == null) return;
        // A vertical surface scan here follows the mob's up axis instead of the target's.
        Path path = super.createPath(target, reachRange);
        if (path == null || path.canReach() || path.getEndNode() == null) {
            result.setReturnValue(path);
            return;
        }

        int count = path.getNodeCount();
        var approach = path.getEntityPosAtNode(mob, count - 1);
        var waypoint = PlanetCrossing.groundTurnWaypoint(mob, new Vec3(approach.x, getGroundY(approach), approach.z), folded);
        if (waypoint == null) {
            result.setReturnValue(path);
            return;
        }
        var last = path.getEndNode();
        var exit = new Node(last.x + Mth.floor(waypoint.x - approach.x), last.y,
            last.z + Mth.floor(waypoint.z - approach.z));
        exit.type = BlockPathTypes.WALKABLE;
        var nodes = new ArrayList<Node>(count + 1);
        for (int i = 0; i < count; i++) nodes.add(path.getNode(i));
        nodes.add(exit);
        var extended = new Path(nodes, path.getTarget(), false);
        extended.setNextNodeIndex(path.getNextNodeIndex());
        result.setReturnValue(extended);
    }
}
