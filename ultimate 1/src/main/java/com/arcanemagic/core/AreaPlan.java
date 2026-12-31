package com.arcanemagic.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Geometria da destruição: quais colunas quebrar, em que ordem e até que profundidade. */
public final class AreaPlan {
    /** floorOffset = quantos blocos abaixo da superfície do centro; fullDepth = até o fundo do mundo. */
    public record Column(int x, int z, boolean fullDepth, int depth, double distance) {}

    private AreaPlan() {}

    /**
     * @param wholeChunk  inclui as 256 colunas do chunk que contém (cx, cz)
     * @param chunkDepth  profundidade no chunk; 0 = até o fundo do mundo
     * @param radius      raio da cratera em tigela (0 = sem cratera)
     * @param craterDepth profundidade máxima da cratera
     */
    public static List<Column> build(int cx, int cz, boolean wholeChunk, int chunkDepth, int radius, int craterDepth) {
        List<Column> out = new ArrayList<>();
        int minCX = (cx >> 4) << 4, minCZ = (cz >> 4) << 4;
        int lowX = cx - radius, highX = cx + radius, lowZ = cz - radius, highZ = cz + radius;
        if (wholeChunk) {
            lowX = Math.min(lowX, minCX); highX = Math.max(highX, minCX + 15);
            lowZ = Math.min(lowZ, minCZ); highZ = Math.max(highZ, minCZ + 15);
        }
        for (int x = lowX; x <= highX; x++) {
            for (int z = lowZ; z <= highZ; z++) {
                double d = Math.hypot(x - cx, z - cz);
                boolean inChunk = wholeChunk && x >= minCX && x < minCX + 16 && z >= minCZ && z < minCZ + 16;
                int bowl = craterDepthAt(d, radius, craterDepth);
                if (inChunk) out.add(new Column(x, z, chunkDepth <= 0, Math.max(chunkDepth, bowl), d));
                else if (bowl > 0) out.add(new Column(x, z, false, bowl, d));
            }
        }
        out.sort(Comparator.comparingDouble(Column::distance)); // destrói do centro para fora, como uma onda
        return out;
    }

    /** Perfil parabólico, com borda levemente irregular e determinística. */
    public static int craterDepthAt(double distance, int radius, int maxDepth) {
        if (radius <= 0 || distance > radius) return 0;
        double t = distance / radius;
        return Math.max(1, (int) Math.round(maxDepth * (1 - t * t)));
    }
}
