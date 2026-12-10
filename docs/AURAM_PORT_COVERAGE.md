# Forge port coverage by upstream mixin

Reference revision `457704b`. Each row links the upstream implementation and lists its declared injection selectors or accessor names. An empty selector column indicates a source with no explicit method, accessor or invoker selector. An open row still needs a verified Forge implementation or a pack-specific decision. The integration notes above each table identify the owner.

[In-game verification](AURAM_RENDER_VERIFICATION.md) · [Port and acceptance plan](AURAM_FORGE_PORT.md)

## cubism.client.mixins.json

Client presentation, controls and world lifecycle. Forge currently supplies gravity camera roll, debug cube coordinates and off-face client chunks. Billboard dust has native and Bliss captures across one edge. Entity, particle simulation, sky and interaction parity remain open.

| Upstream hook | Upstream target | Upstream selectors | Forge status |
|---|---|---|---|
| [debug.LevelLoadTrackerMixin](../src/client/java/dev/cubism/client/mixin/debug/LevelLoadTrackerMixin.java) | LevelLoadTracker | `start`, `finish`, `startClientLoad`, `loadingPacketsReceived`, `getPlayerCompiledSectionCallback` | Open |
| [gui.AccessibilityOptionsScreenMixin](../src/client/java/dev/cubism/client/mixin/gui/AccessibilityOptionsScreenMixin.java) | AccessibilityOptionsScreen | `options` | Ported · Accessibility Settings includes Edge Camera Tilt. Switching it off narrows the turn on foot to two blocks. Flight keeps the full turn. |
| [gui.CreateWorldScreenMixin](../src/client/java/dev/cubism/client/mixin/gui/CreateWorldScreenMixin.java) | CreateWorldScreen | `onCreate` | Open |
| [gui.EffectsInInventoryMixin](../src/client/java/dev/cubism/client/mixin/gui/EffectsInInventoryMixin.java) | EffectsInInventory | `getEffectName` | Open |
| [gui.LevelLoadingScreenAccessor](../src/client/java/dev/cubism/client/mixin/gui/LevelLoadingScreenAccessor.java) | LevelLoadingScreen | `COLORS` | Open |
| [gui.LevelLoadingScreenMixin](../src/client/java/dev/cubism/client/mixin/gui/LevelLoadingScreenMixin.java) | LevelLoadingScreen | `<init>`, `update`, `extractRenderState`, `tick`, `onClose` | Open |
| [gui.PresetEditorMixin](../src/client/java/dev/cubism/client/mixin/gui/PresetEditorMixin.java) | WorldCreationUiState | `getPresetEditor`, `updatePresetLists` | Partial · A creation-only dimension editor saves face width with the new world. |
| [gui.WorldTabMixin](../src/client/java/dev/cubism/client/mixin/gui/WorldTabMixin.java) | net.minecraft.client.gui.screens.worldselection.CreateWorldScreen$WorldTab | `<init>` | Replaced · Planet settings live on More. The seed field remains available for the ordinary Overworld. |
| [navigation.ClientSuggestionProviderMixin](../src/client/java/dev/cubism/client/mixin/navigation/ClientSuggestionProviderMixin.java) | ClientSuggestionProvider | `getRelevantCoordinates`, `getAbsoluteCoordinates` | Open |
| [navigation.CompassAngleStateMixin](../src/client/java/dev/cubism/client/mixin/navigation/CompassAngleStateMixin.java) | CompassAngleState | `getAngleFromEntityToPos` | Ported through CompassItemPropertyFunction. A lodestone compass used the unfolded surface bearing for all 36 ordered face pairs. |
| [navigation.DebugEntryPositionMixin](../src/client/java/dev/cubism/client/mixin/navigation/DebugEntryPositionMixin.java) | DebugEntryPosition | `display` | Partial · Forge debug overlay reports the active face and cube coordinates. |
| [navigation.KeyboardHandlerMixin](../src/client/java/dev/cubism/client/mixin/navigation/KeyboardHandlerMixin.java) | KeyboardHandler | `handleDebugKeys`, `copyCreateBlockCommand`, `copyCreateEntityCommand` | Open |
| [player.AvatarRendererMixin](../src/client/java/dev/cubism/client/mixin/player/AvatarRendererMixin.java) | AvatarRenderer | `extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V`, `setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V` | Open |
| [player.CameraMixin](../src/client/java/dev/cubism/client/mixin/player/CameraMixin.java) | Camera | `tick`, `attributeProbe`, `alignWithEntity`, `setRotation` | Partial · PlanetSession aligns roll to the gravity vector. |
| [player.ClientAvatarStateMixin](../src/client/java/dev/cubism/client/mixin/player/ClientAvatarStateMixin.java) | ClientAvatarState |  | Open |
| [player.ElytraAnimationStateMixin](../src/client/java/dev/cubism/client/mixin/player/ElytraAnimationStateMixin.java) | ElytraAnimationState | `tick` | Open |
| [player.EntityPickMixin](../src/client/java/dev/cubism/client/mixin/player/EntityPickMixin.java) | Entity | `pick` | Ported for the walking player. Vanilla picking reads the same gravity-adjusted eye that the camera uses. Dedicated reads checked stationary and interpolated origins, opaque obstruction and the ordinary Overworld control. |
| [player.LocalPlayerMixin](../src/client/java/dev/cubism/client/mixin/player/LocalPlayerMixin.java) | LocalPlayer | `move`, `aiStep`, `pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;` | Partial · Normal client movement crossed UP/EAST in both directions with 90 ms delay each way. The server checked clearance before placing the player on the destination walkway. The client predicts its unmounted walking turn and the server rechecks the anchor and destination. The first-person eye follows gravity across the fold. Creative flight and elytra gliding predict both directions on UP/EAST, and creative ascent follows local up. The remaining movement and ray selectors are still open. |
| [player.MinecraftMixin](../src/client/java/dev/cubism/client/mixin/player/MinecraftMixin.java) | Minecraft | `pick`, `doWorldLoad`, `renderFrame` | Open |
| [player.MultiPlayerGameModeMixin](../src/client/java/dev/cubism/client/mixin/player/MultiPlayerGameModeMixin.java) | MultiPlayerGameMode | `interact`, `useItemOn`, `useItem` | Open |
| [player.PlayerFlightMixin](../src/client/java/dev/cubism/client/mixin/player/PlayerFlightMixin.java) | Player | `travel` | Open |
| [player.RiddenRotationMixin](../src/client/java/dev/cubism/client/mixin/player/RiddenRotationMixin.java) | AbstractHorse, HappyGhast, AbstractNautilus | `getRiddenRotation` | Open |
| [render.AbstractMinecartRendererMixin](../src/client/java/dev/cubism/client/mixin/render/AbstractMinecartRendererMixin.java) | AbstractMinecartRenderer | `extractRenderState(Lnet/minecraft/world/entity/vehicle/minecart/AbstractMinecart;Lnet/minecraft/client/renderer/entity/state/MinecartRenderState;F)V` | Open |
| [render.BlockModelLighterMixin](../src/client/java/dev/cubism/client/mixin/render/BlockModelLighterMixin.java) | BlockModelLighter | `prepareQuadAmbientOcclusion`, `prepareQuadFlat` | Open |
| [render.CompileTaskMixin](../src/client/java/dev/cubism/client/mixin/render/CompileTaskMixin.java) | net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection$CompileTask | `doTask` | Open |
| [render.EntityHitboxDebugRendererMixin](../src/client/java/dev/cubism/client/mixin/render/EntityHitboxDebugRendererMixin.java) | EntityHitboxDebugRenderer | `emitGizmos` | Open |
| [render.EntityRenderDispatcherMixin](../src/client/java/dev/cubism/client/mixin/render/EntityRenderDispatcherMixin.java) | EntityRenderDispatcher | `extractEntity`, `distanceToSqr(Lnet/minecraft/world/entity/Entity;)D` | Open |
| [render.EntityRendererMixin](../src/client/java/dev/cubism/client/mixin/render/EntityRendererMixin.java) | EntityRenderer | `getPackedLightCoords`, `extractRenderState` | Open |
| [render.IndigoAoCalculatorMixin](../src/client/java/dev/cubism/client/mixin/render/IndigoAoCalculatorMixin.java) | net.fabricmc.fabric.impl.client.indigo.renderer.aocalc.AoCalculator | `computeFace(Lnet/fabricmc/fabric/impl/client/indigo/renderer/aocalc/AoFaceData;Lnet/minecraft/core/Direction;ZLnet/minecraft/core/Direction;)V` | Version-inapplicable for Embeddium · Check Connector/Fabric rendering separately. |
| [render.IndigoRendererMixin](../src/client/java/dev/cubism/client/mixin/render/IndigoRendererMixin.java) | net.fabricmc.fabric.impl.client.indigo.renderer.render.AltModelBlockRendererImpl | `shadeQuad` | Version-inapplicable for Embeddium · Check Connector/Fabric rendering separately. |
| [render.LevelExtractorAccessor](../src/client/java/dev/cubism/client/mixin/render/LevelExtractorAccessor.java) | LevelExtractor | `setSectionDirty` | Open |
| [render.LevelExtractorMixin](../src/client/java/dev/cubism/client/mixin/render/LevelExtractorMixin.java) | LevelExtractor | `blockChanged`, `setBlocksDirty`, `setSectionDirty(IIIZ)V`, `extract`, `extractVisibleBlockEntities`, `isEntityVisible`, `extractVisibleEntities`, `extractBlockDestroyAnimation` | Open |
| [render.LevelRendererMixin](../src/client/java/dev/cubism/client/mixin/render/LevelRendererMixin.java) | LevelRenderer | `render`, `executeSolid`, `executeClassicTransparency`, `executeOit`, `resetLevelRenderData`, `submitBlockOutline`, `submitBlockDestroyAnimation`, `submitBlockEntities`, `submitEntities`, `prepareTranslucents`, `endFrame`, `close` | Open |
| [render.ItemPickupParticleMixin](../src/client/java/dev/cubism/client/mixin/render/ItemPickupParticleMixin.java) | ItemPickupParticle | `<init>` | Replaced · PickupParticleMixin folds the interpolated draw on 1.20.1. |
| [render.ParticleEngineMixin](../src/client/java/dev/cubism/client/mixin/render/ParticleEngineMixin.java) | ParticleEngine | `tick`, `add` | Open |
| [render.ParticleGroupAccessor](../src/client/java/dev/cubism/client/mixin/render/ParticleGroupAccessor.java) | ParticleGroup | `particles` | Open |
| [render.ParticleMixin](../src/client/java/dev/cubism/client/mixin/render/ParticleMixin.java) | Particle | `move` | Open |
| [render.RenderSectionAccessor](../src/client/java/dev/cubism/client/mixin/render/RenderSectionAccessor.java) | SectionRenderDispatcher.RenderSection | `setSectionMesh`, `uploadedTime` | Open |
| [render.RenderSectionMixin](../src/client/java/dev/cubism/client/mixin/render/RenderSectionMixin.java) | SectionRenderDispatcher.RenderSection | `setSectionNode`, `checkSectionMesh` | Open |
| [render.RenderSectionRegionMixin](../src/client/java/dev/cubism/client/mixin/render/RenderSectionRegionMixin.java) | RenderSectionRegion | `getBlockState`, `getFluidState` | Open |
| [render.SectionCompilerMixin](../src/client/java/dev/cubism/client/mixin/render/SectionCompilerMixin.java) | SectionCompiler | `compile` | Open |
| [sky.AtmosphericFogEnvironmentMixin](../src/client/java/dev/cubism/client/mixin/sky/AtmosphericFogEnvironmentMixin.java) | AtmosphericFogEnvironment | `getBaseColor` | Open |
| [sky.CloudRendererAccessor](../src/client/java/dev/cubism/client/mixin/sky/CloudRendererAccessor.java) | CloudRenderer | `texture`, `packCellData` | Open |
| [sky.CloudRendererMixin](../src/client/java/dev/cubism/client/mixin/sky/CloudRendererMixin.java) | CloudRenderer | `render(Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;)V`, `renderOit` | Open |
| [sky.FogRendererMixin](../src/client/java/dev/cubism/client/mixin/sky/FogRendererMixin.java) | FogRenderer | `computeFogColor`, `setupFog` | Partial · Forge samples local solar time and points the vanilla sunrise tint toward the physical sun. Orbital fog range remains open. |
| [sky.GameRendererLightmapMixin](../src/client/java/dev/cubism/client/mixin/sky/GameRendererLightmapMixin.java) | GameRenderer | `lightmap`, `levelLightmap` | Open |
| [sky.LevelRainMixin](../src/client/java/dev/cubism/client/mixin/sky/LevelRainMixin.java) | Level | `getRainLevel` | Ported · Client rain fades above the rounded atmosphere. Native and Bliss orbit observations returned zero rain and thunder. |
| [sky.LightingMixin](../src/client/java/dev/cubism/client/mixin/sky/LightingMixin.java) | Lighting | `setupFor` | Open |
| [sky.LightmapExtractorMixin](../src/client/java/dev/cubism/client/mixin/sky/LightmapExtractorMixin.java) | LightmapRenderStateExtractor | `extract` | Replaced for daylight by ClientLevel.getSkyDarken(float), called by the 1.20.1 light texture. The native replay measured the face-dependent input. |
| [sky.LightmapMixin](../src/client/java/dev/cubism/client/mixin/sky/LightmapMixin.java) | Lightmap | `render` | Open |
| [sky.SkyRendererMixin](../src/client/java/dev/cubism/client/mixin/sky/SkyRendererMixin.java) | SkyRenderer | `extractRenderState`, `render`, `renderSunMoonAndStars` | Partial · Native sun, moon and stars use the face-local celestial basis. Fixed cameras verified the sun, directional twilight and native star-brightness input. Orbital atmosphere and the stellar sky in space remain open. |
| [sky.WeatherEffectRendererMixin](../src/client/java/dev/cubism/client/mixin/sky/WeatherEffectRendererMixin.java) | WeatherEffectRenderer | `extractRenderState`, `prepare` | Replaced with scoped 1.20.1 LevelRenderer precipitation draws per wedge. Native and Bliss rain verified at edge/corner. See render verification for limits. |
| [sound.MinecartSoundInstanceMixin](../src/client/java/dev/cubism/client/mixin/sound/MinecartSoundInstanceMixin.java) | MinecartSoundInstance | `tick` | Open |
| [sound.RidingMinecartSoundInstanceMixin](../src/client/java/dev/cubism/client/mixin/sound/RidingMinecartSoundInstanceMixin.java) | RidingMinecartSoundInstance | `shoudlPlaySound`, `getEntitySpeed` | Open |
| [world.ClientChunkCacheMixin](../src/client/java/dev/cubism/client/mixin/world/ClientChunkCacheMixin.java) | ClientChunkCache | `<init>`, `updateViewRadius`, `updateViewCenter`, `replaceWithPacketData`, `getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/LevelChunk;`, `drop` | Partial · PlanetChunkCacheMixin holds adjacent strip columns. |
| [world.ClientChunkCacheStorageMixin](../src/client/java/dev/cubism/client/mixin/world/ClientChunkCacheStorageMixin.java) | net.minecraft.client.multiplayer.ClientChunkCache$Storage |  | Partial · PlanetChunkCacheMixin supplies off-face chunk lookup. |
| [world.ClientLevelMixin](../src/client/java/dev/cubism/client/mixin/world/ClientLevelMixin.java) | ClientLevel | `doAnimateTick`, `getSkyFlashTime`, `tickNonPassenger`, `shouldTickDeath` | Open |
| [world.ClientPacketListenerMixin](../src/client/java/dev/cubism/client/mixin/world/ClientPacketListenerMixin.java) | ClientPacketListener | `handleLogin`, `handleLevelChunkWithLight`, `handleMovePlayer`, `handleTeleportEntity`, `setValuesFromPositionPacket`, `handleEntityPositionSync`, `handleMinecartAlongTrack` | Open |
| [world.SoundEngineMixin](../src/client/java/dev/cubism/client/mixin/world/SoundEngineMixin.java) | SoundEngine | `play`, `tickInGameSound`, `updateSource` | Open |

## cubism.compat.entityculling.mixins.json

Auram installs EntityCulling 1.9.5. Compare occlusion from the side and underside with animated entities.

| Upstream hook | Upstream target | Upstream selectors | Forge status |
|---|---|---|---|
| [CullTaskMixin](../src/client/java/dev/cubism/client/compat/entityculling/mixin/CullTaskMixin.java) | CullTask | `cullEntities`, `cullBlockEntities` | Open |

## cubism.compat.iris.mixins.json

Oculus 1.8.0 and the maintained AuramBliss includes own shader behavior. Light transport and plume readbacks are recorded in the renderer evidence. The temporal-draw replay covers the linked TAA inputs on UP/EAST, shader reload and return. The water reflection replay checks actual ray hits against an independent UP/EAST projection in both directions.

| Upstream hook | Upstream target | Upstream selectors | Forge status |
|---|---|---|---|
| [IrisCelestialUniformsMixin](../src/client/java/dev/cubism/client/compat/iris/mixin/IrisCelestialUniformsMixin.java) | CelestialUniforms | `addCelestialUniforms`, `getCelestialPosition`, `getCelestialPositionInWorldSpace` | Replaced by Oculus 1.8 celestial position and solar phase hooks. The lighting companion publishes cube field uniforms. The six-face draw and ordinary controls are in the render verification. |
| [IrisCrossingMatrixMixin](../src/client/java/dev/cubism/client/compat/iris/mixin/IrisCrossingMatrixMixin.java) | net.irisshaders.iris.uniforms.MatrixUniforms$Previous | `get()Lorg/joml/Matrix4fc;` | Partial · AuramBliss converts rays and reconstructed positions to the previous face before applying Oculus’s previous model-view matrix in the TAA pass. Regular water reflection hits also match the previous projection across UP/EAST. The optional LabPBR pass linked and received the folded transforms. Its material pixels remain unmeasured. |
| [IrisCrossingPositionMixin](../src/client/java/dev/cubism/client/compat/iris/mixin/IrisCrossingPositionMixin.java) | net.irisshaders.iris.uniforms.CameraUniforms$CameraPositionTracker | `update`, `getPreviousCameraPosition`, `getPreviousCameraPositionUnshifted` | Partial · The TAA program uses the companion’s physical camera displacement. The linked draw reported (3.12, −1.12, 0) across UP/EAST and its inverse on return. Regular water and optional LabPBR specular reflections use the same displacement. Other optional history consumers remain open. |
| [IrisExtendedShaderMixin](../src/client/java/dev/cubism/client/compat/iris/mixin/IrisExtendedShaderMixin.java) | ExtendedShader | `iris$setupState` | Open |
| [IrisIncludeGraphMixin](../src/client/java/dev/cubism/client/compat/iris/mixin/IrisIncludeGraphMixin.java) | IncludeGraph | `readFile`, `<init>(Ljava/nio/file/Path;Lcom/google/common/collect/ImmutableList;Z)V` | Replaced for AuramBliss · Maintained shader includes ship with the pack. |
| [IrisShadowMatricesMixin](../src/client/java/dev/cubism/client/compat/iris/mixin/IrisShadowMatricesMixin.java) | ShadowMatrices | `createBaselineModelViewMatrix` | Ported to the Oculus 1.8 PoseStack method. Linked-program readbacks matched the selected sun or moon on all six faces. |
| [IrisShaderPackMixin](../src/client/java/dev/cubism/client/compat/iris/mixin/IrisShaderPackMixin.java) | ShaderPack | `readProperties` | Open · Bind the coarse planet map to the Oculus program where orbital coverage requires it. |
| [IrisShadowRendererMixin](../src/client/java/dev/cubism/client/compat/iris/mixin/IrisShadowRendererMixin.java) | ShadowRenderer | `renderShadows` | Open |

## cubism.compat.sodium.mixins.json

Embeddium 0.3.31 owns regular terrain. The new section manager folds batches and reports readiness. Confirm each remaining pass and culling case on the full pack.

| Upstream hook | Upstream target | Upstream selectors | Forge status |
|---|---|---|---|
| [ChunkBuilderMeshingTaskMixin](../src/client/java/dev/cubism/client/compat/sodium/mixin/ChunkBuilderMeshingTaskMixin.java) | ChunkBuilderMeshingTask | `execute` | Open |
| [ChunkTrackerMixin](../src/client/java/dev/cubism/client/compat/sodium/mixin/ChunkTrackerMixin.java) | ChunkTracker | `updateMerged` | Open |
| [DefaultChunkRendererMixin](../src/client/java/dev/cubism/client/compat/sodium/mixin/DefaultChunkRendererMixin.java) | DefaultChunkRenderer | `render` | Open |
| [LevelSliceMixin](../src/client/java/dev/cubism/client/compat/sodium/mixin/LevelSliceMixin.java) | LevelSlice | `cardinalLighting`, `getBlockState(III)Lnet/minecraft/world/level/block/state/BlockState;`, `getBrightness`, `getRawBrightness` | Open |
| [RenderSectionManagerMixin](../src/client/java/dev/cubism/client/compat/sodium/mixin/RenderSectionManagerMixin.java) | RenderSectionManager | `finalizeRenderLists`, `readRenderListFromTree`, `renderOutOfGraph` | Partial · FoldedSectionManagerMixin submits regular face batches. |
| [ShaderChunkRendererMixin](../src/client/java/dev/cubism/client/compat/sodium/mixin/ShaderChunkRendererMixin.java) | ShaderChunkRenderer | `<clinit>` | Open |
| [ShaderManagerMixin](../src/client/java/dev/cubism/client/compat/sodium/mixin/ShaderManagerMixin.java) | ShaderManager | `loadShader` | Open |
| [SodiumWorldRendererMixin](../src/client/java/dev/cubism/client/compat/sodium/mixin/SodiumWorldRendererMixin.java) | SodiumWorldRenderer | `initRenderer`, `deleteRendererState`, `processChunkEvents`, `setupTerrain`, `prepareChunkRendering`, `drawChunkLayer`, `endFrame`, `scheduleTerrainUpdate`, `scheduleRebuildForChunk`, `isSectionReady`, `extractBlockEntities` | Open |
| [ViewportAccessor](../src/client/java/dev/cubism/client/compat/sodium/mixin/ViewportAccessor.java) | Viewport | `frustum` | Open |
| [VisibleChunkCollectorMixin](../src/client/java/dev/cubism/client/compat/sodium/mixin/VisibleChunkCollectorMixin.java) | VisibleChunkCollector, FallbackVisibleChunkCollector | `visit(III)V` | Open |

## cubism.compat.voxy.mixins.json

The modified Neo-Voxy fork owns storage padding, mesh traversal, depth handoff and cached materials. The native multiplayer stream was exercised on Forge. Orbital mip-1 geometry and baked block light outside the LPV were read back in the full pack. The unlit edit camera selected mip 0, leaving coarse edit timing open.

| Upstream hook | Upstream target | Upstream selectors | Forge status |
|---|---|---|---|
| [VoxyBoundStoreMixin](../src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyBoundStoreMixin.java) | StreamedBoundStore | `reset`, `put` | Open |
| [VoxyIngestMixin](../src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyIngestMixin.java) | VoxelIngestService | `processJob` | Replaced for LOD-0 · Neo-Voxy pads data from canonical neighbors and repairs dirty sections. |
| [VoxyLightMapHelperMixin](../src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyLightMapHelperMixin.java) | LightMapHelper | `bind` | Open · Verify the regular lightmap blend on Voxy geometry; the FloodFill material tests exercise another sampler. |
| [VoxyPipelineMixin](../src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyPipelineMixin.java) | AbstractRenderPipeline | `runPipeline`, `initDepthStencil`, `innerPrimaryWork` | Open |
| [VoxyPreviousMatrixMixin](../src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyPreviousMatrixMixin.java) | me.cortex.voxy.client.iris.VoxyUniforms$PreviousMat | `get()Lorg/joml/Matrix4fc;` | Replaced for Bliss TAA · Bliss converts the reconstructed surface to the previous camera's face and applies Neo-Voxy's previous projection. The linked projection matched the previous frame through both UP/EAST crossings and a resize. |
| [VoxyReadyColumnsMixin](../src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyReadyColumnsMixin.java) | RenderSectionManager | `onChunkAdded`, `onChunkRemoved`, `renderOutOfGraph`, `readRenderListFromTree` | Replaced for tested passes · Regular batch readiness controls near and LOD handoff. |
| [VoxyRenderDistanceTrackerAccessor](../src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyRenderDistanceTrackerAccessor.java) | RenderDistanceTracker | `addTopLevelNode`, `removeTopLevelNode`, `processRate`, `minSec`, `maxSec`, `renderDistance` | Open |
| [VoxyRenderSystemMixin](../src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyRenderSystemMixin.java) | VoxyRenderSystem | `renderOpaque`, `shutdown` | Open |
| [VoxySectionManagerMixin](../src/client/java/dev/cubism/client/compat/voxy/mixin/VoxySectionManagerMixin.java) | RenderSectionManager | `onChunkAdded` | Open |
| [VoxySectionRendererMixin](../src/client/java/dev/cubism/client/compat/voxy/mixin/VoxySectionRendererMixin.java) | MDICSectionRenderer | `renderTranslucent`, `uploadUniformBuffer` | Open |
| [VoxyShaderLoaderMixin](../src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyShaderLoaderMixin.java) | me.cortex.voxy.client.core.gl.shader.ShaderLoader$ShaderLoadingParser | `loadShaderAsset` | Open |
| [VoxyViewportSelectorMixin](../src/client/java/dev/cubism/client/compat/voxy/mixin/VoxyViewportSelectorMixin.java) | ViewportSelector | `getViewport` | Open |

## cubism.compat.xaerominimap.mixins.json

The inspected Auram mods directory has no Xaero minimap jar. Map and waypoint behavior on the pack’s installed map remains an open integration choice.

| Upstream hook | Upstream target | Upstream selectors | Forge status |
|---|---|---|---|
| [EntityUtilsMixin](../src/client/java/dev/cubism/client/compat/xaerominimap/mixin/EntityUtilsMixin.java) | xaero.hud.entity.EntityUtils | `getEntityX`, `getEntityZ`, `getEntityPos` | Optional mod absent from inspected pack. |
| [WaypointTeleportMixin](../src/client/java/dev/cubism/client/compat/xaerominimap/mixin/WaypointTeleportMixin.java) | WaypointTeleport | `teleportToWaypoint(Lxaero/common/minimap/waypoints/Waypoint;Lxaero/hud/minimap/world/MinimapWorld;Lnet/minecraft/client/gui/screens/Screen;Z)V` | Optional mod absent from inspected pack. |
| [WaypointWorldRendererMixin](../src/client/java/dev/cubism/client/compat/xaerominimap/mixin/WaypointWorldRendererMixin.java) | WaypointWorldRenderer | `renderElement(Lxaero/common/minimap/waypoints/Waypoint;ZZDFDDLxaero/hud/minimap/element/render/MinimapElementRenderInfo;Lxaero/hud/minimap/element/render/MinimapElementGraphics;Lxaero/lib/client/graphics/XaeroBufferProvider;)Z` | Optional mod absent from inspected pack. |
| [WaypointWorldRenderReaderMixin](../src/client/java/dev/cubism/client/compat/xaerominimap/mixin/WaypointWorldRenderReaderMixin.java) | WaypointWorldRenderReader | `getRenderX`, `getRenderY`, `getRenderZ` | Optional mod absent from inspected pack. |

## cubism.compat.xaeroworldmap.mixins.json

The inspected Auram mods directory has no Xaero world map jar. Check the pack’s installed map during navigation acceptance.

| Upstream hook | Upstream target | Upstream selectors | Forge status |
|---|---|---|---|
| [EntityUtilMixin](../src/client/java/dev/cubism/client/compat/xaeroworldmap/mixin/EntityUtilMixin.java) | xaero.map.entity.util.EntityUtil | `getEntityX`, `getEntityZ`, `getEntityPos` | Optional mod absent from inspected pack. |

## cubism.compat.chunky.mixins.json

Auram installs Chunky 1.3.146. Port the selection and per-face workload bounds to its Forge platform.

| Upstream hook | Upstream target | Upstream selectors | Forge status |
|---|---|---|---|
| [FabricWorldMixin](../src/main/java/dev/cubism/compat/chunky/mixin/FabricWorldMixin.java) | FabricWorld | `getWorldBorder` | Open |
| [SelectionBuilderMixin](../src/main/java/dev/cubism/compat/chunky/mixin/SelectionBuilderMixin.java) | Selection.Builder | `<init>`, `worldborder`, `world` | Open |

## cubism.compat.lithostitched.mixins.json

Auram installs Lithostitched 1.4.11. Resolve its jigsaw placement hook when porting structure clipping.

| Upstream hook | Upstream target | Upstream selectors | Forge status |
|---|---|---|---|
| [StructurePoolGeneratorMixin](../src/main/java/dev/cubism/compat/lithostitched/mixin/StructurePoolGeneratorMixin.java) | dev.worldgen.lithostitched.impl.worldgen.structure.AlternateJigsawGenerator$StructurePoolGenerator | `findValidChildPiece` | Open |

## cubism.compat.voxyworldgenv3.mixins.json

Auram uses the managed Neo-Voxy server LOD service. The dedicated stream now compares section bounds in the cube frame. The before-and-after trace verified cached terrain delivery from orbit. The native generation scheduler still places its anchors in storage space. [Dedicated streaming evidence](AURAM_RENDER_VERIFICATION.md#dedicated-voxy-streaming-in-orbit)

| Upstream hook | Upstream target | Upstream selectors | Forge status |
|---|---|---|---|
| [EngineManagerMixin](../src/main/java/dev/cubism/compat/voxyworldgenv3/mixin/EngineManagerMixin.java) | com.ethan.voxyworldgenv3.engine.EngineManager | `collectTargets`, `needsRebuild`, `buildEngine` | Open · Compare Neo-Voxy server generation behavior. |
| [TargetMixin](../src/main/java/dev/cubism/compat/voxyworldgenv3/mixin/TargetMixin.java) | com.ethan.voxyworldgenv3.engine.Target | `chunkDistSq` | Open · Compare Neo-Voxy server generation behavior. |
| [TicketEngineMixin](../src/main/java/dev/cubism/compat/voxyworldgenv3/mixin/TicketEngineMixin.java) | TicketEngine | `dispatch`, `nextCandidate`, `countRemaining` | Open · Compare Neo-Voxy server generation behavior. |

## cubism.mixins.json

Server gameplay, geometry and world generation. Native Forge owns the flat generator, layout sync, block redirection, block and sky light, gravity and chunk delivery.

| Upstream hook | Upstream target | Upstream selectors | Forge status |
|---|---|---|---|
| [block.CollectingNeighborUpdaterMixin](../src/main/java/dev/cubism/mixin/block/CollectingNeighborUpdaterMixin.java) | net.minecraft.world.level.redstone.CollectingNeighborUpdater$FullNeighborUpdate, net.minecraft.world.level.redstone.CollectingNeighborUpdater$MultiNeighborUpdate, net.minecraft.world.level.redstone.CollectingNeighborUpdater$SimpleNeighborUpdate | `runNext` | Replaced · Forge queued updates reach BlockStateBase.neighborChanged. NeighborStateMixin delivers them at the owning cell with the source in that frame. |
| [block.CollectingShapeUpdateMixin](../src/main/java/dev/cubism/mixin/block/CollectingShapeUpdateMixin.java) | net.minecraft.world.level.redstone.CollectingNeighborUpdater$ShapeUpdate | `runNext` | Replaced · LevelSeamMixin supplies the real position, side and turned source state to the Forge shape queue. |
| [block.BlockUpdateHoldMixin](../src/main/java/dev/cubism/mixin/block/BlockUpdateHoldMixin.java) | BlockBehaviour.BlockStateBase | `handleNeighborChanged`, `updateShape` | Open |
| [block.ComparatorInputMixin](../src/main/java/dev/cubism/mixin/block/ComparatorInputMixin.java) | ComparatorBlock | `getInputSignal` | Ported · Forge analog state, inventory and item-frame reads use the owning face. |
| [block.ContainerOpenersMixin](../src/main/java/dev/cubism/mixin/block/ContainerOpenersMixin.java) | ContainerOpenersCounter | `getEntitiesWithContainerOpen` | Ported · Forge rechecks open menus in the folded search box. |
| [block.DiodeInputMixin](../src/main/java/dev/cubism/mixin/block/DiodeInputMixin.java) | DiodeBlock, ComparatorBlock | `getInputSignal` | Open |
| [block.GameEventMixin](../src/main/java/dev/cubism/mixin/block/GameEventMixin.java) | ServerLevel | `gameEvent(Lnet/minecraft/core/Holder;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/gameevent/GameEvent$Context;)V` | Ported · Forge dispatches accepted events to listeners on neighboring faces. |
| [block.FlowingFluidMixin](../src/main/java/dev/cubism/mixin/block/FlowingFluidMixin.java) | FlowingFluid | `spread`, `spreadToSides`, `getNewLiquid`, `getSpread`, `spreadTo`, `isWaterHole`, `getSlopeDistance` | Ported · Forge spread, slope search and inflow use the owning cell’s altitude. The server retries when a neighboring face cannot tick. |
| [block.HopperContainerMixin](../src/main/java/dev/cubism/mixin/block/HopperContainerMixin.java) | HopperBlockEntity | `getContainerAt(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;DDD)Lnet/minecraft/world/Container;` | Ported · Forge capability lookup rotates the machine side. The vanilla fallback searches the owning block and its container entities and rotates sided container access. A dedicated hopper delivered one diamond to an EAST chest minecart across the fold. The original build retained the diamond in the hopper. |
| [block.InstantNeighborUpdaterMixin](../src/main/java/dev/cubism/mixin/block/InstantNeighborUpdaterMixin.java) | InstantNeighborUpdater | `neighborChanged(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;Lnet/minecraft/world/level/redstone/Orientation;Z)V`, `shapeUpdate` | Replaced on Level · NeighborStateMixin handles block notifications. LevelSeamMixin projects shape requests before Level hands them to the updater. Direct third-party updater calls were not exercised. |
| [block.LevelMixin](../src/main/java/dev/cubism/mixin/block/LevelMixin.java) | Level | `tickBlockEntities`, `getBlockState`, `getFluidState`, `setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z`, `setBlockEntity`, `updateNeighbourForOutputSignal` | Partial · LevelSeamMixin redirects block/fluid access, block writes and Forge analog neighbor notifications. PistonMovementMixin creates moving piston block entities on the owning face. |
| [block.LightEngineSeamMixin](../src/main/java/dev/cubism/mixin/block/LightEngineSeamMixin.java) | BlockLightEngine, SkyLightEngine | `propagateIncrease`, `propagateDecrease`, `propagateFromEmptySections` | Partial · Block and sky neighbor steps run on Forge. |
| [block.PistonStructureResolverMixin](../src/main/java/dev/cubism/mixin/block/PistonStructureResolverMixin.java) | PistonStructureResolver | `*` | Ported · Forge resolves the occupied destination and rejects shapes which cannot turn there. |
| [block.PoweredRailMixin](../src/main/java/dev/cubism/mixin/block/PoweredRailMixin.java) | PoweredRailBlock | `isSameRailWithPower` | Ported · Forge searches the remaining rail line in its owning frame and preserves the activator/powered distinction. |
| [block.RailStateMixin](../src/main/java/dev/cubism/mixin/block/RailStateMixin.java) | RailState | `removeSoftConnections`, `hasNeighborRail`, `place` | Replaced with Forge RailState neighbor lookup and endpoint projection. Verified straight and curved joins on UP/EAST. |
| [block.RedstoneWireEvaluatorMixin](../src/main/java/dev/cubism/mixin/block/RedstoneWireEvaluatorMixin.java) | RedstoneWireEvaluator | `getIncomingWireSignal` | Open |
| [block.RedstoneWireMixin](../src/main/java/dev/cubism/mixin/block/RedstoneWireMixin.java) | RedstoneWireBlock | `getConnectingSide(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Z)Lnet/minecraft/world/level/block/state/properties/RedstoneSide;`, `shouldConnectTo(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z`, `updateIndirectNeighbourShapes`, `checkCornerChangeAt` | Open |
| [block.ServerExplosionMixin](../src/main/java/dev/cubism/mixin/block/ServerExplosionMixin.java) | ServerExplosion | `hurtEntities`, `getSeenPercent` | Open |
| [debug.ChunkStatusTasksMixin](../src/main/java/dev/cubism/mixin/debug/ChunkStatusTasksMixin.java) | ChunkStatusTasks | `buildTerrain`, `generateFeatures`, `light`, `full` | Open |
| [entity.AbstractBoatMixin](../src/main/java/dev/cubism/mixin/entity/AbstractBoatMixin.java) | AbstractBoat | `floatBoat`, `isUnderwater` | Open |
| [entity.AbstractMinecartMixin](../src/main/java/dev/cubism/mixin/entity/AbstractMinecartMixin.java) | AbstractMinecart | `tick` | Replaced on the server by a connected-rail handoff during the level tick. Tested both directions with a passenger, rotated axes and an ascending rail. Client ride interpolation remains open. |
| [entity.BlockCollisionsMixin](../src/main/java/dev/cubism/mixin/entity/BlockCollisionsMixin.java) | BlockCollisions | `computeNext` | Ported · Forge reads the loaded owner block and rotates its actual collision shape before testing the entity box. Matched dedicated replays detected rotated bottom slabs and solid stone in both UP and EAST collision queries, and matched the ordinary Overworld control for slabs, stone and air. Survival movement across the fold is tracked separately. |
| [entity.EntityContactMixin](../src/main/java/dev/cubism/mixin/entity/EntityContactMixin.java) | Entity | `getOnPos(F)Lnet/minecraft/core/BlockPos;`, `move`, `doCheckFallDamage`, `applyMovementEmissionAndPlaySound`, `applyEffectsFromBlocks(Ljava/util/List;)V`, `getBlockStateOnLegacy`, `getBlockStateOn`, `spawnSprintParticle`, `getBlockJumpFactor`, `getBlockSpeedFactor`, `checkFallDamage` | Open |
| [entity.EntityTickHoldMixin](../src/main/java/dev/cubism/mixin/entity/EntityTickHoldMixin.java) | ServerLevel | `tickNonPassenger` | Open |
| [entity.EntityAccessor](../src/main/java/dev/cubism/mixin/entity/EntityAccessor.java) | Entity | `position`, `bb`, `deltaMovement` | Open |
| [entity.EntityFluidInteractionMixin](../src/main/java/dev/cubism/mixin/entity/EntityFluidInteractionMixin.java) | EntityFluidInteraction | `update` | Open |
| [entity.EntityMixin](../src/main/java/dev/cubism/mixin/entity/EntityMixin.java) | Entity | `applyGravity`, `checkBelowWorld`, `maxUpStep`, `move`, `pick`, `distanceToSqr(DDD)D`, `distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D`, `distanceTo(Lnet/minecraft/world/entity/Entity;)F`, `closerThan(Lnet/minecraft/world/entity/Entity;D)Z`, `collectCollidersIgnoringWorldBorder(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/Level;Ljava/util/List;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;` | Partial · PlanetCrossing transfers root entities and seated riders. |
| [entity.ExperienceOrbMixin](../src/main/java/dev/cubism/mixin/entity/ExperienceOrbMixin.java) | ExperienceOrb | `followNearbyPlayer` | Ported · In the 1.20.1 tick method the attraction vector uses the orb’s storage frame. An EAST orb and an UP orb both acquired a player across the fold and moved by the expected physical displacement. |
| [entity.FallingBlockMixin](../src/main/java/dev/cubism/mixin/entity/FallingBlockMixin.java) | FallingBlock | `tick` | Partial · ItemGravityMixin rotates falling acceleration. |
| [entity.LivingEntityMixin](../src/main/java/dev/cubism/mixin/entity/LivingEntityMixin.java) | LivingEntity | `travelInAir`, `hasLineOfSight(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/ClipContext$Block;Lnet/minecraft/world/level/ClipContext$Fluid;D)Z`, `dealDefaultKnockback`, `causeExtraKnockback` | Partial · LivingGravityMixin supplies planet gravity. |
| [entity.NewMinecartBehaviorMixin](../src/main/java/dev/cubism/mixin/entity/NewMinecartBehaviorMixin.java) | NewMinecartBehavior | `calculateSlopeSpeed`, `moveAlongTrack` | Version-inapplicable · The experimental vanilla minecart behavior postdates 1.20.1. |
| [entity.OldMinecartBehaviorMixin](../src/main/java/dev/cubism/mixin/entity/OldMinecartBehaviorMixin.java) | OldMinecartBehavior | `moveAlongTrack` | Open |
| [entity.PlayerMixin](../src/main/java/dev/cubism/mixin/entity/PlayerMixin.java) | Player | `tick`, `isWithinBlockInteractionRange`, `isWithinEntityInteractionRange(Lnet/minecraft/world/phys/AABB;D)Z`, `isWithinAttackRange`, `causeExtraKnockback`, `doSweepAttack`, `aiStep` | Partial · Forge Player.aiStep queries folded contact bounds for pickups. Dedicated UP/EAST item and XP replay passed. Sweep attacks and knockback remain open. |
| [item.BlockItemMixin](../src/main/java/dev/cubism/mixin/item/BlockItemMixin.java) | BlockItem | `canPlace` | Open |
| [item.BlockPlaceContextMixin](../src/main/java/dev/cubism/mixin/item/BlockPlaceContextMixin.java) | BlockPlaceContext | `<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/BlockHitResult;)V`, `canPlace`, `getNearestLookingDirection`, `getNearestLookingDirections`, `getNearestLookingVerticalDirection` | Open |
| [item.BucketItemMixin](../src/main/java/dev/cubism/mixin/item/BucketItemMixin.java) | BucketItem | `use` | Open |
| [item.FireStarterItemMixin](../src/main/java/dev/cubism/mixin/item/FireStarterItemMixin.java) | FlintAndSteelItem, FireChargeItem | `useOn` | Open |
| [item.ItemMixin](../src/main/java/dev/cubism/mixin/item/ItemMixin.java) | Item | `getPlayerPOVHitResult` | Open |
| [item.UseOnContextMixin](../src/main/java/dev/cubism/mixin/item/UseOnContextMixin.java) | UseOnContext | `getClickedFace`, `getClickLocation`, `getHorizontalDirection`, `getRotation` | Open |
| [loot.AbstractVillagerInvoker](../src/main/java/dev/cubism/mixin/loot/AbstractVillagerInvoker.java) | AbstractVillager | `addOffersFromTradeSet` | Open |
| [loot.VillagerMixin](../src/main/java/dev/cubism/mixin/loot/VillagerMixin.java) | Villager | `updateTrades` | Open |
| [loot.WanderingTraderMixin](../src/main/java/dev/cubism/mixin/loot/WanderingTraderMixin.java) | WanderingTrader | `updateTrades` | Open |
| [mob.BlazeAttackGoalMixin](../src/main/java/dev/cubism/mixin/mob/BlazeAttackGoalMixin.java) | net.minecraft.world.entity.monster.Blaze$BlazeAttackGoal | `tick` | Open |
| [mob.BreezeShootMixin](../src/main/java/dev/cubism/mixin/mob/BreezeShootMixin.java) | Shoot | `tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/breeze/Breeze;J)V` | Version-inapplicable · No vanilla Breeze in 1.20.1. |
| [mob.GhastShootFireballGoalMixin](../src/main/java/dev/cubism/mixin/mob/GhastShootFireballGoalMixin.java) | net.minecraft.world.entity.monster.Ghast$GhastShootFireballGoal | `tick` | Open |
| [mob.GroundPathNavigationMixin](../src/main/java/dev/cubism/mixin/mob/GroundPathNavigationMixin.java) | GroundPathNavigation | `createPath(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/pathfinder/Path;` | Open |
| [mob.LookControlMixin](../src/main/java/dev/cubism/mixin/mob/LookControlMixin.java) | LookControl | `setLookAt(DDDFF)V` | Open |
| [mob.MobMixin](../src/main/java/dev/cubism/mixin/mob/MobMixin.java) | Mob | `isWithinMeleeAttackRange` | Open |
| [mob.MoveToTargetSinkMixin](../src/main/java/dev/cubism/mixin/mob/MoveToTargetSinkMixin.java) | MoveToTargetSink | `checkExtraStartConditions`, `tick`, `tryComputePath`, `reachedTarget` | Open |
| [mob.NaturalSpawnerMixin](../src/main/java/dev/cubism/mixin/mob/NaturalSpawnerMixin.java) | NaturalSpawner | `isValidSpawnPostitionForType`, `spawnMobsForChunkGeneration` | Open |
| [mob.NearestLivingEntitySensorMixin](../src/main/java/dev/cubism/mixin/mob/NearestLivingEntitySensorMixin.java) | NearestLivingEntitySensor | `doTick` | Open |
| [mob.PathNavigationAccessor](../src/main/java/dev/cubism/mixin/mob/PathNavigationAccessor.java) | PathNavigation | `mob` | Open |
| [mob.PathNavigationMixin](../src/main/java/dev/cubism/mixin/mob/PathNavigationMixin.java) | PathNavigation, GroundPathNavigation, FlyingPathNavigation, WallClimberNavigation | `createPath(Lnet/minecraft/world/entity/Entity;I)Lnet/minecraft/world/level/pathfinder/Path;` | Open |
| [mob.PathNavigationRegionMixin](../src/main/java/dev/cubism/mixin/mob/PathNavigationRegionMixin.java) | PathNavigationRegion | `getBlockState`, `getFluidState`, `getChunk(II)Lnet/minecraft/world/level/chunk/ChunkAccess;` | Open |
| [mob.RangedAttackMixin](../src/main/java/dev/cubism/mixin/mob/RangedAttackMixin.java) | RangedAttackGoal, RangedBowAttackGoal, RangedCrossbowAttackGoal, CrossbowAttack | `tick` | Open |
| [mob.TargetSearchMixin](../src/main/java/dev/cubism/mixin/mob/TargetSearchMixin.java) | NearestAttackableTargetGoal | `findTarget` | Open |
| [navigation.ChunkGeneratorDistanceMixin](../src/main/java/dev/cubism/mixin/navigation/ChunkGeneratorDistanceMixin.java) | ChunkGenerator | `findNearestMapStructure`, `getNearestGeneratedStructure` | Replaced · The Forge locator checks the selected structure placements on each face and ranks starts by unfolded distance. A dedicated replay checked the closest pyramid, two different explorer-map references and the empty planet. |
| [navigation.CommandSourceStackMixin](../src/main/java/dev/cubism/mixin/navigation/CommandSourceStackMixin.java) | CommandSourceStack | `sendSuccess` | Open |
| [navigation.EyeOfEnderMixin](../src/main/java/dev/cubism/mixin/navigation/EyeOfEnderMixin.java) | EyeOfEnder | `signalTo` | Ported · The waypoint follows the unfolded route and rebases after crossing. A dedicated projectile crossed to EAST and reached the end of its vanilla flight. Survival item use found the generated stronghold and launched one eye on each of two noise planets. |
| [navigation.LocateCommandMixin](../src/main/java/dev/cubism/mixin/navigation/LocateCommandMixin.java) | LocateCommand | `showLocateResult(Lnet/minecraft/commands/CommandSourceStack;Lnet/minecraft/core/BlockPos;Lcom/mojang/datafixers/util/Pair;Ljava/lang/String;ZLjava/lang/String;Ljava/time/Duration;)I` | Ported for structure distances. Coordinates and teleport suggestions use the structure's storage position. Ordinary stronghold results matched the control. |
| [navigation.MapItemSavedDataMixin](../src/main/java/dev/cubism/mixin/navigation/MapItemSavedDataMixin.java) | MapItemSavedData | `addDecoration` | Ported · Player, banner and frame decorations unfold into the map plane. Banner placement checks projected range and retains the owning block position. Saved markers rebuild on reload. |
| [navigation.WorldCoordinatesMixin](../src/main/java/dev/cubism/mixin/navigation/WorldCoordinatesMixin.java) | WorldCoordinates | `getPosition` | Open |
| [nether.NetherPortalBlockMixin](../src/main/java/dev/cubism/mixin/nether/NetherPortalBlockMixin.java) | NetherPortalBlock | `getPortalDestination` | Open |
| [nether.PortalForcerMixin](../src/main/java/dev/cubism/mixin/nether/PortalForcerMixin.java) | PortalForcer | `canPortalReplaceBlock` | Open |
| [structure.ChunkGeneratorInvoker](../src/main/java/dev/cubism/mixin/structure/ChunkGeneratorInvoker.java) | ChunkGenerator | `getStructureGeneratingAt` | Open |
| [structure.ChunkGeneratorMixin](../src/main/java/dev/cubism/mixin/structure/ChunkGeneratorMixin.java) | ChunkGenerator | `createState`, `createStructures` | Open |
| [structure.ChunkGeneratorStructureStateMixin](../src/main/java/dev/cubism/mixin/structure/ChunkGeneratorStructureStateMixin.java) | ChunkGeneratorStructureState | `generateRingPositions`, `possibleStructureSets` | Ported for opted-in noise planet strongholds. The generator assigns the start positions to its own structure state. The paired Nether sets remain open. |
| [structure.JigsawPlacerMixin](../src/main/java/dev/cubism/mixin/structure/JigsawPlacerMixin.java) | net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement$Placer | `tryPlacingChildren` | Open |
| [structure.JigsawStructureAccessor](../src/main/java/dev/cubism/mixin/structure/JigsawStructureAccessor.java) | JigsawStructure | `projectStartToHeightmap` | Open |
| [structure.JigsawStructureMixin](../src/main/java/dev/cubism/mixin/structure/JigsawStructureMixin.java) | JigsawStructure | `findGenerationPoint` | Open |
| [structure.PoolElementStructurePieceAccessor](../src/main/java/dev/cubism/mixin/structure/PoolElementStructurePieceAccessor.java) | PoolElementStructurePiece | `liquidSettings`, `structureTemplateManager` | Open |
| [structure.RandomSpreadStructurePlacementMixin](../src/main/java/dev/cubism/mixin/structure/RandomSpreadStructurePlacementMixin.java) | RandomSpreadStructurePlacement | `getPotentialStructureChunk`, `isPlacementChunk` | Open |
| [structure.SpreadingPlacementAccessor](../src/main/java/dev/cubism/mixin/structure/SpreadingPlacementAccessor.java) | AbstractSpreadingStructurePlacement | `frequency` | Open |
| [structure.StructureMixin](../src/main/java/dev/cubism/mixin/structure/StructureMixin.java) | Structure | `findValidGenerationPoint`, `generate` | Partial · The noise generator fits stronghold pieces inside the wedge after vanilla generation. The seven-chunk portal room and 24-chunk stronghold both generated complete portal frames. Other structure adaptations remain open. |
| [structure.StructureStartMixin](../src/main/java/dev/cubism/mixin/structure/StructureStartMixin.java) | StructureStart | `placeInChunk`, `createTag`, `loadStaticStart` | Open |
| [time.AttributeTrackSamplerAccessor](../src/main/java/dev/cubism/mixin/time/AttributeTrackSamplerAccessor.java) | AttributeTrackSampler | `clock`, `modifier`, `argumentSampler` | Version-inapplicable · Forge 1.20.1 has no WorldClock or AttributeTrackSampler. PlanetTime supplies the position-dependent phase to the individual consumers. |
| [time.EnvironmentAttributeSystemMixin](../src/main/java/dev/cubism/mixin/time/EnvironmentAttributeSystemMixin.java) | EnvironmentAttributeSystem | `addDynamicLayers` | Replaced for the daylight detector, sky, fog, bed and monster spawn light test by hooks at their 1.20.1 call sites. The timeline API is absent. |
| [time.PhantomSpawnerMixin](../src/main/java/dev/cubism/mixin/time/PhantomSpawnerMixin.java) | PhantomSpawner | `tick` | Ported · Each skylit planet gets a phantom spawner. It checks the night on the player’s face before firing the Forge spawn event. The UP and DOWN nighttime spawn results reversed at midnight. |
| [time.ServerChunkCacheMixin](../src/main/java/dev/cubism/mixin/time/ServerChunkCacheMixin.java) | ServerChunkCache | `tickSpawningChunk` | Replaced for vanilla Monster light checks by sampling the actual candidate block position in Monster.isDarkEnoughToSpawn. A dedicated server ran the registered natural zombie placement rule at six face centers. Pack-specific spawn predicates remain separate. |
| [time.ServerLevelMixin](../src/main/java/dev/cubism/mixin/time/ServerLevelMixin.java) | ServerLevel | `<init>`, `tickNonPassenger`, `tickChunk`, `tick`, `destroyBlockProgress`, `sendParticles(Lnet/minecraft/server/level/ServerPlayer;ZDDDLnet/minecraft/network/protocol/Packet;)Z`, `explode` | Partial · ParticleAudienceMixin delivers normal-range particles across an edge. Remaining selectors need individual checks. |
| [time.ServerPlayerMixin](../src/main/java/dev/cubism/mixin/time/ServerPlayerMixin.java) | ServerPlayer | `doTick`, `startSleepInBed` | Replaced for bed eligibility and waking by Forge SleepingTimeCheckEvent. The first sleeper determines local dawn. A dedicated two-player test verified the separate planet clock across a restart. |
| [tracking.ChunkMapAccessor](../src/main/java/dev/cubism/mixin/tracking/ChunkMapAccessor.java) | ChunkMap | `visibleChunkMap`, `pendingUnloads`, `unloadQueue`, `toDrop` | Partial · `PlanetPregen` checks `ServerChunkCache.isPositionTicking` before counting a column and dropping its own ticket. The surface job completed with zero pending, and the region scan verified all 384 columns. The upstream unload-queue diagnostics remain open. |
| [tracking.ChunkMapMixin](../src/main/java/dev/cubism/mixin/tracking/ChunkMapMixin.java) | ChunkMap | `scheduleChunkLoad`, `save(Lnet/minecraft/world/level/chunk/ChunkAccess;)Z`, `updateChunkTracking`, `applyChunkTrackingView`, `playerIsCloseEnoughForSpawning`, `anyPlayerCloseEnoughForSpawning`, `getPlayersCloseForSpawning`, `collectSpawningChunks` | Partial · FaceChunkTickets and FaceChunkMapMixin deliver adjacent strips. |
| [tracking.ChunkMapTrackedEntityMixin](../src/main/java/dev/cubism/mixin/tracking/ChunkMapTrackedEntityMixin.java) | net.minecraft.server.level.ChunkMap$TrackedEntity | `updatePlayer` | Ported · Forge projects the viewer into the tracked entity’s storage frame for subscribed remote columns. |
| [tracking.PlayerListMixin](../src/main/java/dev/cubism/mixin/tracking/PlayerListMixin.java) | PlayerList | `placeNewPlayer`, `broadcast` | Open |
| [tracking.ServerGamePacketListenerImplMixin](../src/main/java/dev/cubism/mixin/tracking/ServerGamePacketListenerImplMixin.java) | ServerGamePacketListenerImpl | `handleUseItem`, `handlePlayerPositionChange`, `handleMoveVehicle`, `noBlocksAround` | Open |
| [worldgen.AboveBottomAnchorMixin](../src/main/java/dev/cubism/mixin/worldgen/AboveBottomAnchorMixin.java) | net.minecraft.world.level.levelgen.VerticalAnchor$AboveBottom | `resolveY` | Ported · Counts upward from the configured core. |
| [worldgen.BelowTopAnchorMixin](../src/main/java/dev/cubism/mixin/worldgen/BelowTopAnchorMixin.java) | net.minecraft.world.level.levelgen.VerticalAnchor$BelowTop | `resolveY` | Ported · Maps the reference Overworld height to the configured crust. |
| [worldgen.StretchedAnchorMixin](../src/main/java/dev/cubism/mixin/worldgen/StretchedAnchorMixin.java) | net.minecraft.world.level.levelgen.VerticalAnchor$Absolute, net.minecraft.world.level.levelgen.VerticalAnchor$RelativeToSeaLevel | `resolveY` | Ported for absolute heights. RelativeToSeaLevel is absent on 1.20.1. |
| [worldgen.TrapezoidHeightAccessor](../src/main/java/dev/cubism/mixin/worldgen/TrapezoidHeightAccessor.java) | TrapezoidHeight | `minInclusive`, `maxInclusive` | Ported · Exposes both anchors for the Forge placement-count adjustment. |
| [worldgen.UniformHeightAccessor](../src/main/java/dev/cubism/mixin/worldgen/UniformHeightAccessor.java) | UniformHeight | `minInclusive`, `maxInclusive` | Ported · Exposes both anchors for the Forge placement-count adjustment. |
| [worldgen.ChunkGeneratorAccessor](../src/main/java/dev/cubism/mixin/worldgen/ChunkGeneratorAccessor.java) | ChunkGenerator | `featuresPerStep` | Open |
| [worldgen.ChunkGeneratorBiomesMixin](../src/main/java/dev/cubism/mixin/worldgen/ChunkGeneratorBiomesMixin.java) | ChunkGenerator | `doCreateBiomes` | Replaced for noise planets in the Forge biome fill. Each quart column reuses its lowest sampled biome below the padded wedge floor. The ordinary generator retained its original sampling. |
| [worldgen.FeaturePlacerMixin](../src/main/java/dev/cubism/mixin/worldgen/FeaturePlacerMixin.java) | FeaturePlacer | `place(Lnet/minecraft/world/level/levelgen/placement/PlacedFeature;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;Z)Z` | Open |
| [worldgen.HeightRangePlacementMixin](../src/main/java/dev/cubism/mixin/worldgen/HeightRangePlacementMixin.java) | HeightRangePlacement | `modify` | Ported through getPositions. Dedicated placement sampling and saved ore counts are in the development guide. |
| [worldgen.MaterialSystemMixin](../src/main/java/dev/cubism/mixin/worldgen/MaterialSystemMixin.java) | MaterialSystem | `buildSurface`, `erodedBadlandsExtension`, `frozenOceanExtension` | Open |
| [worldgen.MinecraftServerMixin](../src/main/java/dev/cubism/mixin/worldgen/MinecraftServerMixin.java) | MinecraftServer | `loadLevel`, `createLevels`, `prepareLevels`, `tickServer`, `stopServer` | Partial · `PlanetPregen` schedules work for the requested level at the end of its ticks. It limits the job to four pending columns and releases its tickets on cancellation or level unload. The dedicated surface and full-strip runs completed 384 and 9,600 columns. Startup timing and client loading-screen trace remain open. |
| [worldgen.MonsterRoomFeatureMixin](../src/main/java/dev/cubism/mixin/worldgen/MonsterRoomFeatureMixin.java) | MonsterRoomFeature | `place(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Z` | Ported · Forge checks the spawner origin in `MonsterRoomFeature.place(FeaturePlaceContext)` before carving. In matched dedicated runs with seed 12345 for placement, the original placed a spawner outside every face at (16000, 72, 0). The port rejected it, retained the valid UP room and rejected the below-wedge origin. All three ordinary Overworld rooms still placed spawners. |
| [worldgen.MultiNoiseBiomeSourceMixin](../src/main/java/dev/cubism/mixin/worldgen/MultiNoiseBiomeSourceMixin.java) | MultiNoiseBiomeSource | `lambda$createResolver$0`, `lambda$createResolverForChunk$0` | Replaced on Forge noise planets by a generator-owned multi-noise source. Single-position lookups and chunk population use the same face rules. TerraBlender region candidates, cave preservation and separate water kinds are supported. Flat planets still use their saved flat biome. |
| [worldgen.NoiseBasedChunkGeneratorMixin](../src/main/java/dev/cubism/mixin/worldgen/NoiseBasedChunkGeneratorMixin.java) | NoiseBasedChunkGenerator | `<clinit>`, `iterateNoiseColumn`, `buildTerrain`, `getGenDepth`, `getMinY`, `applyCarvingMask`, `<init>`, `doFill`, `getOrigin`, `spawnOriginalMobs`, `buildSurface`, `generateCarvers` | Partial · NoisePlanetGenerator uses the 1.20.1 noise pipeline, clips terrain and base-column queries to the saved layout, and filters structure bounds. Version 2 folds the vanilla router before seed binding. Aquifer cells and surface materials still require seam work. |
| [worldgen.RandomStateAccessor](../src/main/java/dev/cubism/mixin/worldgen/RandomStateAccessor.java) | RandomState | `router` | Replaced for the version 2 planet by supplying the generator-owned router at ChunkMap construction. |
| [worldgen.RandomStateMixin](../src/main/java/dev/cubism/mixin/worldgen/RandomStateMixin.java) | RandomState | `getSampler` | Replaced for vanilla multi-noise biomes by seeding the climate sampler from the folded router. Both noise generator versions support saved temperature and humidity offsets and polar temperature at the biome-cell center. Noise planets also resolve per-face biome sets through the positional multi-noise source. |
| [worldgen.RegionFileStorageMixin](../src/main/java/dev/cubism/mixin/worldgen/RegionFileStorageMixin.java) | RegionFileStorage | `getRegionFile` | Replaced · The upstream hook disables synchronized region writes during pre-join generation. Auram pregenerates a selected level while other levels are playable, so each region keeps the server’s configured write behavior. The dedicated full-strip run saved all 9,600 columns at full generation status. |
| [worldgen.SpaceChunksMixin](../src/main/java/dev/cubism/mixin/worldgen/SpaceChunksMixin.java) | ChunkGenerator | `createBiomes`, `applyBiomeDecoration`, `createStructures`, `createReferences` | Partial · Both Forge generators fill newly generated space and out-of-strip chunks with the void biome. Both generators skip structure starts and decoration there. The six-face flat pyramid replay also checked intact burial chambers after restart. Reference scans remain open. |
| [worldgen.WorldGenRegionMixin](../src/main/java/dev/cubism/mixin/worldgen/WorldGenRegionMixin.java) | WorldGenRegion | `getBlockState`, `getFluidState`, `setBlock` | Partial · WorldGenWedgeMixin guards WorldGenRegion.ensureCanWrite for both planet generators. Folded feature reads remain open. |
| [worldgen.WorldGenerationContextMixin](../src/main/java/dev/cubism/mixin/worldgen/WorldGenerationContextMixin.java) | WorldGenerationContext | `<init>(Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/world/level/LevelHeightAccessor;)V` | Ported · Each context carries its own generator’s layer settings. |
| [worldgen.WorldPresetsMixin](../src/main/java/dev/cubism/mixin/worldgen/WorldPresetsMixin.java) | WorldPresets | `fromSettings` | Open |
