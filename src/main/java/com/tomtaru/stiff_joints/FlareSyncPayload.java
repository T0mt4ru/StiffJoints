package com.tomtaru.stiff_joints;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server -> client snapshot of the player's flare state, sent once per second for the F3 screen.
 * Times are "ticks left" so the client never has to know the server's game time.
 */
public record FlareSyncPayload(float pressure, float gainPerMinute,
                               int flareTicks, int dampTicks, int cooldownTicks,
                               float flareChancePercent) implements CustomPacketPayload {

    public static final Type<FlareSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(TmtSJMain.MODID, "flare_sync"));

    public static final StreamCodec<ByteBuf, FlareSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, FlareSyncPayload::pressure,
            ByteBufCodecs.FLOAT, FlareSyncPayload::gainPerMinute,
            ByteBufCodecs.VAR_INT, FlareSyncPayload::flareTicks,
            ByteBufCodecs.VAR_INT, FlareSyncPayload::dampTicks,
            ByteBufCodecs.VAR_INT, FlareSyncPayload::cooldownTicks,
            ByteBufCodecs.FLOAT, FlareSyncPayload::flareChancePercent,
            FlareSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}