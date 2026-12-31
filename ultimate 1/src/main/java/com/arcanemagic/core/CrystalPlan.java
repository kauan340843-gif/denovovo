package com.arcanemagic.core;

/** Trajetória de cada cristal da Tempestade. Determinística: o dano (servidor) coincide com o visual (cliente). */
public final class CrystalPlan {
    public static final int COUNT = 200;
    public static final int RADIUS = 12;
    public static final int FALL_TICKS = 14;

    public record Shard(double dx, double dz, double skyAngle, double skyRadius, double height, int launchTick) {
        public int impactTick() { return launchTick + FALL_TICKS; }
    }

    private CrystalPlan() {}

    public static Shard shard(long seed, int i) {
        double a = rnd(seed, i, 1) * Math.PI * 2, r = Math.sqrt(rnd(seed, i, 2)) * RADIUS;
        return new Shard(Math.cos(a) * r, Math.sin(a) * r, rnd(seed, i, 3) * Math.PI * 2,
                4 + rnd(seed, i, 4) * 14, 18 + rnd(seed, i, 5) * 8, 70 + (int) (rnd(seed, i, 6) * 70));
    }

    /** SplitMix64 -> [0, 1). */
    public static double rnd(long seed, int i, int salt) {
        long z = seed + i * 0x9E3779B97F4A7C15L + salt * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z ^= z >>> 31;
        return (z >>> 11) * 0x1.0p-53;
    }
}
