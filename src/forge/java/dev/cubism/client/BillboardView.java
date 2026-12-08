package dev.cubism.client;

import net.minecraft.world.phys.Vec3;

public interface BillboardView {
    Vec3 cubism$renderOrigin(Vec3 eye, float partial);
}
