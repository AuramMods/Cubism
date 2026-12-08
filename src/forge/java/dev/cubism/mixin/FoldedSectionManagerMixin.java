package dev.cubism.mixin;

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
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
public abstract class FoldedSectionManagerMixin {
    @Shadow @Final private ClientLevel world;
    @Shadow @Final private Long2ReferenceMap<RenderSection> sectionByPosition;
    @Unique private FoldedSections cubism$collecting;
    // Oculus keeps independent terrain and shadow lists and selects the active list at draw time.
    @Unique private final Map<ChunkRenderListIterable, FoldedSections> cubism$passes = new WeakHashMap<>();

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
