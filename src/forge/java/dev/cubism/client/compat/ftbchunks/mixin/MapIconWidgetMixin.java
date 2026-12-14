package dev.cubism.client.compat.ftbchunks.mixin;

import dev.cubism.client.compat.ftbchunks.PlanetMap;
import dev.ftb.mods.ftbchunks.api.client.icon.MapIcon;
import dev.ftb.mods.ftbchunks.client.gui.MapIconWidget;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbchunks.client.gui.MapIconWidget", remap = false)
public abstract class MapIconWidgetMixin {
    @Redirect(method = "updatePosition", at = @At(value = "INVOKE",
        target = "Ldev/ftb/mods/ftbchunks/api/client/icon/MapIcon;getPos(F)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 cubism$projectIcon(MapIcon icon, float delta) {
        var position = icon.getPos(delta);
        var map = ((PlanetMap.View)((MapIconWidget)(Object)this).getGui()).cubism$map();
        return map == null ? position : map.project(position);
    }
}
