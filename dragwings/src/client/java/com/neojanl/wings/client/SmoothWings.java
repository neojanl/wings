package com.neojanl.wings.client;

import java.util.Random;

/** Gladde (niet-pixel) vleugels: bliksem, vlammen en een mechanische vleugel. */
final class SmoothWings {
	private static int rgb(int r, int g, int b) {
		return WingMesh.rgb(r, g, b);
	}

	/** Lint langs een pad met per punt breedte en kleur. */
	private static void strip(WingMesh m, float[][] pts, float[] w, int[] col, float z) {
		int n = pts.length;
		float[][] l = new float[n][];
		float[][] r = new float[n][];
		for (int i = 0; i < n; i++) {
			float dx, dy;
			if (i == 0) {
				dx = pts[1][0] - pts[0][0];
				dy = pts[1][1] - pts[0][1];
			} else if (i == n - 1) {
				dx = pts[i][0] - pts[i - 1][0];
				dy = pts[i][1] - pts[i - 1][1];
			} else {
				dx = pts[i + 1][0] - pts[i - 1][0];
				dy = pts[i + 1][1] - pts[i - 1][1];
			}
			float len = (float) Math.sqrt(dx * dx + dy * dy);
			if (len < 1e-6f) {
				len = 1f;
			}
			float nx = -dy / len, ny = dx / len;
			l[i] = new float[] {pts[i][0] + nx * w[i] / 2f, pts[i][1] + ny * w[i] / 2f, z};
			r[i] = new float[] {pts[i][0] - nx * w[i] / 2f, pts[i][1] - ny * w[i] / 2f, z};
		}
		for (int i = 0; i < n - 1; i++) {
			m.quad(l[i], l[i + 1], r[i + 1], r[i], col[i], col[i + 1], col[i + 1], col[i], 0f, 0f, 1f, 1f);
		}
	}

	private static void disc(WingMesh m, float cx, float cy, float rad, int col, float z) {
		int sides = 8;
		for (int i = 0; i < sides; i += 2) {
			float[] c = {cx, cy, z};
			float a0 = (float) (i * 2 * Math.PI / sides), a1 = (float) ((i + 1) * 2 * Math.PI / sides), a2 = (float) ((i + 2) * 2 * Math.PI / sides);
			m.quad(c, new float[] {cx + (float) Math.cos(a0) * rad, cy + (float) Math.sin(a0) * rad, z},
					new float[] {cx + (float) Math.cos(a1) * rad, cy + (float) Math.sin(a1) * rad, z},
					new float[] {cx + (float) Math.cos(a2) * rad, cy + (float) Math.sin(a2) * rad, z}, col, col, col, col, 0f, 0f, 1f, 1f);
		}
	}

	private static float[] fill(int n, float v) {
		float[] a = new float[n];
		java.util.Arrays.fill(a, v);
		return a;
	}

	// ---------------------------------------------------------------- bliksem
	private static void bolt(WingMesh m, float x, float y, float ang, int segs, float segLen, float w0, Random rnd, int depth, float zBase) {
		float[][] pts = new float[segs + 1][];
		pts[0] = new float[] {x, y};
		float a = ang;
		for (int s = 1; s <= segs; s++) {
			a = ang + (s % 2 == 0 ? 1 : -1) * (0.35f + rnd.nextFloat() * 0.5f);
			float len = segLen * (0.7f + rnd.nextFloat() * 0.6f);
			x += (float) Math.cos(a) * len;
			y += (float) Math.sin(a) * len;
			pts[s] = new float[] {x, y};
		}
		int n = pts.length;
		float[] w = new float[n];
		for (int i = 0; i < n; i++) {
			w[i] = w0 * (1f - 0.75f * i / (float) (n - 1));
		}
		int outer = rgb(70, 110, 255), mid = rgb(150, 205, 255), core = rgb(255, 255, 255);
		int[] co = new int[n], cm = new int[n], cc = new int[n];
		for (int i = 0; i < n; i++) {
			co[i] = outer;
			cm[i] = mid;
			cc[i] = core;
		}
		float[] wm = new float[n], wc = new float[n];
		for (int i = 0; i < n; i++) {
			wm[i] = w[i] * 0.6f;
			wc[i] = w[i] * 0.25f;
		}
		strip(m, pts, w, co, zBase);
		strip(m, pts, wm, cm, zBase + 0.012f);
		strip(m, pts, wc, cc, zBase + 0.024f);
		for (int i = 1; i < n - 1; i++) {
			disc(m, pts[i][0], pts[i][1], w[i] / 2f, outer, zBase);
			disc(m, pts[i][0], pts[i][1], w[i] * 0.3f, mid, zBase + 0.012f);
			disc(m, pts[i][0], pts[i][1], w[i] * 0.125f, core, zBase + 0.024f);
		}
		if (depth > 0) {
			int fork = Math.max(1, segs / 2);
			bolt(m, pts[fork][0], pts[fork][1], a + (rnd.nextBoolean() ? 0.8f : -0.8f), Math.max(2, segs - 2), segLen * 0.8f, w0 * 0.6f, rnd, depth - 1, zBase + 0.03f);
		}
	}

	static WingMesh lightning() {
		WingMesh m = new WingMesh();
		Random rnd = new Random(7);
		float[] angs = {0.75f, 0.35f, 0.0f, -0.4f, -0.8f};
		for (int k = 0; k < angs.length; k++) {
			m.currentPart = k % 3;
			bolt(m, 0.02f, 0.02f, angs[k], 6, 0.26f, 0.13f, rnd, 1, k * 0.02f);
		}
		return m;
	}

	// ---------------------------------------------------------------- vlammen
	static WingMesh flames() {
		WingMesh m = new WingMesh();
		Random rnd = new Random(3);
		int layers = 3;
		int[][] base = {{150, 10, 10}, {255, 90, 10}, {255, 215, 60}};
		int[][] tip = {{255, 60, 10}, {255, 190, 40}, {255, 255, 200}};
		for (int ly = 0; ly < layers; ly++) {
			int count = 9 - ly * 2;
			for (int k = 0; k < count; k++) {
				m.currentPart = k % 3;
				float t0 = (k + 0.5f) / count;
				float a0 = (float) Math.toRadians(80 - 150 * t0);
				float L = (0.75f + 0.75f * (float) Math.sin(Math.PI * Math.min(1f, t0 * 0.9f + 0.1f))) * (1f - ly * 0.28f) * (0.85f + rnd.nextFloat() * 0.3f);
				float sway = (rnd.nextFloat() - 0.5f) * 0.5f + 0.15f;
				int n = 14;
				float[][] pts = new float[n][];
				float[] w = new float[n];
				int[] c = new int[n];
				float Wd = 0.17f * (1f - ly * 0.3f);
				float seed = rnd.nextFloat() * 6f;
				for (int i = 0; i < n; i++) {
					float t = i / (float) (n - 1);
					// vlam buigt omhoog
					float px = 0.02f + L * t * (float) Math.cos(a0) - sway * (float) Math.sin(a0) * (float) Math.sin(t * Math.PI) * 0.5f;
					float py = 0.02f + L * t * (float) Math.sin(a0) + sway * (float) Math.cos(a0) * (float) Math.sin(t * Math.PI) * 0.5f + 0.35f * t * t * L;
					pts[i] = new float[] {px, py};
					float taper = (float) Math.pow(1f - t, 0.7) * Math.min(1f, 0.35f + t * 5f);
					w[i] = Wd * taper * (1f + 0.25f * (float) Math.sin(t * 13 + seed));
					c[i] = WingMesh.rgb((int) (base[ly][0] * (1 - t) + tip[ly][0] * t), (int) (base[ly][1] * (1 - t) + tip[ly][1] * t), (int) (base[ly][2] * (1 - t) + tip[ly][2] * t));
				}
				strip(m, pts, w, c, ly * 0.04f + k * 0.002f);
			}
		}
		return m;
	}

	// ---------------------------------------------------------------- machine
	static WingMesh mech() {
		WingMesh m = new WingMesh();
		int dark = rgb(34, 40, 56), steel = rgb(120, 130, 156), light = rgb(196, 206, 228), cyan = rgb(60, 235, 255), pink = rgb(255, 70, 225);
		float[] ang = {0.55f, 0.3f, 0.05f, -0.2f, -0.45f, -0.7f};
		float[] len = {1.25f, 1.45f, 1.55f, 1.4f, 1.2f, 0.95f};
		for (int k = 0; k < ang.length; k++) {
			m.currentPart = Math.min(2, k / 2);
			float ca = (float) Math.cos(ang[k]), sa = (float) Math.sin(ang[k]);
			float[][] pts = new float[5][];
			float[] w = {0.26f, 0.34f, 0.34f, 0.24f, 0.03f};
			float[] ts = {0.0f, 0.3f, 0.6f, 0.9f, 1.0f};
			int[] c = new int[5];
			int[] ce = new int[5];
			for (int i = 0; i < 5; i++) {
				pts[i] = new float[] {0.05f + ca * len[k] * ts[i], 0.02f + sa * len[k] * ts[i]};
				c[i] = WingMesh.mix(dark, steel, ts[i]);
				ce[i] = WingMesh.mix(cyan, pink, ts[i]);
			}
			strip(m, pts, w, c, k * 0.02f);
			float[] we = new float[5];
			float[][] pe = new float[5][];
			for (int i = 0; i < 5; i++) {
				we[i] = 0.025f;
				pe[i] = new float[] {pts[i][0] - sa * w[i] * 0.45f, pts[i][1] + ca * w[i] * 0.45f};
			}
			strip(m, pe, we, ce, k * 0.02f + 0.012f);
			float[] wm = new float[5];
			float[][] pm = new float[5][];
			int[] cl = new int[5];
			for (int i = 0; i < 5; i++) {
				wm[i] = w[i] * 0.22f;
				pm[i] = pts[i];
				cl[i] = WingMesh.mix(steel, light, ts[i]);
			}
			strip(m, pm, wm, cl, k * 0.02f + 0.006f);
			disc(m, pts[4][0], pts[4][1], 0.04f, pink, k * 0.02f + 0.014f);
		}
		m.currentPart = 0;
		disc(m, 0.04f, 0.02f, 0.14f, dark, 0.1f);
		disc(m, 0.04f, 0.02f, 0.08f, cyan, 0.112f);
		disc(m, 0.04f, 0.02f, 0.035f, rgb(255, 255, 255), 0.124f);
		return m;
	}

	private SmoothWings() { }
}
