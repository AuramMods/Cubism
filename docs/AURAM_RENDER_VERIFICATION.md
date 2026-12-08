# Auram planet renderer verification

## Cached terrain across an edge

The fixture uses the seven-chunk flat planet in `datapacks/auram-cubism`. From its upper face the camera can see a wall whose blocks live in the east strip. On the test Mac, Embeddium reported OpenGL 4.6.0 Metal through GLA 1.0.1. Oculus selected AuramBliss. The hidden client used Forge 47.4.10, Embeddium 0.3.31, Oculus 1.8.0, a 1280×720 window and a five-chunk near distance. The active Voxy depth attachments measured 1088×612.

| Tested artifact | Source revision | SHA-256 of jar used in game |
|---|---|---|
| Cubism Forge | `b354591` | `4dd4787110487192d7c1a65aa784ee25d2cda260c91c86408579fdb08d3b8800` |
| Neo-Voxy Forge client | `ad336039` | `504c71745677266312bdb47eae85f1c91aa4babb2a685658fb87e69c84951193` |

1. Build Cubism with `./gradlew build`. In the Neo-Voxy checkout, build with `./gradlew test slimJar` from `editions/forge-1.20.1-client`. Use the resulting production jars from each project's `build/libs`.
2. In a disposable instance, enter the planet with `/cubism enter auram:planet`. Switch to spectator and teleport to `48.5 83 0.5 -90 51`. Set time to noon and weather to clear.
3. Capture the empty scene. Fill `584 78 -4` through `591 84 4` with magenta concrete, capture the scene, then replace those blocks with air and capture again. Allow the server cache to publish each edit. For the LOD-only run the QA probe suppresses regular terrain draws and their readiness masks throughout the sequence.
4. Read the opaque and translucent depth attachments owned by `IrisVoxyRenderPipeline`. Count captured pixels with red and blue both above 60 and both above 1.4 times green. Compare at the same camera position with regular terrain enabled.

| Capture | Magenta pixels, Voxy only | Magenta pixels, regular reference | Center depth, Voxy opaque | Center depth, Voxy translucent |
|---|---:|---:|---:|---:|
| Empty | 0 | 0 | 1.000000 | 1.000000 |
| Wall placed | 18,655 | 18,505 | 0.997069 | 0.997069 |
| Wall removed | 0 | 0 | 1.000000 | 1.000000 |

The two marker masks had 99.13% intersection over union. In the control build with folded demand and the previous GPU transforms, the same placed wall produced zero magenta pixels with regular geometry suppressed. Every reported depth read returned GL error zero. This scene covers one opaque edit viewed from the upper face. Water, a late near mesh over a deeper surface, orbital views, Vapor, and FloodFill require separate replays.

The local runner inputs, screenshots and raw logs are in `~/Library/Caches/CubismForgeBaseline.zHANSGry`. The Voxy-only replay command from that directory is `zsh replay-fold-gpu.sh <new-work-directory-name>`. Its scene is `fold-lod-scene.txt`; the recorded run is `gpu-marker-verification`. The previous GPU control is `gpu-marker-control` and the regular reference is `near-fold-1`.
