package com.tomtaru.stiff_joints;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.tomtaru.stiff_joints.handlers.FlareHandler;
import com.tomtaru.stiff_joints.handlers.SleepHandler;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Debug/test commands. Requires permission level 2 (cheats on in singleplayer). */
@EventBusSubscriber(modid = TmtSJMain.MODID)
public class ModCommand {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("stiff_joints")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("status").executes(ModCommand::status))
                        .then(Commands.literal("flare").executes(ModCommand::flare))
                        .then(Commands.literal("wake").executes(ModCommand::wake))
                        .then(Commands.literal("reset").executes(ModCommand::reset))
                        .then(Commands.literal("set")
                                .then(Commands.argument("pressure", DoubleArgumentType.doubleArg(0, FlareData.MAX_PRESSURE))
                                        .executes(ModCommand::set))));
    }

    private static int status(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        FlareData data = player.getData(ModAttachments.FLARE_DATA);
        long now = player.level().getGameTime();

        String dose = data.getLastDoseTime() == 0L
                ? "never"
                : seconds(now - data.getLastDoseTime()) + " s ago";

        BlockPos pos = player.blockPosition();
        Holder<Biome> biomeHolder = player.level().getBiome(pos);
        Biome biome = biomeHolder.value();
        String biomeName = biomeHolder.unwrapKey().map(key -> key.location().toString()).orElse("unknown");
        String climate = biome.coldEnoughToSnow(pos) ? "COLD, pressure builds faster"
                : FlareHandler.isWarmBiome(biome) ? "WARM, pressure builds slower"
                : "neutral";
        FlareHandler.GainBreakdown gain = FlareHandler.gainBreakdown(player, data, now);

        String text = String.format(
                "Stiff Joints%n"
                        + "  pressure: %.1f / %.0f%n"
                        + "  gain: %.2f per minute%n"
                        + "    passive %.3f/s, cold %.3f/s, rain %.3f/s, sprint %.3f/s%n"
                        + "    x%.2f warm biome, x%.2f damped, x%.2f config multiplier%n"
                        + "  jump strain: %.1f (adds pressure above %.1f)%n"
                        + "  biome: %s (base temp %.2f): %s%n"
                        + "  flare chance per roll: %.1f%%%n"
                        + "  flaring: %s%n"
                        + "  damped: %s%n"
                        + "  relief: %.1f still to come (largest dose this window: %.1f)%n"
                        + "  protection: %.0f%% (fades over the last 30%% of a window)%n"
                        + "  cooldown: %s%n"
                        + "  last dose: %s%s",
                data.getPressure(), FlareData.MAX_PRESSURE,
                gain.perSecond() * 60.0,
                gain.passive(), gain.cold(), gain.rain(), gain.sprint(),
                gain.warmFactor(), gain.dampedFactor(), gain.multiplier(),
                FlareHandler.jumpStrain(player, now), FlareHandler.JUMP_STRAIN_THRESHOLD,
                biomeName, biome.getBaseTemperature(), climate,
                FlareHandler.flareChance(data, now) * 100.0,
                remaining(data.isFlaring(now), data.getFlareUntil() - now),
                remaining(data.isDamped(now), data.getDampingUntil() - now),
                data.getPendingRelief(), data.getWindowRelief(),
                data.protection(now) * 100.0,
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

    private static int wake(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        SleepHandler.applyWakeUp(player);
        ctx.getSource().sendSuccess(() -> Component.literal("Simulated waking up after a full night."), false);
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
