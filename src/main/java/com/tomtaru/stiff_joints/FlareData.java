package com.tomtaru.stiff_joints;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Per-player state. All times are absolute game ticks (level.getGameTime()).
 * Mutable on purpose: the attachment returns the same instance, so changes are kept.
 */
public class FlareData {
    public static final double MAX_PRESSURE = 100.0;

    public static final Codec<FlareData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.optionalFieldOf("pressure", 0.0).forGetter(d -> d.pressure),
            Codec.LONG.optionalFieldOf("last_dose_time", 0L).forGetter(d -> d.lastDoseTime),
            Codec.LONG.optionalFieldOf("damping_until", 0L).forGetter(d -> d.dampingUntil),
            Codec.LONG.optionalFieldOf("flare_until", 0L).forGetter(d -> d.flareUntil),
            Codec.LONG.optionalFieldOf("cooldown_until", 0L).forGetter(d -> d.cooldownUntil)
    ).apply(i, FlareData::new));

    private double pressure;
    private long lastDoseTime;   // when maintenance medication was last taken
    private long dampingUntil;   // reduced flare chance until this tick
    private long flareUntil;     // active flare until this tick
    private long cooldownUntil;  // no new flare until this tick

    public FlareData() {
        this(0.0, 0L, 0L, 0L, 0L);
    }

    public FlareData(double pressure, long lastDoseTime, long dampingUntil, long flareUntil, long cooldownUntil) {
        this.pressure = clamp(pressure);
        this.lastDoseTime = lastDoseTime;
        this.dampingUntil = dampingUntil;
        this.flareUntil = flareUntil;
        this.cooldownUntil = cooldownUntil;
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

    public long getFlareUntil() { return flareUntil; }
    public boolean isFlaring(long now) { return now < flareUntil; }
    public void setFlareUntil(long t) { this.flareUntil = t; }

    public long getCooldownUntil() { return cooldownUntil; }
    public boolean isOnCooldown(long now) { return now < cooldownUntil; }
    public void setCooldownUntil(long t) { this.cooldownUntil = t; }

    public void reset() {
        this.pressure = 0.0;
        this.lastDoseTime = 0L;
        this.dampingUntil = 0L;
        this.flareUntil = 0L;
        this.cooldownUntil = 0L;
    }
}