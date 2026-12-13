# Auram planet development kit

This overlay targets a disposable copy of the Auram Forge 47.4.10 / Minecraft 1.20.1 instance on Java 17. Use the base instance’s Embeddium, Oculus, GLA and Prism launch settings. The kit contains the matched changes and two optional world definitions.

1. Close the copied instance. Back up its mods, shaderpacks, configs, options, saves and Voxy data together. Keep players' pre-upgrade dimension definitions with their saves.
2. Compare the installed jars with the SHA-256 hashes in `sources.json`. Keep any jars that already match. Install the remaining bundled jars in the copy’s `minecraft/mods` directory and remove any superseded versions of the same mod. Replace the complete `shaderpacks/AuramBliss` directory with the bundled tree. Keep the instance's `AuramBliss.txt` shader options.
3. Keep Global Server Config from the Auram base. With the matched Neo-Voxy and AuramCore builds, Auram loads the server's LOD settings from `config/serverconfig/voxy-server.toml`. To keep custom settings from Neo-Voxy 0.4.70, copy those values from `config/voxy-server.toml` before launch. A standalone Forge server without the redirector uses `<world>/serverconfig/voxy-server.toml`.
4. Copy optional-save-datapacks/auram-cubism into saves/<world>/datapacks to add the seven-chunk flat planet auram:planet. The optional auram-noise-planet directory adds a separate generated planet auram:noise_folded. Keep the saved generator settings of existing planets.
5. Open the world using the existing Auram GLA launch configuration. With command permission level 2 use /cubism enter auram:planet or /cubism enter auram:noise_folded. Let the destination load. A player with a saved departure point can use /cubism return. Running return during pending entry cancels that entry.
6. For rollback, return players home and close the game and server. Archive the upgraded save, planet caches and matching artifacts separately. Restore all pre-upgrade directories from the same backup, then reopen the world. Keep the original shader option sidecar and any pre-existing planet provider.

sources.json identifies the editable commits for Cubism, AuramCore, Neo-Voxy, Optics, and the Auram pack. SHA256SUMS covers every other kit file. The Cubism checkout contains docs/AURAM_DEVELOPMENT.md, docs/AURAM_RENDER_VERIFICATION.md and docs/AURAM_PLANET_PERFORMANCE.md.
