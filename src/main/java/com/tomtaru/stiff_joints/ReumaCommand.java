package com.tomtaru.stiff_joints;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Debug/test commands. Requires permission level 2 (cheats on in singleplayer). */
@EventBusSubscriber(modid = TmtSJMain.MODID)
public class ReumaCommand {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("reuma")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("status").executes(ReumaCommand::status))
                        .then(Commands.literal("flare").executes(ReumaCommand::flare))
                        .then(Commands.literal("reset").executes(ReumaCommand::reset))
                        .then(Commands.literal("set")
                                .then(Commands.argument("pressure", DoubleArgumentType.doubleArg(0, FlareData.MAX_PRESSURE))
                                        .executes(ReumaCommand::set))));
    }

    private static int status(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        FlareData data = player.getData(ModAttachments.FLARE_DATA);
        long now = player.level().getGameTime();

        String dose = data.getLastDoseTime() == 0L
                ? "never"
                : seconds(now - data.getLastDoseTime()) + " s ago";

        String text = String.format(
                "Stiff Joints%n"
                        + "  pressure: %.1f / %.0f%n"
                        + "  flare chance per roll: %.1f%%%n"
                        + "  flaring: %s%n"
                        + "  damped: %s%n"
                        + "  cooldown: %s%n"
                        + "  last dose: %s%s",
                data.getPressure(), FlareData.MAX_PRESSURE,
                FlareHandler.flareChance(data, now) * 100.0,
                remaining(data.isFlaring(now), data.getFlareUntil() - now),
                remaining(data.isDamped(now), data.getDampingUntil() - now),
                remaining(data.isOnCooldown(now), data.getCooldownUntil() - now),
                dose,
                Config.ENABLED.get() ? "" : "\n  (mod is disabled in config)");

        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int flare(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        FlareData data = player.getData(ModAttachments.FLARE_DATA);
        FlareHandler.startFlare(player, data, player.level().getGameTime());
        ctx.getSource().sendSuccess(() -> Component.literal("Flare triggered."), false);
        return 1;
    }

    private static int set(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        double value = DoubleArgumentType.getDouble(ctx, "pressure");
        player.getData(ModAttachments.FLARE_DATA).setPressure(value);
        ctx.getSource().sendSuccess(() -> Component.literal(String.format("Pressure set to %.1f.", value)), false);
        return 1;
    }

    private static int reset(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        player.getData(ModAttachments.FLARE_DATA).reset();
        ctx.getSource().sendSuccess(() -> Component.literal("Stiff Joints state reset."), false);
        return 1;
    }

    private static long seconds(long ticks) {
        return Math.max(0L, ticks) / 20L;
    }

    private static String remaining(boolean active, long ticksLeft) {
        return active ? "yes (" + seconds(ticksLeft) + " s left)" : "no";
    }
}