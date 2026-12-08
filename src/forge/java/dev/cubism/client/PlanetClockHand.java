package dev.cubism.client;

import net.minecraft.util.Mth;

public final class PlanetClockHand {
    private long lastTick = Long.MIN_VALUE;
    private double position;
    private double velocity;

    public PlanetClockHand(double phase) {
        position = phase;
    }

    public float turn(long tick, double phase) {
        if (tick != lastTick) {
            lastTick = tick;
            double distance = Mth.positiveModulo(phase - position + 0.5, 1) - 0.5;
            velocity = (velocity + distance * 0.1) * 0.9;
            position = Mth.positiveModulo(position + velocity, 1);
        }
        return (float)position;
    }
}
