package dev.cubism.compat;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class ForgeMixinPlugin implements IMixinConfigPlugin {
    private static final String CRACK_MAP = "it/unimi/dsi/fastutil/longs/Long2ObjectMap";
    private static final String ASYNC_PARTICLES_CONFIG = "forge/fun/qu_an/minecraft/asyncparticles/client/config/ConfigHelper";

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) { return true; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode target, String mixinClassName, IMixinInfo mixin) {}

    @Override
    public void postApply(String targetClassName, ClassNode target, String mixinClassName, IMixinInfo mixin) {
        if (mixinClassName.equals("dev.cubism.mixin.PlanetSkyLightMixin")) foldFleroviumSoundRange(target);
        if (mixinClassName.equals("dev.cubism.mixin.BlockFeedbackViewMixin")) restoreFoldedCrackDraw(target);
        if (mixinClassName.equals("dev.cubism.mixin.PlanetRainColumnsMixin")) preserveFoldedRain(target);
    }

    private static void preserveFoldedRain(ClassNode target) {
        for (var method : target.methods) {
            if (!method.name.endsWith("$beforeRenderSnowAndRain")) continue;
            for (var instruction : method.instructions.toArray()) {
                if (!(instruction instanceof MethodInsnNode call) || call.getOpcode() != Opcodes.INVOKESTATIC
                        || !call.owner.equals(ASYNC_PARTICLES_CONFIG) || !call.name.equals("isCullWeathers")
                        || !call.desc.equals("()Z")) continue;

                // AsyncParticles tests columns against the main camera frustum before Cubism folds them.
                method.instructions.insertBefore(call, new VarInsnNode(Opcodes.ALOAD, 0));
                method.instructions.insert(call, new MethodInsnNode(Opcodes.INVOKESPECIAL, target.name,
                    "cubism$cullRain", "(Z)Z", false));
            }
        }
    }

    private static void restoreFoldedCrackDraw(ClassNode target) {
        for (var method : target.methods) {
            if (!method.name.endsWith("$flerovium$fasterBlockBreakingRendering")
                    || !method.desc.startsWith("(L" + CRACK_MAP + ";")
                    || !method.desc.endsWith(")Lit/unimi/dsi/fastutil/objects/ObjectSet;")) continue;

            // Flerovium draws the entries itself and returns an empty set. Let the folded loop consume them on planets.
            var optimized = new LabelNode();
            var vanillaOnPlanets = new InsnList();
            vanillaOnPlanets.add(new VarInsnNode(Opcodes.ALOAD, 0));
            vanillaOnPlanets.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, target.name, "cubism$hasPlanetCracks", "()Z", false));
            vanillaOnPlanets.add(new JumpInsnNode(Opcodes.IFEQ, optimized));
            vanillaOnPlanets.add(new VarInsnNode(Opcodes.ALOAD, 1));
            vanillaOnPlanets.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, CRACK_MAP, "long2ObjectEntrySet",
                "()Lit/unimi/dsi/fastutil/objects/ObjectSet;", true));
            vanillaOnPlanets.add(new InsnNode(Opcodes.ARETURN));
            vanillaOnPlanets.add(optimized);
            vanillaOnPlanets.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            method.instructions.insert(vanillaOnPlanets);
        }
    }

    private static void foldFleroviumSoundRange(ClassNode target) {
        for (var method : target.methods) {
            if (!method.name.endsWith("$flerovium$onPlaySoundDistanceCull")) continue;

            // Flerovium checks range before ClientLevel creates a sound instance.
            for (var instruction : method.instructions.toArray()) {
                if (!(instruction instanceof MethodInsnNode call) || !call.owner.equals("net/minecraft/world/phys/Vec3")
                    || !call.desc.equals("(DDD)D") || !(call.name.equals("m_82531_") || call.name.equals("distanceToSqr"))) continue;
                method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "dev/cubism/client/FoldedSoundDistance", "squared", "(Lnet/minecraft/world/phys/Vec3;DDD)D", false));
            }
        }
    }
}
