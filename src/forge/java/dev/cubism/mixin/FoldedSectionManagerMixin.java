package dev.cubism.mixin;

import dev.cubism.client.embeddium.FoldedMeshNeighbors;
import dev.cubism.client.embeddium.FoldedSections;
import dev.cubism.network.PlanetLayouts;
import it.unimi.dsi.fastutil.longs.Long2ReferenceMap;
import java.util.Map;
import java.util.WeakHashMap;
import me.jellysquid.mods.sodium.client.gl.device.CommandList;
import me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSection;
import me.jellysquid.mods.sodium.client.render.chunk.lists.ChunkRenderListIterable;
import me.jellysquid.mods.sodium.client.render.chunk.lists.SortedRenderLists;
import me.jellysquid.mods.sodium.client.render.chunk.lists.VisibleChunkCollector;
import me.jellysquid.mods.sodium.client.render.chunk.occlusion.OcclusionCuller;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import me.jellysquid.mods.sodium.client.render.viewport.CameraTransform;
import me.jellysquid.mods.sodium.client.render.viewport.Viewport;
import me.jellysquid.mods.sodium.client.world.cloned.ClonedChunkSectionCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
public abstract class FoldedSectionManagerMixin {
    @Shadow @Final private ClientLevel world;
    @Shadow @Final private Long2ReferenceMap<RenderSection> sectionByPosition;
    @Shadow @Final private ClonedChunkSectionCache sectionCache;
    @Shadow public abstract void scheduleRebuild(int x, int y, int z, boolean important);
    @Unique private FoldedSections cubism$collecting;
    @Unique private boolean cubism$rebuildingNeighbors;
    // Oculus keeps independent terrain and shadow lists and selects the active list at draw time.
    @Unique private final Map<ChunkRenderListIterable, FoldedSections> cubism$passes = new WeakHashMap<>();

    @Inject(method = "scheduleRebuild(IIIZ)V", at = @At(value = "INVOKE",
        target = "Lme/jellysquid/mods/sodium/client/world/cloned/ClonedChunkSectionCache;invalidate(III)V", shift = At.Shift.AFTER))
    private void cubism$rebuildNeighborMeshes(int x, int y, int z, boolean important, CallbackInfo ci) {
        cubism$dirtyFoldedNeighbors(x, y, z, important);
    }

    @Inject(method = {"onSectionAdded(III)V", "onSectionRemoved(III)V"}, at = @At("TAIL"))
    private void cubism$refreshNeighborData(int x, int y, int z, CallbackInfo ci) {
        if (PlanetLayouts.of(world) == null) return;
        sectionCache.invalidate(x, y, z);
        cubism$dirtyFoldedNeighbors(x, y, z, false);
    }

    @Unique
    private void cubism$dirtyFoldedNeighbors(int x, int y, int z, boolean important) {
        if (cubism$rebuildingNeighbors) return;
        var layout = PlanetLayouts.of(world);
        if (layout == null) return;
        // scheduleRebuild enters here on the render thread after draining Embeddium's async queue.
        cubism$rebuildingNeighbors = true;
        try {
            FoldedMeshNeighbors.dependentSections(world, layout, x, y, z, key -> {
                if (sectionByPosition.containsKey(key)) {
                    scheduleRebuild(SectionPos.x(key), SectionPos.y(key), SectionPos.z(key), important);
                }
            });
        } finally {
            cubism$rebuildingNeighbors = false;
        }
    }

    @Redirect(method = "createTerrainRenderList", at = @At(value = "INVOKE", target =
        "Lme/jellysquid/mods/sodium/client/render/chunk/occlusion/OcclusionCuller;findVisible(Lme/jellysquid/mods/sodium/client/render/chunk/occlusion/OcclusionCuller$Visitor;Lme/jellysquid/mods/sodium/client/render/viewport/Viewport;FZI)V"))
    private void cubism$collect(OcclusionCuller culler, OcclusionCuller.Visitor visitor, Viewport viewport,
            float distance, boolean occlusion, int frame) {
        var layout = PlanetLayouts.of(world);
        if (layout == null) {
            culler.findVisible(visitor, viewport, distance, occlusion, frame);
            return;
        }
        cubism$collecting = new FoldedSections(layout);
        cubism$collecting.collect(sectionByPosition.values(), viewport, distance, visitor, frame);
    }

    @Redirect(method = "createTerrainRenderList", at = @At(value = "INVOKE", target =
        "Lme/jellysquid/mods/sodium/client/render/chunk/lists/VisibleChunkCollector;createRenderLists()Lme/jellysquid/mods/sodium/client/render/chunk/lists/SortedRenderLists;"))
    private SortedRenderLists cubism$publish(VisibleChunkCollector collector) {
        var lists = collector.createRenderLists();
        if (cubism$collecting != null) {
            cubism$passes.put(lists, cubism$collecting);
            cubism$collecting = null;
        }
        return lists;
    }

    @Redirect(method = "renderLayer", at = @At(value = "INVOKE", target =
        "Lme/jellysquid/mods/sodium/client/render/chunk/ChunkRenderer;render(Lme/jellysquid/mods/sodium/client/render/chunk/ChunkRenderMatrices;Lme/jellysquid/mods/sodium/client/gl/device/CommandList;Lme/jellysquid/mods/sodium/client/render/chunk/lists/ChunkRenderListIterable;Lme/jellysquid/mods/sodium/client/render/chunk/terrain/TerrainRenderPass;Lme/jellysquid/mods/sodium/client/render/viewport/CameraTransform;)V"))
    private void cubism$draw(ChunkRenderer renderer, ChunkRenderMatrices matrices, CommandList commands,
            ChunkRenderListIterable lists, TerrainRenderPass pass, CameraTransform camera) {
        var faces = cubism$passes.get(lists);
        if (faces == null) renderer.render(matrices, commands, lists, pass, camera);
        else faces.draw(renderer, matrices, commands, pass, camera);
    }
}
