package dev.cubism.client;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.mixin.PlanetCreationAccess;
import dev.cubism.worldgen.PlanetGenerator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.dimension.LevelStem;

public final class PlanetCreationScreen extends Screen {
    private static final List<Face> ARRIVAL_FACES = List.of(Face.UP, Face.EAST, Face.DOWN, Face.WEST, Face.SOUTH, Face.NORTH);
    private final CreateWorldScreen parent;
    private final List<ResourceLocation> planets;
    private ResourceLocation selected;
    private String diameter;
    private Face arrivalFace;
    private EditBox size;
    private CycleButton<Face> arrival;
    private JsonObject editedGenerator;
    private Component error;

    public PlanetCreationScreen(CreateWorldScreen parent, List<ResourceLocation> planets) {
        super(Component.translatable("cubism.create.planets"));
        this.parent = parent;
        this.planets = planets;
        select(planets.get(0));
    }

    public static List<ResourceLocation> dimensions(WorldCreationContext settings) {
        return settings.datapackDimensions().entrySet().stream()
            .filter(entry -> entry.getValue().generator() instanceof PlanetGenerator)
            .map(entry -> entry.getKey().location()).sorted().toList();
    }

    private void select(ResourceLocation id) {
        selected = id;
        editedGenerator = null;
        var stem = parent.getUiState().getSettings().datapackDimensions().get(id);
        var generator = (PlanetGenerator)stem.generator();
        diameter = Integer.toString(generator.layout().diameterChunks());
        arrivalFace = generator.spawnFace();
        error = null;
    }

    @Override
    protected void init() {
        int left = width / 2 - 105;
        int top = panelTop();
        var chooser = addRenderableWidget(CycleButton.<ResourceLocation>builder(id -> Component.literal(id.toString()))
            .withValues(planets).withInitialValue(selected)
            .create(left, top, 210, 20, Component.translatable("cubism.create.dimension"), (button, id) -> {
                select(id);
                size.setValue(diameter);
                arrival.setValue(arrivalFace);
            }));
        chooser.active = planets.size() > 1;
        size = addRenderableWidget(new EditBox(font, left, top + 41, 210, 20, Component.translatable("cubism.create.diameter")));
        size.setMaxLength(5);
        size.setValue(diameter);
        arrival = addRenderableWidget(CycleButton.<Face>builder(
                face -> Component.translatable("cubism.create.face." + faceName(face)))
            .withValues(ARRIVAL_FACES).withInitialValue(arrivalFace)
            .create(left, top + 87, 210, 20, Component.translatable("cubism.create.arrival_face"), (button, face) -> {
                arrivalFace = face;
                error = null;
            }));
        var advanced = addRenderableWidget(Button.builder(Component.translatable("cubism.create.generator"), button -> {
            var json = currentStem().getAsJsonObject("generator");
            if (editedGenerator != null) json = editedGenerator.deepCopy();
            writeSettings(json);
            minecraft.setScreen(new PlanetGeneratorEditor(this, parent.getUiState().getSettings(), json, (result, generator) -> {
                editedGenerator = result;
                diameter = Integer.toString(generator.layout().diameterChunks());
                arrivalFace = generator.spawnFace();
            }));
        }).bounds(left, top + 113, 210, 20).build());
        var apply = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> apply())
            .bounds(left, top + 139, 100, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
            .bounds(left + 110, top + 139, 100, 20).build());
        size.setResponder(value -> {
            diameter = value;
            error = null;
            advanced.active = apply.active = validSize();
        });
        advanced.active = apply.active = validSize();
        setInitialFocus(size);
    }

    private int panelTop() {
        return height / 2 - 72;
    }

    private static String faceName(Face face) {
        return Direction.valueOf(face.name()).getSerializedName();
    }

    private void writeSettings(JsonObject generator) {
        generator.addProperty("diameter_chunks", Integer.parseInt(diameter));
        if (arrivalFace == Face.UP) generator.remove("spawn_face");
        else generator.addProperty("spawn_face", faceName(arrivalFace));
    }

    private boolean validSize() {
        try {
            int chunks = Integer.parseInt(diameter);
            return chunks >= 7 && chunks <= 62500;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    private JsonObject currentStem() {
        var context = parent.getUiState().getSettings();
        var ops = RegistryOps.create(JsonOps.INSTANCE, context.worldgenLoadContext());
        return LevelStem.CODEC.encodeStart(ops, context.datapackDimensions().get(selected))
            .getOrThrow(false, message -> LogUtils.getLogger().error("Encoding planet {}: {}", selected, message))
            .getAsJsonObject();
    }

    private void apply() {
        var context = parent.getUiState().getSettings();
        var stem = context.datapackDimensions().get(selected);
        var generator = (PlanetGenerator)stem.generator();
        if (editedGenerator == null && generator.layout().diameterChunks() == Integer.parseInt(diameter)
                && generator.spawnFace() == arrivalFace) {
            onClose();
            return;
        }
        var access = (PlanetCreationAccess)parent;
        var config = context.dataConfiguration();
        var packs = access.cubism$packs(config);
        if (packs == null) return;
        try {
            var json = currentStem();
            if (editedGenerator != null) json.add("generator", editedGenerator.deepCopy());
            writeSettings(json.getAsJsonObject("generator"));
            String pack = writeOverride(packs.getFirst(), selected, new GsonBuilder().setPrettyPrinting().create().toJson(json));
            var repo = packs.getSecond();
            var enabled = new ArrayList<>(repo.getSelectedIds());
            enabled.remove(pack);
            enabled.add(pack);
            repo.reload();
            repo.setSelected(enabled);
            var disabled = repo.getAvailableIds().stream().filter(id -> !enabled.contains(id)).toList();
            access.cubism$apply(repo, new WorldDataConfiguration(new DataPackConfig(enabled, disabled),
                config.enabledFeatures()), access::cubism$choosePacks);
        } catch (IOException | RuntimeException failure) {
            LogUtils.getLogger().error("Could not save planet settings for {}", selected, failure);
            error = Component.translatable("cubism.create.error");
        }
    }

    private static String writeOverride(Path packs, ResourceLocation id, String json) throws IOException {
        // A per-dimension pack survives Re-Create and keeps the original dimension definition editable.
        String name = "cubism-" + UUID.nameUUIDFromBytes(id.toString().getBytes(StandardCharsets.UTF_8)) + ".zip";
        Path staged = Files.createTempFile(packs, "cubism-settings-", ".tmp");
        try {
            try (var zip = new ZipOutputStream(Files.newOutputStream(staged))) {
                write(zip, "pack.mcmeta", "{\"pack\":{\"pack_format\":15,\"description\":\"Planet settings for " + id + "\"}}");
                write(zip, "data/" + id.getNamespace() + "/dimension/" + id.getPath() + ".json", json);
            }
            Files.move(staged, packs.resolve(name), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(staged);
        }
        return "file/" + name;
    }

    private static void write(ZipOutputStream zip, String name, String contents) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(contents.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics);
        int top = panelTop();
        graphics.drawCenteredString(font, title, width / 2, top - 19, 0xffffff);
        int left = width / 2 - 105;
        graphics.drawString(font, Component.translatable("cubism.create.diameter"), left, top + 29, 0xffffff);
        graphics.drawString(font, error == null ? Component.translatable("cubism.create.range") : error,
            left, top + 66, error == null && validSize() ? 0xaaaaaa : 0xff8888);
        super.render(graphics, mouseX, mouseY, partial);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
