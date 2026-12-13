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
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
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
                    .then(Commands.literal("chunky").executes(PlanetPregen::chunky))
                    .then(Commands.literal("surface").executes(ctx -> start(ctx, false)))
                    .then(Commands.literal("full").executes(ctx -> start(ctx, true)))
                    .then(Commands.literal("status").executes(ctx -> report(ctx.getSource(), DimensionArgument.getDimension(ctx, "planet"))))
                    .then(Commands.literal("cancel").executes(ctx -> cancel(ctx.getSource(), DimensionArgument.getDimension(ctx, "planet")))))));
    }

    private static int chunky(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        var source = ctx.getSource();
        var level = DimensionArgument.getDimension(ctx, "planet");
        var layout = PlanetLayouts.of(level);
        if (layout == null) {
            source.sendFailure(Component.literal("This dimension has no planet generator."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Select the world and square shape. Start each face separately and wait for it to finish."), false);
        suggest(source, "", "/chunky world " + level.dimension().location());
        suggest(source, "", "/chunky shape square");
        int edge = layout.radius();
        for (var face : PlanetLayout.Face.values()) {
            if (face == PlanetLayout.Face.SPACE) continue;
            int center = layout.offsetX(face);
            suggest(source, face.name() + " ", "/chunky corners " + (center - edge) + " " + -edge + " " + (center + edge) + " " + edge);
        }
        suggest(source, "", "/chunky start");
        return 1;
    }

    private static void suggest(CommandSourceStack source, String prefix, String command) {
        source.sendSuccess(() -> Component.literal(prefix + command).withStyle(style -> style.withUnderlined(true)
            .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command))), false);
    }

    private static int start(CommandContext<CommandSourceStack> ctx, boolean full) throws CommandSyntaxException {
        var level = DimensionArgument.getDimension(ctx, "planet");
        var layout = PlanetLayouts.of(level);
        if (layout == null) {
            ctx.getSource().sendFailure(Component.literal("This dimension has no planet generator."));
            return 0;
        }
        var previous = jobs.get(level);
        if (previous == null || previous.complete()) jobs.put(level, new Job(layout, full));
        return report(ctx.getSource(), level);
    }

    private static int report(CommandSourceStack source, ServerLevel level) {
        var job = jobs.get(level);
        String status = job == null ? "No pregeneration job" : (job.full ? "Full strips" : "Surface")
            + " " + job.ready + "/" + job.total + " columns, " + job.pending.size() + " pending";
        source.sendSuccess(() -> Component.literal(level.dimension().location() + " — " + status), false);
        return job == null ? 0 : 1;
    }

    private static int cancel(CommandSourceStack source, ServerLevel level) {
        release(level);
        return report(source, level);
    }

    private static void release(ServerLevel level) {
        var job = jobs.remove(level);
        if (job != null) for (var pos : job.pending) level.getChunkSource().removeRegionTicket(TICKET, pos, 1, pos);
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

    private static final class Job {
        final PlanetLayout layout;
        final boolean full;
        final int first, side;
        final long perFace, total;
        final List<ChunkPos> pending = new ArrayList<>(IN_FLIGHT);
        long next, ready;

        Job(PlanetLayout layout, boolean full) {
            this.layout = layout;
            this.full = full;
            int edge = full ? layout.spacing() / 2 : layout.radius();
            first = -edge >> 4;
            side = ((full ? edge - 1 : edge) >> 4) - first + 1;
            perFace = (long)side * side;
            total = 6 * perFace;
        }

        boolean complete() {
            return ready == total;
        }

        void advance(ServerLevel level) {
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
