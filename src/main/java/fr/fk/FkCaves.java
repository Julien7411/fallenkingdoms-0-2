package fr.fk;

import java.util.ArrayList;
import java.util.List;

/**
 * Réseau de grottes façon FK : tunnels reliant toutes les bases et l'arène, grandes cavernes sous chaque base,
 * 8 rampes d'entrée depuis la surface et petites poches naturelles. Fonction deterministe (aucun état).
 */
public final class FkCaves {
    private static final double TUNNEL_Y = 34;

    private static final class Seg {
        final double x1, y1, z1, x2, y2, z2, r;
        final double minX, maxX, minY, maxY, minZ, maxZ;

        Seg(double x1, double y1, double z1, double x2, double y2, double z2, double r) {
            this.x1 = x1; this.y1 = y1; this.z1 = z1;
            this.x2 = x2; this.y2 = y2; this.z2 = z2;
            this.r = r;
            double pad = r + 2.5;
            this.minX = Math.min(x1, x2) - pad;
            this.maxX = Math.max(x1, x2) + pad;
            this.minY = Math.min(y1, y2) - pad;
            this.maxY = Math.max(y1, y2) + pad;
            this.minZ = Math.min(z1, z2) - pad;
            this.maxZ = Math.max(z1, z2) + pad;
        }
    }

    private static final class Blob {
        final double x, y, z, rx, ry, rz;

        Blob(double x, double y, double z, double rx, double ry, double rz) {
            this.x = x; this.y = y; this.z = z;
            this.rx = rx; this.ry = ry; this.rz = rz;
        }
    }

    private static final List<Seg> SEGS = new ArrayList<>();
    private static final List<Blob> BLOBS = new ArrayList<>();
    private static final List<int[]> ENTRANCES = new ArrayList<>();

    static {
        int[][] n = FkTerrain.SITES; // 0..3 : bases, 4 : arène
        for (int i = 0; i < 4; i++) {
            int[] a = n[i];
            int[] b = n[(i + 1) % 4];
            addTunnel(a[0], a[1], n[4][0], n[4][1], 3.2); // base -> arène
            addTunnel(a[0], a[1], b[0], b[1], 3.0);       // anneau entre bases voisines
        }
        for (int i = 0; i < 4; i++) BLOBS.add(new Blob(n[i][0], 36, n[i][1], 12, 7, 12));
        BLOBS.add(new Blob(0, 36, 0, 15, 8, 15));
    }

    private FkCaves() { }

    private static void addTunnel(double x1, double z1, double x2, double z2, double r) {
        SEGS.add(new Seg(x1, TUNNEL_Y, z1, x2, TUNNEL_Y, z2, r));
        double mx = (x1 + x2) / 2;
        double mz = (z1 + z2) / 2;
        double len = Math.hypot(x2 - x1, z2 - z1);
        double dx = (x2 - x1) / len;
        double dz = (z2 - z1) / len;
        double px = -dz;
        double pz = dx;
        double c1x = mx + 40 * (px + dx);
        double c1z = mz + 40 * (pz + dz);
        double c2x = mx + 40 * (-px + dx);
        double c2z = mz + 40 * (-pz + dz);
        int h1 = FkTerrain.height((int) Math.round(c1x), (int) Math.round(c1z));
        int h2 = FkTerrain.height((int) Math.round(c2x), (int) Math.round(c2z));
        double cx = h1 >= h2 ? c1x : c2x;
        double cz = h1 >= h2 ? c1z : c2z;
        int h = Math.max(h1, h2);
        SEGS.add(new Seg(cx, h + 1, cz, mx, TUNNEL_Y, mz, 3.0));
        ENTRANCES.add(new int[]{(int) Math.round(cx), (int) Math.round(cz)});
    }

    /** Coordonnées (x, z) des 8 entrées en surface. */
    public static List<int[]> entrances() {
        return ENTRANCES;
    }

    private static double rnd3(int x, int y, int z) {
        long h = x * 374761393L + y * 668265263L + z * 2147483647L + 1442695040888963407L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        h = h ^ (h >>> 16);
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }

    private static double sm(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static double noise3(double x, double y, double z) {
        int xi = (int) Math.floor(x);
        int yi = (int) Math.floor(y);
        int zi = (int) Math.floor(z);
        double fx = sm(x - xi);
        double fy = sm(y - yi);
        double fz = sm(z - zi);
        double c000 = rnd3(xi, yi, zi);
        double c100 = rnd3(xi + 1, yi, zi);
        double c010 = rnd3(xi, yi + 1, zi);
        double c110 = rnd3(xi + 1, yi + 1, zi);
        double c001 = rnd3(xi, yi, zi + 1);
        double c101 = rnd3(xi + 1, yi, zi + 1);
        double c011 = rnd3(xi, yi + 1, zi + 1);
        double c111 = rnd3(xi + 1, yi + 1, zi + 1);
        double a = lerp(lerp(c000, c100, fx), lerp(c010, c110, fx), fy);
        double b = lerp(lerp(c001, c101, fx), lerp(c011, c111, fx), fy);
        return lerp(a, b, fz);
    }

    private static double dist2(Seg s, double px, double py, double pz) {
        double vx = s.x2 - s.x1;
        double vy = s.y2 - s.y1;
        double vz = s.z2 - s.z1;
        double wx = px - s.x1;
        double wy = py - s.y1;
        double wz = pz - s.z1;
        double c2 = vx * vx + vy * vy + vz * vz;
        double t = c2 <= 0 ? 0 : Math.max(0, Math.min(1, (vx * wx + vy * wy + vz * wz) / c2));
        double dx = px - (s.x1 + t * vx);
        double dy = py - (s.y1 + t * vy);
        double dz = pz - (s.z1 + t * vz);
        return dx * dx + dy * dy + dz * dz;
    }

    public static boolean isCave(int x, int y, int z) {
        if (y < 6) return false;
        // petites poches naturelles (sous la surface la plus basse, donc jamais de trou en surface)
        if (y >= 8 && y <= 36 && noise3(x / 18.0, y / 11.0, z / 18.0) > 0.80) return true;
        for (Seg s : SEGS) {
            if (x < s.minX || x > s.maxX || y < s.minY || y > s.maxY || z < s.minZ || z > s.maxZ) continue;
            double r = s.r + (noise3(x / 9.0 + 50, y / 9.0, z / 9.0 + 50) - 0.5) * 2.4;
            if (dist2(s, x, y, z) <= r * r) return true;
        }
        for (Blob b : BLOBS) {
            double dx = (x - b.x) / b.rx;
            double dy = (y - b.y) / b.ry;
            double dz = (z - b.z) / b.rz;
            double w = (noise3(x / 7.0, y / 7.0, z / 7.0) - 0.5) * 0.35;
            if (dx * dx + dy * dy + dz * dz <= 1 + w) return true;
        }
        return false;
    }
}
