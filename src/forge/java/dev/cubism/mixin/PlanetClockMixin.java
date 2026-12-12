package dev.cubism.mixin;

import dev.cubism.client.PlanetClockHand;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.time.PlanetTime;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.renderer.item.ItemProperties$1")
public abstract class PlanetClockMixin {
    // Two clocks visible in the same tick may belong to different faces.
    @Unique private final Map<Entity, PlanetClockHand> cubism$hands = new WeakHashMap<>();

    @Inject(method = "unclampedCall", at = @At("HEAD"), cancellable = true)
    private void cubism$localClock(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity holder,
                                   int seed, CallbackInfoReturnable<Float> result) {
        Entity carrier = holder == null ? stack.getEntityRepresentation() : holder;
        if (carrier == null || !(carrier.level() instanceof ClientLevel world)) return;
        if (level == null) level = world;
        var layout = PlanetLayouts.of(level);
        if (layout == null || !level.dimensionType().natural()) return;
        double phase = PlanetTime.angle(layout, level, carrier.position()) / Mth.TWO_PI;
        var hand = cubism$hands.computeIfAbsent(carrier, unused -> new PlanetClockHand(phase));
        result.setReturnValue(hand.turn(level.getGameTime(), phase));
    }
}
