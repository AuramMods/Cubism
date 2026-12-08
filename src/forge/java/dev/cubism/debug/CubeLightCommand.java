package dev.cubism.debug;

import dev.cubism.Cubism;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.LightLayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Cubism.ID)
public final class CubeLightCommand {
    private CubeLightCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("cubelight").requires(source -> source.hasPermission(2))
            .then(Commands.argument("pos", BlockPosArgument.blockPos()).executes(ctx -> {
                var level = ctx.getSource().getLevel();
                var pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
                var layout = PlanetLayouts.of(level);
                BlockPos owner = layout == null ? pos : BlockPos.of(layout.ownerNode(pos.asLong()));
                int block = level.getBrightness(LightLayer.BLOCK, owner);
                int sky = level.getBrightness(LightLayer.SKY, owner);
                ctx.getSource().sendSuccess(() -> Component.literal(level.dimension().location() + " owner "
                    + owner.toShortString() + " block=" + block + " sky=" + sky), false);
                return block;
            })));
    }
}
