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

## Near mesh handoff and water

Neo-Voxy revision `c78ea646` accumulates the coverage of every regular solid batch in the layer. The QA probe delayed only the east strip's geometry iterator. This kept the upper face active while testing whether cached geometry filled the missing near mesh. On the previous build the published readiness set contained zero upper-face and zero east-face sections with the marker mesh present.

| East mesh state | Ready upper / east sections | Regular depth at the marker | Packed Voxy opaque depth | Magenta pixels |
|---|---:|---:|---:|---:|
| Ready | 20 / 21 | 0.998584 | 1.000000 | 18,512 |
| Delayed | 20 / 0 | 1.000000 | 0.531653 | 18,492 |
| Restored | 20 / 21 | — | — | 18,529 |
| Restored with a three-block slot removed | 20 / 21 | 1.000000 | 1.000000 | 13,200 |

The slot removed 168 blocks at Z = −1 through +1. After the edit the previous renderer still showed 18,654 magenta pixels. Depths above are raw values from separate projections, sampled at the center of the upscaled active viewport. A value of 1 is clear. The local replays are `coverage-control` and `coverage-fixed`.

The water replay used an east-face stone basin and a camera at `91.5 110 0.5` with yaw 90 and pitch 68.2. With the east mesh withheld, 30 upper-face sections remained ready. The packed opaque and front depths were 0.735393 and 0.680035 at the center. Direct reads from the matching opaque and translucent Voxy textures returned the same pair with GL error zero. With the east mesh restored, all 35 east-face sections returned and both packed Voxy channels cleared at the center. The local scene and capture directory are `handoff-water.txt` and `coverage-water`.

## Server Vapor and wind subscriptions

Cubism `25db9da` publishes the field transform for the player's actual level. AuramCore `8454e448` uses it to select Vapor emitters and pulses. AuramCore `649749ee` also selects continuous wind and gusts in that frame. Both retain the machine's storage position in the delivered update. Build Core from the 1.0.314 source line with `./gradlew --offline clean reobfJarJar "-PauramAdaptJar=<absolute path to AuramAdapt-3.0.4.jar>"`. The bundled production artifact is `build/libs/auram-1.0.314-all.jar`.

The integrated-server fixture uses the Kitchen Sink origin, AuramBliss, GLA and a disposable save. At upper-face storage position `52.5 70 0.5`, the player subscribed to an explicit east-face source at `584 75 1`. Both the shipped and modified clients reported that the chunk was loaded and Vapor interest was enabled. A probe at the client receiver recorded the following updates.

| Scene | Shipped AuramCore 1.0.314 | Folded subscriptions |
|---|---|---|
| Overworld source at `55 72 0` | One emitter and pulse, then one removal | Same payloads |
| East-face source viewed from above | No Vapor payload | One emitter and pulse, then one removal at the original anchor |
| Wind source on the east face | — | One continuous source and one gust. Moving to `0.5 70 0.5` cleared the wind frame. Returning restored the source without repeating the gust. Stopping it cleared the frame. |

The raw logs and replay scripts are in the cache directory above. Replay `replay-field-control.sh`, `replay-field-distance.sh` and `replay-field-wind.sh` with a new output directory name. The captured runs are `field-control-origin`, `field-folded-origin` and `field-wind-clean`. Each ended in the planet on AuramBliss with a zero GL error in the snapshot. These captures measure source delivery. Smoke density, obstacle placement, GPU wind direction and lighting need separate cell and image readbacks.
