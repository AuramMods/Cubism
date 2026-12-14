package dev.cubism.worldgen;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import net.minecraft.resources.ResourceLocation;

public final class PlanetPack {
    private PlanetPack() {}

    public static String writeOverride(Path packs, ResourceLocation id, String json) throws IOException {
        // A per-dimension pack survives Re-Create and keeps the original dimension definition editable.
        String name = "cubism-" + UUID.nameUUIDFromBytes(id.toString().getBytes(StandardCharsets.UTF_8)) + ".zip";
        return save(packs, id, json, name, true);
    }

    static Path path(Path packs, ResourceLocation id) {
        // Neither separator is legal in an ID. Distinct paths must not share a pack name.
        return packs.resolve("cubism-" + id.getNamespace() + "=" + id.getPath().replace('/', '+') + ".zip");
    }

    static void create(Path packs, ResourceLocation id, String json) throws IOException {
        Files.createDirectories(packs);
        save(packs, id, json, path(packs, id).getFileName().toString(), false);
    }

    private static String save(Path packs, ResourceLocation id, String json, String name, boolean replace) throws IOException {
        Path staged = Files.createTempFile(packs, "cubism-settings-", ".tmp");
        try {
            try (var zip = new ZipOutputStream(Files.newOutputStream(staged))) {
                write(zip, "pack.mcmeta", "{\"pack\":{\"pack_format\":15,\"description\":\"Planet settings for " + id + "\"}}");
                write(zip, "data/" + id.getNamespace() + "/dimension/" + id.getPath() + ".json", json);
            }
            // The pack finder sees only complete ZIPs. Repeating a mirror command must never change existing terrain.
            if (replace) Files.move(staged, packs.resolve(name), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            else Files.move(staged, packs.resolve(name));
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
}
