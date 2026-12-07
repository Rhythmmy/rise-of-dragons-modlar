package com.riseofdragons.client;

import org.joml.Matrix4f;

/**
 * Dort koseden dort koseye perspektif donusumu (homografi).
 * Yan paneller ve kapaklar bununla gercek 3B gibi egilir; ekran kartindaki w bolmesi perspektifi verir.
 */
public final class Persp {
    /** h00 h01 h02 h10 h11 h12 h20 h21 (h22 = 1). */
    public final float[] h;

    private Persp(float[] h) {
        this.h = h;
    }

    /** src ve dst: x0,y0, x1,y1, x2,y2, x3,y3 (ayni sirada dort kose). */
    public static Persp of(float[] src, float[] dst) {
        double[][] a = new double[8][9];
        for (int i = 0; i < 4; i++) {
            double x = src[i * 2];
            double y = src[i * 2 + 1];
            double u = dst[i * 2];
            double v = dst[i * 2 + 1];
            a[i * 2] = new double[]{x, y, 1, 0, 0, 0, -u * x, -u * y, u};
            a[i * 2 + 1] = new double[]{0, 0, 0, x, y, 1, -v * x, -v * y, v};
        }
        for (int c = 0; c < 8; c++) {
            int p = c;
            for (int r = c + 1; r < 8; r++) {
                if (Math.abs(a[r][c]) > Math.abs(a[p][c])) {
                    p = r;
                }
            }
            double[] t = a[c];
            a[c] = a[p];
            a[p] = t;
            double d = a[c][c];
            if (Math.abs(d) < 1e-12) {
                return null;
            }
            for (int k = c; k < 9; k++) {
                a[c][k] /= d;
            }
            for (int r = 0; r < 8; r++) {
                if (r != c && a[r][c] != 0) {
                    double f = a[r][c];
                    for (int k = c; k < 9; k++) {
                        a[r][k] -= f * a[c][k];
                    }
                }
            }
        }
        float[] h = new float[8];
        for (int i = 0; i < 8; i++) {
            h[i] = (float) a[i][8];
        }
        return new Persp(h);
    }

    /** Model-gorunum matrisine carpilacak 4x4 hali (z oldugu gibi kalir). */
    public Matrix4f matrix() {
        // JOML sutun sirasi: m00 m01 m02 m03 = birinci sutun
        return new Matrix4f(
                h[0], h[3], 0, h[6],
                h[1], h[4], 0, h[7],
                0, 0, 1, 0,
                h[2], h[5], 0, 1);
    }

    /** Ileri donusum. */
    public float[] apply(float x, float y) {
        float w = h[6] * x + h[7] * y + 1;
        return new float[]{(h[0] * x + h[1] * y + h[2]) / w, (h[3] * x + h[4] * y + h[5]) / w};
    }

    /** Ters donusum (fare konumunu panel duzlemine geri tasir). */
    public float[] invert(float u, float v) {
        double a = h[0];
        double b = h[1];
        double c = h[2];
        double d = h[3];
        double e = h[4];
        double f = h[5];
        double g = h[6];
        double hh = h[7];
        double i = 1;
        double A = e * i - f * hh;
        double B = c * hh - b * i;
        double C = b * f - c * e;
        double D = f * g - d * i;
        double E = a * i - c * g;
        double F = c * d - a * f;
        double G = d * hh - e * g;
        double H = b * g - a * hh;
        double I = a * e - b * d;
        double w = G * u + H * v + I;
        if (Math.abs(w) < 1e-9) {
            return new float[]{Float.NaN, Float.NaN};
        }
        return new float[]{(float) ((A * u + B * v + C) / w), (float) ((D * u + E * v + F) / w)};
    }
}
