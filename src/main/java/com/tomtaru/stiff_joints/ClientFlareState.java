package com.tomtaru.stiff_joints;

import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Latest snapshot received from the server. Deliberately free of Minecraft client classes,
 * so it is safe to load on a dedicated server (the packet handler reference is in common code).
 */
public class ClientFlareState {
    private static final long STALE_AFTER_MS = 5_000L;

    private static FlareSyncPayload latest;
    private static long receivedAtNanos;

    /** Runs on the main client thread. */
    public static void handle(FlareSyncPayload payload, IPayloadContext context) {
        latest = payload;
        receivedAtNanos = System.nanoTime();
    }

    /** The latest snapshot, or null when none arrived recently (debug_screen off, or not in a world). */
    public static FlareSyncPayload get() {
        if (latest == null) return null;
        long ageMs = (System.nanoTime() - receivedAtNanos) / 1_000_000L;
        return ageMs > STALE_AFTER_MS ? null : latest;
    }

    /** Ticks that have passed since the snapshot arrived, so countdowns keep moving between packets. */
    public static int ticksSinceReceived() {
        return (int) ((System.nanoTime() - receivedAtNanos) / 50_000_000L);
    }
}