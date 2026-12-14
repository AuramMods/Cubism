# Cubism for Auram

This branch targets Minecraft 1.20.1, Forge 47.4.10 and Java 17. The Forge implementation lives under `src/forge`. The Fabric sources under `src/main` and `src/client` preserve the implementation at upstream revision `457704b` for reference during the port.

Build with `./gradlew build` on Java 17. Gradle looks in Auram’s Prism `minecraft/mods` directory for the compile-only Sable jar. It uses `2.0.5-port.1-auram.1` from Auram `caccffcf` or falls back to `2.0.5-port.1` from `4ca464af`. For another location, run `./gradlew build "-PsableJar=/absolute/path/to/sable-forge-1.20.1-2.0.5-port.1-auram.1.jar"`. The reobfuscated Cubism jar is in `build/libs`. Install matching versions on the client and server. Use a disposable instance while the port is in development.

To enable the seven-chunk flat planet in one save, copy `datapacks/auram-cubism` into that save's `datapacks` directory before starting the server. Its dimension ID is `auram:planet`. In Auram, use `/dimteleport auram:planet` to visit its arrival face. The datapack chooses the layer blocks and planet diameter. The generator stores each face upright in its own X strip. For this diameter the six face centers are at X = 0, 640, 1280, 1920, 2560 and 3200, with Z = 0.

When creating a world with a planet datapack enabled, open **More → Planet settings** to set the face width in chunks for a planet dimension. **Generator settings** opens its editable JSON and checks it against the loaded worldgen registries. Minecraft saves the override with the new world. Re-Create makes a separate world and keeps the source save intact.

## Make a planet from an existing dimension

With cheats enabled as the singleplayer owner or permission level 4 on a server, run `/cubism mirror <source> <destination> <width in chunks> [rounding in blocks]`. Press Tab to see the loaded source dimensions. Give each planet a fresh ID. For example, run any of these in the same save.

```mcfunction
/cubism mirror minecraft:overworld auram:terra35 35 64
/cubism mirror minecraft:the_nether auram:inferno 17 16
/cubism mirror midnight:the_midnight auram:midnight 17 16
/cubism mirror twilightforest:twilight_forest auram:twilight 17 16
```

The new ID appears in dimension suggestions immediately. Cubism saves the definition with the world and leaves the planet dormant across restarts until travel, pregeneration or another command such as `/execute in` opens it. On first use, Cubism loads the dimension and writes its ZIP into the save’s `datapacks` directory. Keep that ZIP with the save. Subsequent starts load the dimension normally.

The mirror generates fresh chunks from the world seed, using the source dimension type and biome source. Noise generators supply their noise settings. Flat worlds supply their layers and keep square edges. For custom generators such as Twilight Forest, Cubism uses Overworld terrain with the source biomes and omits structure sets. Builds, mod progression and dimension-specific scripts stay with the original. Oculus selects the source shader profile while Voxy stores each planet separately.

Width runs from 7 to 62,500 chunks per face edge. A width of 35 gives a 560-block edge, five times the length of the seven-chunk fixture. Rounding defaults to 16 blocks and accepts 1 to 128, up to half the face width. It shapes the terrain and sea near folds. For another size or rounding, create a second ID so both layouts can be compared.

### Travel between dimensions

With Dimensional Doors installed and permission to use `/dimteleport`, you can go straight from one planet to another in the same session.

```mcfunction
/dimteleport auram:terra35
/dimteleport auram:inferno
/dimteleport minecraft:overworld
```

With just a planet ID, Cubism looks for safe ground on its arrival face. Supply coordinates and optional yaw and pitch to choose the exact destination. A trip back to the dimension you left restores your departure position and view when safe, even after several planet hops. If the spot is blocked, Cubism searches nearby. For a different ordinary dimension it looks near spawn.

Cubism also provides `/cubism enter <planet>` at permission level 2. Anyone with a saved departure point can use `/cubism return`. During a pending trip this command cancels the landing.

The camera interpolates gravity turns on each rendered frame. Shoulder Surfing Reloaded and Smooth Third Person Camera (Smooth F5) follow the same horizon across face boundaries.

### Read a planet map

The FTB Chunks fullscreen map unfolds a planet into six squares. Read the middle row from left to right as West, Up, East and Down. North sits above Up and South sits below it. Press Space to center the map on your player. Waypoints and Auram chunk claims use the original world coordinates, so existing markers stay on their blocks.

Press F3 to see the current face and cube coordinates when full debug information is available.

### Pregenerate a planet

Run `/cubism pregen auram:terra35 chunky` once to queue all six faces with Chunky. Cubism starts each face when the preceding one finishes. It leaves existing active or paused Chunky jobs alone. Use `/cubism pregen auram:terra35 status` to check progress or `/cubism pregen auram:terra35 cancel` to stop the queue. For built-in pregeneration, use `/cubism pregen auram:terra35 surface`. The six squares cover the nominal surface. Flying past it can load more chunks, and Voxy converts saved chunks to distant terrain separately.

The [Auram port plan](docs/AURAM_FORGE_PORT.md) covers opt-in planet generation, gravity, Embeddium, Neo-Voxy, AuramBliss, FloodFill and Vapor. [DESIGN.md](DESIGN.md) describes the upstream implementation. See [LICENSE](LICENSE) for the MIT license.

The development archive keeps the compatible Cubism, Neo-Voxy, AuramCore and AuramBliss builds together. The [source manifest](distribution/auram.json) gives each revision and jar hash. The [installer](distribution/INSTALL.md) covers opt-in setup and rollback. The [development guide](docs/AURAM_DEVELOPMENT.md) records the in-game checks.
