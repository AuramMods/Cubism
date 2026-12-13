# Cubism for Auram

This branch targets Minecraft 1.20.1, Forge 47.4.10 and Java 17. The Forge implementation lives under `src/forge`. The Fabric sources under `src/main` and `src/client` preserve the implementation at upstream revision `457704b` for reference during the port.

Build with `./gradlew build` on Java 17. Gradle looks in Auram’s Prism `minecraft/mods` directory for the compile-only Sable jar. It uses `2.0.5-port.1-auram.1` from Auram `caccffcf` or falls back to `2.0.5-port.1` from `4ca464af`. For another location, run `./gradlew build "-PsableJar=/absolute/path/to/sable-forge-1.20.1-2.0.5-port.1-auram.1.jar"`. The reobfuscated Cubism jar is in `build/libs`. Install matching versions on the client and server. Use a disposable instance while the port is in development.

To enable the seven-chunk flat planet in one save, copy `datapacks/auram-cubism` into that save's `datapacks` directory before starting the server. Its dimension ID is `auram:planet`. An operator can use `/cubism enter auram:planet` to visit the configured arrival face. Any player with a saved return point can use `/cubism return` to go back. If the departure point becomes obstructed, the command looks for a safe landing nearby. The datapack chooses the layer blocks and planet diameter. The generator stores each face upright in its own X strip. For this diameter the six face centers are at X = 0, 640, 1280, 1920, 2560 and 3200, with Z = 0.

When creating a world with a planet datapack enabled, open **More → Planet settings** to set the face width in chunks for a planet dimension. **Generator settings** opens its editable JSON and checks it against the loaded worldgen registries. Minecraft saves the override with the new world. Re-Create makes a separate world and keeps the source save intact.

## Make a planet from an existing dimension

With cheats enabled as the singleplayer owner or permission level 4 on a server, run `/cubism mirror <source> <destination> <width in chunks> [rounding in blocks]`. Press Tab to see the loaded source dimensions. Give each planet a fresh ID. For example, run any of these in the same save.

```mcfunction
/cubism mirror minecraft:overworld auram:terra35 35 64
/cubism mirror minecraft:the_nether auram:inferno 17 16
/cubism mirror midnight:the_midnight auram:midnight 17 16
/cubism mirror twilightforest:twilight_forest auram:twilight 17 16
```

Save and quit once after creating the planets, then reopen the world. On a dedicated server, restart it. Minecraft loads dimensions at startup. Each command writes one ZIP in the save’s `datapacks` directory. Keep these packs with the save. Use `/cubism enter auram:terra35` to visit and `/cubism return` to go back before entering another planet.

The mirror generates fresh chunks from the world seed, using the source dimension type and biome source. Noise generators supply their noise settings. Flat worlds supply their layers and keep square edges. For custom generators such as Twilight Forest, Cubism uses Overworld terrain with the source biomes and omits structure sets. Builds, mod progression and dimension-specific scripts stay with the original. Oculus selects the source shader profile while Voxy stores each planet separately.

Width runs from 7 to 62,500 chunks per face edge. A width of 35 gives a 560-block edge, five times the length of the seven-chunk fixture. Rounding defaults to 16 blocks and accepts 1 to 128, up to half the face width. It shapes the terrain and sea near folds. For another size or rounding, create a second ID so both layouts can be compared.

### Pregenerate a planet

`/cubism pregen auram:terra35 surface` queues all six faces. Use `/cubism pregen auram:terra35 status` to check progress or `/cubism pregen auram:terra35 cancel` to stop. With Chunky installed, `/cubism pregen auram:terra35 chunky` prints clickable commands. Select the world and square shape once, then run each face’s `corners` command followed by `/chunky start`. Let each task finish before starting the next. The six squares cover the nominal surface. Flying past it can load more chunks, and Voxy converts saved chunks to distant terrain separately.

The [Auram port plan](docs/AURAM_FORGE_PORT.md) covers opt-in planet generation, gravity, Embeddium, Neo-Voxy, AuramBliss, FloodFill and Vapor. [DESIGN.md](DESIGN.md) describes the upstream implementation. See [LICENSE](LICENSE) for the MIT license.

The development archive keeps the compatible Cubism, Neo-Voxy, AuramCore and AuramBliss builds together. The [source manifest](distribution/auram.json) gives each revision and jar hash. The [installer](distribution/INSTALL.md) covers opt-in setup and rollback. The [development guide](docs/AURAM_DEVELOPMENT.md) records the in-game checks.
