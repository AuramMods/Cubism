package dev.cubism.client;

public final class PlanetChunkRefresh {
    private static final ThreadLocal<Boolean> refreshing = new ThreadLocal<>();

    private PlanetChunkRefresh() {}

    public static void read(Runnable packet) {
        if (inProgress()) {
            packet.run();
            return;
        }
        refreshing.set(true);
        try {
            packet.run();
        } finally {
            refreshing.remove();
        }
    }

    public static boolean inProgress() {
        return refreshing.get() == Boolean.TRUE;
    }
}
