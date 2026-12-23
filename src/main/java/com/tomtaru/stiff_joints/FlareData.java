package com.tomtaru.stiff_joints;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Per-player state. All times are absolute game ticks (level.getGameTime()).
 * Mutable on purpose: the attachment returns the same instance, so changes are kept.
 */
public class FlareData {
    public static final double MAX_PRESSURE = 100.0;

    /** Protection is at full strength until this share of the relief window is left, then fades out linearly. */
    public static final double WEAR_OFF_FRACTION = 0.3;

    public static final Codec<FlareData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.optionalFieldOf("pressure", 0.0).forGetter(d -> d.pressure),
            Codec.LONG.optionalFieldOf("last_dose_time", 0L).forGetter(d -> d.lastDoseTime),
            Codec.LONG.optionalFieldOf("damping_until", 0L).forGetter(d -> d.dampingUntil),
            Codec.LONG.optionalFieldOf("flare_until", 0L).forGetter(d -> d.flareUntil),
            Codec.LONG.optionalFieldOf("cooldown_until", 0L).forGetter(d -> d.cooldownUntil),
            Codec.DOUBLE.optionalFieldOf("pending_relief", 0.0).forGetter(d -> d.pendingRelief),
            Codec.DOUBLE.optionalFieldOf("window_relief", 0.0).forGetter(d -> d.windowRelief),
            Codec.DOUBLE.optionalFieldOf("window_flare_cut", 0.0).forGetter(d -> d.windowFlareCut),
            Codec.LONG.optionalFieldOf("window_total_ticks", 0L).forGetter(d -> d.windowTotalTicks),
            Codec.LONG.optionalFieldOf("logout_time", -1L).forGetter(d -> d.logoutTime)
    ).apply(i, FlareData::new));

    private double pressure;
    private long lastDoseTime;     // when medication that actually gave relief was last taken
    private long dampingUntil;     // relief window (medication protection) until this tick
    private long flareUntil;       // active flare until this tick
    private long cooldownUntil;    // no new flare until this tick

    // Medication relief window (see MedicationEffect / FlareHandler.deliverRelief)
    private double pendingRelief;  // relief granted but not yet paid out
    private double windowRelief;   // largest relief total granted in the current window
    private double windowFlareCut; // largest flare shortening applied in the current window
    private long windowTotalTicks; // length of the window as of the latest dose, the wear-off fade is measured against it

    // Game time of the last clean logout, -1 when online. Used to freeze the timers while offline.
    private long logoutTime = -1L;

    // Not saved: the last time any relief effect was applied, to tell a lingering cloud from a new dose.
    private long lastApplicationTick = -1000L;

    public FlareData() {
        this(0.0, 0L, 0L, 0L, 0L, 0.0, 0.0, 0.0, 0L, -1L);
    }

    public FlareData(double pressure, long lastDoseTime, long dampingUntil, long flareUntil, long cooldownUntil,
                     double pendingRelief, double windowRelief, double windowFlareCut, long windowTotalTicks,
                     long logoutTime) {
        this.pressure = clamp(pressure);
        this.lastDoseTime = lastDoseTime;
        this.dampingUntil = dampingUntil;
        this.flareUntil = flareUntil;
        this.cooldownUntil = cooldownUntil;
        this.pendingRelief = Math.max(0.0, pendingRelief);
        this.windowRelief = Math.max(0.0, windowRelief);
        this.windowFlareCut = Math.max(0.0, windowFlareCut);
        this.windowTotalTicks = Math.max(0L, windowTotalTicks);
        this.logoutTime = logoutTime;
    }

    private static double clamp(double v) {
        return Math.max(0.0, Math.min(MAX_PRESSURE, v));
    }

    public double getPressure() { return pressure; }
    public void setPressure(double p) { this.pressure = clamp(p); }
    public void addPressure(double delta) { this.pressure = clamp(this.pressure + delta); }

    public long getLastDoseTime() { return lastDoseTime; }
    public void setLastDoseTime(long t) { this.lastDoseTime = t; }

    public long getDampingUntil() { return dampingUntil; }
    public boolean isDamped(long now) { return now < dampingUntil; }
    public void setDampingUntil(long t) { this.dampingUntil = t; }

    /**
     * Medication protection from 0 to 1. 1 = full strength, fading to 0 over the last WEAR_OFF_FRACTION
     * of the window. 0 when no relief window is active.
     */
    public double protection(long now) {
        if (now >= dampingUntil) return 0.0;
        if (windowTotalTicks <= 0L) return 1.0;
        double remaining = (double) (dampingUntil - now) / (double) windowTotalTicks;
        return remaining >= WEAR_OFF_FRACTION ? 1.0 : Math.max(0.0, remaining / WEAR_OFF_FRACTION);
    }

    /** Still protected enough for the discrete effects (flares one level weaker, no background stiffness). */
    public boolean isProtected(long now) { return protection(now) >= 0.5; }

    public long getFlareUntil() { return flareUntil; }
    public boolean isFlaring(long now) { return now < flareUntil; }
    public void setFlareUntil(long t) { this.flareUntil = t; }

    public long getCooldownUntil() { return cooldownUntil; }
    public boolean isOnCooldown(long now) { return now < cooldownUntil; }
    public void setCooldownUntil(long t) { this.cooldownUntil = t; }

    public double getPendingRelief() { return pendingRelief; }
    public void addPendingRelief(double delta) { this.pendingRelief = Math.max(0.0, this.pendingRelief + delta); }

    public double getWindowRelief() { return windowRelief; }
    public void setWindowRelief(double v) { this.windowRelief = Math.max(0.0, v); }

    public double getWindowFlareCut() { return windowFlareCut; }
    public void setWindowFlareCut(double v) { this.windowFlareCut = Math.max(0.0, v); }

    public long getWindowTotalTicks() { return windowTotalTicks; }
    public void setWindowTotalTicks(long v) { this.windowTotalTicks = Math.max(0L, v); }

    /** A new dose after the old one started wearing off: the "biggest dose" bookkeeping starts over, unpaid relief stays. */
    public void startNewReliefWindow() {
        this.windowRelief = 0.0;
        this.windowFlareCut = 0.0;
    }

    /** The relief window is over: whatever relief was not paid out yet is lost. */
    public void resetReliefWindow() {
        this.pendingRelief = 0.0;
        this.windowRelief = 0.0;
        this.windowFlareCut = 0.0;
        this.windowTotalTicks = 0L;
    }

    public long getLogoutTime() { return logoutTime; }
    public void setLogoutTime(long t) { this.logoutTime = t; }

    /**
     * Moves every running timer forward, as if the player had never been away. A timer that had already
     * run out stays run out, one that was still running keeps exactly its remaining time.
     */
    public void shiftTimers(long ticks) {
        if (lastDoseTime > 0L) lastDoseTime += ticks;
        if (dampingUntil > 0L) dampingUntil += ticks;
        if (flareUntil > 0L) flareUntil += ticks;
        if (cooldownUntil > 0L) cooldownUntil += ticks;
    }

    public long getLastApplicationTick() { return lastApplicationTick; }
    public void setLastApplicationTick(long t) { this.lastApplicationTick = t; }

    public void reset() {
        this.pressure = 0.0;
        this.lastDoseTime = 0L;
        this.dampingUntil = 0L;
        this.flareUntil = 0L;
        this.cooldownUntil = 0L;
        resetReliefWindow();
    }
}