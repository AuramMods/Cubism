package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import net.irisshaders.iris.shaderpack.materialmap.NamespacedId;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.ShaderPack", remap = false)
public abstract class PlanetShaderPackMixin {
    // Only the shader program lookup follows the source. Pipeline and terrain caches belong to the mirror.
    @ModifyVariable(method = "getProgramSet", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private NamespacedId cubism$mirrorPrograms(NamespacedId dimension) {
        var key = ResourceLocation.tryBuild(dimension.getNamespace(), dimension.getName());
        if (key == null) return dimension;
        var source = PlanetLayouts.shaderDimension(key);
        return source.equals(key) ? dimension : new NamespacedId(source.getNamespace(), source.getPath());
    }
}
