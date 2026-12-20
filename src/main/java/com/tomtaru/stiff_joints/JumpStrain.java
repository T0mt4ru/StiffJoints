package com.tomtaru.stiff_joints;

/**
 * Short-lived "how much have I been jumping" meter. Not saved: it resets on death and relog,
 * which is fine for something that drains within seconds.
 * Each jump adds 1; the value drains over time (rate is passed in from FlareHandler's constants).
 */
public class JumpStrain {
    private double strain;
    private long lastTick;

    /** Drains for the time since the last jump, adds this jump, returns the new strain. */
    public double registerJump(long now, double drainPerSecond, double max) {
        strain = Math.min(max, current(now, drainPerSecond) + 1.0);
        lastTick = now;
        return strain;
    }

    /** Strain right now, after draining. Does not change any state. */
    public double current(long now, double drainPerSecond) {
        double elapsedSeconds = Math.max(0L, now - lastTick) / 20.0;
        return Math.max(0.0, strain - elapsedSeconds * drainPerSecond);
    }
}