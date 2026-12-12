package dev.cubism.client;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.cubism.worldgen.PlanetGenerator;
import java.util.function.BiConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.chunk.ChunkGenerator;

final class PlanetGeneratorEditor extends Screen {
    private final Screen parent;
    private final WorldCreationContext context;
    private final BiConsumer<JsonObject, PlanetGenerator> accept;
    private String draft;
    private MultiLineEditBox editor;
    private Component error;

    PlanetGeneratorEditor(Screen parent, WorldCreationContext context, JsonObject generator,
                          BiConsumer<JsonObject, PlanetGenerator> accept) {
        super(Component.translatable("cubism.create.generator"));
        this.parent = parent;
        this.context = context;
        this.accept = accept;
        draft = new GsonBuilder().setPrettyPrinting().create().toJson(generator);
    }

    @Override
    protected void init() {
        int panel = Math.min(500, width - 32);
        editor = addRenderableWidget(new MultiLineEditBox(font, (width - panel) / 2, 31, panel, height - 110,
            CommonComponents.EMPTY, title));
        editor.setValue(draft);
        editor.setValueListener(value -> {
            draft = value;
            error = null;
        });
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> apply())
            .bounds(width / 2 - 105, height - 29, 100, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
            .bounds(width / 2 + 5, height - 29, 100, 20).build());
        setInitialFocus(editor);
    }

    private void apply() {
        try {
            var json = JsonParser.parseString(draft).getAsJsonObject();
            var ops = RegistryOps.create(JsonOps.INSTANCE, context.worldgenLoadContext());
            var decoded = ChunkGenerator.CODEC.parse(ops, json);
            if (decoded.error().isPresent()) {
                error = Component.literal(decoded.error().get().message());
                return;
            }
            if (!(decoded.result().orElseThrow() instanceof PlanetGenerator planet)) {
                error = Component.translatable("cubism.create.planet_generator_required");
                return;
            }
            accept.accept(json, planet);
            onClose();
        } catch (RuntimeException invalid) {
            error = Component.literal(invalid.getMessage() == null ? invalid.toString() : invalid.getMessage());
        }
    }

    @Override
    public void tick() {
        editor.tick();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 13, 0xffffff);
        if (error != null) {
            int line = height - 74;
            int panel = Math.min(500, width - 32);
            for (var text : font.split(error, panel)) {
                if (line + font.lineHeight > height - 31) break;
                graphics.drawString(font, text, (width - panel) / 2, line, 0xff8888);
                line += font.lineHeight;
            }
        }
        super.render(graphics, mouseX, mouseY, partial);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
