package com.tomtaru.stiff_joints.client;

import com.tomtaru.stiff_joints.FlareSyncPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Latest snapshot received from the server, plus a client clock that stops while the game is paused.
 * Deliberately free of Minecraft client classes, so it is safe to load on a dedicated server
 * (the packet handler reference lives in common code).
 */
public class ClientFlareState {
    private static final int STALE_AFTER_TICKS = 100; // 5 s of game time

    private static long clientTick;          // advanced by ClientFlareTicker, frozen while paused
    private static FlareSyncPayload latest;
    private static long receivedTick;
    private static long flareStartTick = -1; // when the current flare was first seen

    public static void tick() { clientTick++; }
    public static long currentTick() { return clientTick; }

    /** Runs on the main client thread. */
    public static void handle(FlareSyncPayload payload, IPayloadContext context) {
        boolean wasFlaring = flareTicksLeft() > 0;
        latest = payload;
        receivedTick = clientTick;
        if (!wasFlaring && payload.flareTicks() > 0) flareStartTick = clientTick;
    }

    /** The latest snapshot, or null when none arrived recently. */
    public static FlareSyncPayload get() {
        if (latest == null || ticksSinceReceived() > STALE_AFTER_TICKS) return null;
        return latest;
    }

    /** Ticks since the snapshot arrived, so countdowns keep moving between packets. */
    public static int ticksSinceReceived() {
        return (int) (clientTick - receivedTick);
    }

    /** Ticks of flare left, counted down locally between packets. 0 when not flaring. */
    public static int flareTicksLeft() {
        if (latest == null) return 0;
        return Math.max(0, latest.flareTicks() - ticksSinceReceived());
    }

    /** Ticks since the current flare started (for the fade-in). */
    public static int flareTicksElapsed() {
        return flareStartTick < 0 ? 0 : (int) (clientTick - flareStartTick);
    }
}
