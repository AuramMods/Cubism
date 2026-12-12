# Cubism for Auram

This branch targets Minecraft 1.20.1, Forge 47.4.10 and Java 17. The Forge implementation lives under `src/forge`. The Fabric sources under `src/main` and `src/client` preserve the implementation at upstream revision `457704b` for reference during the port.

Build with `./gradlew build`. The build uses Sable `2.0.5-port.1` from Auram as a compile-only dependency. If Auram is installed elsewhere, run `./gradlew build -PsableJar=/absolute/path/to/sable-forge-1.20.1-2.0.5-port.1.jar`. The jar is tracked in the Auram repository at `4ca464af` under `minecraft/mods`. The reobfuscated Cubism jar is in `build/libs`. Install matching versions on the client and server. Use a disposable instance while the port is in development.

To enable the seven-chunk flat planet in one save, copy `datapacks/auram-cubism` into that save's `datapacks` directory before starting the server. Its dimension ID is `auram:planet`. An operator can use `/cubism enter auram:planet` to visit the configured arrival face. Any player with a saved return point can use `/cubism return` to go back. If the departure point becomes obstructed, the command looks for a safe landing nearby. The datapack chooses the layer blocks and planet diameter. The generator stores each face upright in its own X strip. For this diameter the six face centers are at X = 0, 640, 1280, 1920, 2560 and 3200, with Z = 0.

When creating a world with a planet datapack enabled, open **More → Planet settings** to set the face width in chunks for a planet dimension. **Generator settings** opens its editable JSON and checks it against the loaded worldgen registries. Minecraft saves the override with the new world. Re-Create makes a separate world and keeps the source save intact.

The [Auram port plan](docs/AURAM_FORGE_PORT.md) covers opt-in planet generation, gravity, Embeddium, Neo-Voxy, AuramBliss, FloodFill and Vapor. [DESIGN.md](DESIGN.md) describes the upstream implementation. See [LICENSE](LICENSE) for the MIT license.

The development archive keeps the compatible Cubism, Neo-Voxy, AuramCore and AuramBliss builds together. The [source manifest](distribution/auram.json) gives each revision and jar hash. The [installer](distribution/INSTALL.md) covers opt-in setup and rollback. The [development guide](docs/AURAM_DEVELOPMENT.md) records the in-game checks.
