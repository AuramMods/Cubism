package dev.cubism.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.cubism.Cubism;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.worldgen.OrbitalSurface;
import dev.cubism.network.PlanetLayouts;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = Cubism.ID, value = Dist.CLIENT)
public final class OrbitalView {
    private static final int SIDE = OrbitalSurface.SIDE;
    private static OrbitalSurface baked;
    private static VertexBuffer mesh;

    private OrbitalView() {}

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static void clear() {
        if (mesh != null) mesh.close();
        mesh = null;
        baked = null;
    }

    // Neighboring cells share radial heights at their corners, including along all twelve folds.
    private static BlockPos corner(PlanetLayout.Face face, int i, int j) {
        var key = face.rotate(new Vec3(2 * i - SIDE, SIDE, 2 * j - SIDE));
        return new BlockPos((int)key.x, (int)key.y, (int)key.z);
    }

    private static void bake(OrbitalSurface surface, PlanetLayout layout, Registry<Biome> biomes) {
        clear();
        Map<BlockPos, int[]> corners = new HashMap<>();
        for (var face : PlanetLayout.Face.values()) {
            if (face == PlanetLayout.Face.SPACE) continue;
            for (int i = 0; i < SIDE; i++) {
                for (int j = 0; j < SIDE; j++) {
                    var sample = surface.cell(face, i, j);
                    if (sample == null) continue;
                    for (int di = 0; di <= 1; di++) {
                        for (int dj = 0; dj <= 1; dj++) {
                            var shared = corners.computeIfAbsent(corner(face, i + di, j + dj), k -> new int[2]);
                            shared[0] += sample.height();
                            shared[1]++;
                        }
                    }
                }
            }
        }
        baked = surface;
        if (corners.isEmpty()) return;
        var builder = new BufferBuilder(6 * SIDE * SIDE * 4 * 16);
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (var face : PlanetLayout.Face.values()) {
            if (face == PlanetLayout.Face.SPACE) continue;
            float shade = switch (face) {
                case UP -> 1;
                case DOWN -> 0.5f;
                case EAST, WEST -> 0.7f;
                default -> 0.85f;
            };
            for (int i = 0; i < SIDE; i++) {
                for (int j = 0; j < SIDE; j++) {
                    var sample = surface.cell(face, i, j);
                    if (sample == null) continue;
                    int rgb = sample.color(biomes);
                    for (int k = 0; k < 4; k++) {
                        var node = corner(face, i + (k >= 2 ? 1 : 0), j + (k == 1 || k == 2 ? 1 : 0));
                        var shared = corners.get(node);
                        double radius = Math.max(0, layout.radius() + (double)shared[0] / shared[1] - 2);
                        double step = radius / SIDE;
                        builder.vertex(node.getX() * step, node.getY() * step, node.getZ() * step)
                            .color((int)((rgb >> 16 & 255) * shade), (int)((rgb >> 8 & 255) * shade),
                                (int)((rgb & 255) * shade), 255).endVertex();
                    }
                }
            }
        }
        mesh = new VertexBuffer(VertexBuffer.Usage.STATIC);
        mesh.bind();
        try {
            mesh.upload(builder.end());
        } finally {
            VertexBuffer.unbind();
        }
    }

    @SubscribeEvent
    public static void draw(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        var camera = event.getCamera();
        var level = camera.getEntity().level();
        var layout = PlanetLayouts.of(level);
        if (layout == null || layout.region(camera.getBlockPosition().getX(), camera.getBlockPosition().getZ()) != PlanetLayout.Face.SPACE) return;
        var surface = PlanetLayouts.surface(level);
        if (surface == null) return;
        if (baked != surface) bake(surface, layout, level.registryAccess().registryOrThrow(Registries.BIOME));
        if (mesh == null) return;
        Vec3 eye = layout.toCube(PlanetLayout.Face.SPACE, camera.getPosition());
        // Keep the sky mesh inside the projection even when the terrain far plane is close.
        double scale = Math.min(1, 48 / (eye.length() + layout.radius() * 2.0 + 256));
        var matrix = new Matrix4f(event.getPoseStack().last().pose())
            .translate((float)(-eye.x * scale), (float)(-eye.y * scale), (float)(-eye.z * scale)).scale((float)scale);
        RenderSystem.depthMask(false);
        mesh.bind();
        try {
            ShaderInstance shader = ModList.get().isLoaded("oculus") ? OculusSky.shader() : null;
            if (shader == null) shader = GameRenderer.getPositionColorShader();
            mesh.drawWithShader(matrix, event.getProjectionMatrix(), shader);
        } finally {
            VertexBuffer.unbind();
            RenderSystem.depthMask(true);
        }
    }

    private static final class OculusSky {
        private static ShaderInstance shader() {
            var pipeline = net.irisshaders.iris.Iris.getPipelineManager().getPipelineNullable();
            if (pipeline instanceof net.irisshaders.iris.pipeline.ShaderRenderingPipeline shaders) {
                // AFTER_SKY has phase NONE, which would otherwise route position-color through the lines program.
                return shaders.getShaderMap().getShader(net.irisshaders.iris.pipeline.programs.ShaderKey.SKY_BASIC_COLOR);
            }
            return null;
        }
    }
}
