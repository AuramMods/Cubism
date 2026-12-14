package dev.cubism.worldgen;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.cubism.Cubism;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.network.PlanetLayouts;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Cubism.ID)
public final class PlanetPregen {
    private static final TicketType<ChunkPos> TICKET = TicketType.create("cubism_pregen", java.util.Comparator.comparingLong(ChunkPos::toLong));
    private static final Map<ServerLevel, Job> jobs = new IdentityHashMap<>();
    private static final int IN_FLIGHT = 4;

    private PlanetPregen() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("cubism")
            .then(Commands.literal("pregen").requires(source -> source.hasPermission(2))
                .then(Commands.argument("planet", DimensionArgument.dimension())
                    .then(Commands.literal("chunky").executes(ctx -> start(ctx, Mode.CHUNKY)))
                    .then(Commands.literal("surface").executes(ctx -> start(ctx, Mode.SURFACE)))
                    .then(Commands.literal("full").executes(ctx -> start(ctx, Mode.FULL)))
                    .then(Commands.literal("status").executes(ctx -> inspect(ctx, false)))
                    .then(Commands.literal("cancel").executes(ctx -> inspect(ctx, true))))));
    }

    private enum Mode { CHUNKY, SURFACE, FULL }

    private static int start(CommandContext<CommandSourceStack> ctx, Mode mode) throws CommandSyntaxException {
        var source = ctx.getSource();
        if (mode == Mode.CHUNKY && !ModList.get().isLoaded("chunky")) {
            source.sendFailure(Component.literal("Chunky is unavailable. Use surface for built-in pregeneration."));
            return 0;
        }
        var level = DimensionArgument.getDimension(ctx, "planet");
        var layout = PlanetLayouts.of(level);
        if (layout == null) {
            source.sendFailure(Component.literal("This dimension has no planet generator."));
            return 0;
        }
        var previous = jobs.get(level);
        if (previous != null && !previous.complete()) return report(source, level);
        if (mode == Mode.CHUNKY) {
            var job = ChunkyPregen.start(level, layout, source);
            if (job == null) return 0;
            jobs.put(level, job);
        } else {
            jobs.put(level, new TicketJob(layout, mode == Mode.FULL));
        }
        return report(source, level);
    }

    private static int inspect(CommandContext<CommandSourceStack> ctx, boolean cancel) throws CommandSyntaxException {
        var source = ctx.getSource();
        var id = ctx.getArgument("planet", ResourceLocation.class);
        if (PendingPlanets.waiting(source.getServer(), id)) {
            source.sendSuccess(() -> Component.literal(id + " is dormant. No pregeneration job."), false);
            return 0;
        }
        var level = DimensionArgument.getDimension(ctx, "planet");
        if (cancel && jobs.containsKey(level)) {
            release(level);
            source.sendSuccess(() -> Component.literal("Cleared pregeneration for " + level.dimension().location()), false);
            return 1;
        }
        return report(source, level);
    }

    private static int report(CommandSourceStack source, ServerLevel level) {
        var job = jobs.get(level);
        String status = job == null ? "No pregeneration job" : job.status();
        source.sendSuccess(() -> Component.literal(level.dimension().location() + " — " + status), false);
        return job == null ? 0 : 1;
    }

    private static void release(ServerLevel level) {
        var job = jobs.remove(level);
        if (job != null) job.cancel(level);
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) release(level);
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        var job = jobs.get(level);
        if (job != null && !job.complete()) job.advance(level);
    }

    interface Job {
        String status();
        boolean complete();
        void advance(ServerLevel level);
        void cancel(ServerLevel level);
    }

    private static final class TicketJob implements Job {
        final PlanetLayout layout;
        final boolean full;
        final int first, side;
        final long perFace, total;
        final List<ChunkPos> pending = new ArrayList<>(IN_FLIGHT);
        long next, ready;

        TicketJob(PlanetLayout layout, boolean full) {
            this.layout = layout;
            this.full = full;
            int edge = full ? layout.spacing() / 2 : layout.radius();
            first = -edge >> 4;
            side = ((full ? edge - 1 : edge) >> 4) - first + 1;
            perFace = (long)side * side;
            total = 6 * perFace;
        }

        public String status() {
            return (full ? "Full strips" : "Surface") + " " + ready + "/" + total + " columns, " + pending.size() + " pending";
        }

        public void cancel(ServerLevel level) {
            for (var pos : pending) level.getChunkSource().removeRegionTicket(TICKET, pos, 1, pos);
        }

        public boolean complete() {
            return ready == total;
        }

        public void advance(ServerLevel level) {
            var chunks = level.getChunkSource();
            pending.removeIf(pos -> {
                if (!chunks.isPositionTicking(pos.toLong())) return false;
                chunks.removeRegionTicket(TICKET, pos, 1, pos);
                ready++;
                return true;
            });
            while (pending.size() < IN_FLIGHT && next < total) {
                int face = (int)(next / perFace);
                long column = next++ % perFace;
                int x = first + (int)(column % side) + face * (layout.spacing() >> 4);
                var pos = new ChunkPos(x, first + (int)(column / side));
                chunks.addRegionTicket(TICKET, pos, 1, pos);
                pending.add(pos);
            }
        }
    }
}
