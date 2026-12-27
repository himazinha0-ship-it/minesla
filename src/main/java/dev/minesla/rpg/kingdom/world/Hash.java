package dev.minesla.rpg.kingdom.world;

/** Sorteios que dependem só da posição: o mesmo lugar dá sempre o mesmo número, em qualquer ordem e em qualquer thread. */
public final class Hash {
    private Hash() {}

    public static long mix(long seed, long a, long b) {
        long hash = seed ^ a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL;
        hash = (hash ^ hash >>> 31) * 0xBF58476D1CE4E5B9L;
        hash = (hash ^ hash >>> 27) * 0x94D049BB133111EBL;
        return hash ^ hash >>> 31;
    }

    /** De 0 a 1. */
    public static double unit(long seed, long a, long b) {
        return (mix(seed, a, b) >>> 11) * 0x1.0p-53;
    }

    /** Ruído suave de 0 a 1, com manchas do tamanho de {@code scale}. */
    public static double smooth(long seed, double x, double z, double scale) {
        double cellX = x / scale;
        double cellZ = z / scale;
        long floorX = (long) Math.floor(cellX);
        long floorZ = (long) Math.floor(cellZ);
        double tx = ease(cellX - floorX);
        double tz = ease(cellZ - floorZ);
        double north = lerp(tx, unit(seed, floorX, floorZ), unit(seed, floorX + 1, floorZ));
        double south = lerp(tx, unit(seed, floorX, floorZ + 1), unit(seed, floorX + 1, floorZ + 1));
        return lerp(tz, north, south);
    }

    public static double ease(double t) {
        return t * t * (3 - 2 * t);
    }

    public static double lerp(double t, double from, double to) {
        return from + t * (to - from);
    }
}
