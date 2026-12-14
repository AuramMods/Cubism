package dev.cubism.worldgen;

import com.mojang.logging.LogUtils;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.popcraft.chunky.Chunky;
import org.popcraft.chunky.ChunkyProvider;
import org.popcraft.chunky.GenerationTask;
import org.popcraft.chunky.Selection;
import org.popcraft.chunky.platform.World;

final class ChunkyPregen implements PlanetPregen.Job {
    private final Chunky chunky;
    private final World world;
    private final PlanetLayout layout;
    private final UUID owner;
    private int face;
    private FaceTask task;
    private String result;

    private ChunkyPregen(Chunky chunky, World world, PlanetLayout layout, CommandSourceStack source) {
        this.chunky = chunky;
        this.world = world;
        this.layout = layout;
        owner = source.getEntity() instanceof ServerPlayer player ? player.getUUID() : null;
    }

    static PlanetPregen.Job start(ServerLevel level, PlanetLayout layout, CommandSourceStack source) {
        var chunky = ChunkyProvider.get();
        var world = chunky.getServer().getWorld(level.dimension().location().toString()).orElseThrow();
        var job = new ChunkyPregen(chunky, world, layout, source);
        if (job.schedule()) return job;
        source.sendFailure(Component.literal(job.status()));
        return null;
    }

    private boolean schedule() {
        String name = world.getName();
        if (chunky.getTrimTasks().containsKey(name) || chunky.getGenerationTasks().containsKey(name)
                || chunky.getTaskLoader().loadTask(world).filter(saved -> !saved.isCancelled()).isPresent()) {
            result = "Chunky already has an active or paused job for " + name;
            return false;
        }
        var selection = Selection.builder(chunky, world).shape("square")
            .center(layout.offsetX(Face.values()[face]), 0).radius(layout.radius()).build();
        task = new FaceTask(chunky, selection);
        if (chunky.getGenerationTasks().putIfAbsent(name, task) != null) {
            result = "Another Chunky job started for " + name;
            return false;
        }
        try {
            chunky.getScheduler().runTask(task);
            return true;
        } catch (RuntimeException failure) {
            chunky.getGenerationTasks().remove(name, task);
            LogUtils.getLogger().error("Scheduling Chunky for {}", name, failure);
            result = "Could not schedule Chunky for " + name;
            return false;
        }
    }

    public String status() {
        if (result != null) return result;
        return "Chunky face " + (face + 1) + "/6 " + Face.values()[face] + ", " + task.getCount() + "/"
            + task.getChunkIterator().total() + " chunks";
    }

    public boolean complete() {
        return result != null;
    }

    public void advance(ServerLevel level) {
        // Chunky removes a task after submitting its last chunk. Its async completions can arrive much later.
        if (chunky.getGenerationTasks().get(world.getName()) == task) return;
        if (task.stopped) result = "Chunky queue stopped on " + Face.values()[face];
        else if (task.getCount() < task.getChunkIterator().total()) return;
        else if (++face == Face.SPACE.ordinal()) result = "Chunky completed all 6 faces";
        else schedule();
        String message = world.getName() + " — " + status();
        LogUtils.getLogger().info(message);
        if (owner != null) {
            var player = level.getServer().getPlayerList().getPlayer(owner);
            if (player != null) player.sendSystemMessage(Component.literal(message));
        }
    }

    public void cancel(ServerLevel level) {
        if (!complete()) task.stop(true);
    }

    // Chunky marks normal completion as cancelled too. An explicit stop/pause must end the queue.
    private static final class FaceTask extends GenerationTask {
        volatile boolean stopped;

        FaceTask(Chunky chunky, Selection selection) {
            super(chunky, selection);
        }

        @Override
        public void stop(boolean cancelled) {
            stopped = true;
            super.stop(cancelled);
        }
    }
}
