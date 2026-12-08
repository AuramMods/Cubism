# Cubism for Auram

This branch targets Minecraft 1.20.1, Forge 47.4.10 and Java 17. The Forge implementation lives under `src/forge`. The Fabric sources under `src/main` and `src/client` preserve the implementation at upstream revision `457704b` for reference during the port.

Build with `./gradlew build`. The reobfuscated mod jar is in `build/libs`. Install matching versions on the client and server. Use a disposable instance while the port is in development.

The [Auram port plan](docs/AURAM_FORGE_PORT.md) covers opt-in planet generation, gravity, Embeddium, Neo-Voxy, AuramBliss, FloodFill and Vapor. [DESIGN.md](DESIGN.md) describes the upstream implementation. See [LICENSE](LICENSE) for the MIT license.
