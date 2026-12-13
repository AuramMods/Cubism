package dev.cubism.client.embeddium;

import dev.cubism.client.PlanetLightmaps;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Collections;
import java.util.Iterator;
import java.util.function.Predicate;

import me.jellysquid.mods.sodium.client.gl.device.CommandList;
import me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSection;
import me.jellysquid.mods.sodium.client.render.chunk.lists.ChunkRenderList;
import me.jellysquid.mods.sodium.client.render.chunk.lists.ChunkRenderListIterable;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import me.jellysquid.mods.sodium.client.render.chunk.occlusion.OcclusionCuller;
import me.jellysquid.mods.sodium.client.render.chunk.region.RenderRegion;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import me.jellysquid.mods.sodium.client.render.viewport.CameraTransform;
import me.jellysquid.mods.sodium.client.render.viewport.Viewport;
import me.jellysquid.mods.sodium.client.util.iterator.ReversibleObjectArrayIterator;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class FoldedSections {
    private final PlanetLayout layout;
    private final Map<Face, Batch> faces = new EnumMap<>(Face.class);
    private record Visible(RenderSection section, Face face, double distance) {}

    public static Predicate<Object> auxiliaryBatch() {
        return AuxiliaryLists.class::isInstance;
    }

    private record AuxiliaryLists(ObjectArrayList<ChunkRenderList> lists) implements ChunkRenderListIterable {
        public Iterator<ChunkRenderList> iterator(boolean reverse) {
            return new ReversibleObjectArrayIterator<>(lists, reverse);
        }
    }

    private static final class Batch {
        final Map<RenderRegion, ChunkRenderList> regions = new IdentityHashMap<>();
        final ObjectArrayList<ChunkRenderList> sorted = new ObjectArrayList<>();
        final AuxiliaryLists auxiliary = new AuxiliaryLists(sorted);
        void add(RenderSection section) {
            var list = regions.computeIfAbsent(section.getRegion(), region -> {
                var chunks = new ChunkRenderList(region);
                sorted.add(chunks);
                return chunks;
            });
            list.add(section);
        }
    }

    public FoldedSections(PlanetLayout layout) {
        this.layout = layout;
    }

    public void collect(Collection<RenderSection> sections, Viewport viewport, float distance,
                        OcclusionCuller.Visitor visitor, int frame) {
        var origin = viewport.getTransform();
        var from = layout.region(Mth.floor(origin.x), Mth.floor(origin.z));
        if (from == null) return;
        var visible = new ArrayList<Visible>();
        for (var section : sections) {
            var storage = new Vec3(section.getCenterX(), section.getCenterY(), section.getCenterZ());
            Face face = layout.region(section.getCenterX(), section.getCenterZ());
            if (face == null) continue;
            var p = layout.toStorage(from, layout.toCube(face, storage));
            double dx = Math.abs(p.x - origin.x), dy = Math.abs(p.y - origin.y), dz = Math.abs(p.z - origin.z);
            if (Math.max(dx, Math.max(dy, dz)) > distance + 9) continue;
            // All face rotations permute the axes, so a folded section still fits a 16-block cube.
            if (!viewport.isBoxVisible(Mth.floor(p.x), Mth.floor(p.y), Mth.floor(p.z), 9)) continue;
            visible.add(new Visible(section, face, dx * dx + dy * dy + dz * dz));
        }
        visible.sort(Comparator.comparingDouble(Visible::distance));
        for (var v : visible) {
            v.section.setLastVisibleFrame(frame);
            visitor.visit(v.section, true);
            if (v.section.getFlags() != 0) faces.computeIfAbsent(v.face, unused -> new Batch()).add(v.section);
        }
    }

    public void draw(ChunkRenderer renderer, ChunkRenderMatrices matrices, CommandList commands,
                     TerrainRenderPass pass, CameraTransform camera) {
        var from = layout.region(Mth.floor(camera.x), Mth.floor(camera.z));
        if (from == null) return;
        Vec3 cube = layout.toCube(from, new Vec3(camera.x, camera.y, camera.z));
        for (var entry : faces.entrySet()) {
            Face face = entry.getKey();
            if (face == from && pass == DefaultTerrainRenderPasses.CUTOUT) continue;
            var p = layout.toStorage(face, cube);
            var basis = new Matrix4f();
            for (int axis = 0; axis < 3; axis++) {
                var unit = new Vec3(axis == 0 ? 1 : 0, axis == 1 ? 1 : 0, axis == 2 ? 1 : 0);
                var r = from.unrotate(face.rotate(unit));
                basis.setColumn(axis, new org.joml.Vector4f((float)r.x, (float)r.y, (float)r.z, 0));
            }
            var modelView = new Matrix4f(matrices.modelView()).mul(basis);
            drawFace(face, renderer, new ChunkRenderMatrices(matrices.projection(), modelView), commands,
                entry.getValue().auxiliary, pass, new CameraTransform(p.x, p.y, p.z));
        }
        if (pass == DefaultTerrainRenderPasses.CUTOUT) {
            // Voxy composites once, after all near depth writers, even from orbit with no near sections.
            var primary = faces.get(from);
            drawFace(from, renderer, matrices, commands, reverse -> primary == null ? Collections.emptyIterator()
                : new ReversibleObjectArrayIterator<>(primary.sorted, reverse), pass, camera);
        }
    }

    private static void drawFace(Face face, ChunkRenderer renderer, ChunkRenderMatrices matrices, CommandList commands,
                                 ChunkRenderListIterable sections, TerrainRenderPass pass, CameraTransform camera) {
        Face previous = PlanetLightmaps.selectFace(face);
        try {
            renderer.render(matrices, commands, sections, pass, camera);
        } finally {
            PlanetLightmaps.selectFace(previous);
        }
    }
}
