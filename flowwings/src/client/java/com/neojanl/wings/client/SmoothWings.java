package com.neojanl.wings.client;

import java.util.Random;

/** Gladde (niet-pixel) vleugels: bliksem, vlammen en een mechanische vleugel. */
final class SmoothWings {
	private static int rgb(int r, int g, int b) {
		return WingMesh.rgb(r, g, b);
	}

	/** Lint langs een pad met per punt breedte en kleur. */
	private static void strip(WingMesh m, float[][] pts, float[] w, int[] col, float z) {
		strip(m, pts, w, col, z, null);
	}

	private static void strip(WingMesh m, float[][] pts, float[] w, int[] col, float z, float[] flow) {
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
			if (flow != null) {
				WingMesh.Quad q = m.quads.get(m.quads.size() - 1);
				q.fl[0] = flow[i];
				q.fl[1] = flow[i + 1];
				q.fl[2] = flow[i + 1];
				q.fl[3] = flow[i];
			}
		}
	}

	private static void disc(WingMesh m, float cx, float cy, float rad, int col, float z) {
		disc(m, cx, cy, rad, col, z, 0f);
	}

	private static void disc(WingMesh m, float cx, float cy, float rad, int col, float z, float flow) {
		int sides = 8;
		for (int i = 0; i < sides; i += 2) {
			float[] c = {cx, cy, z};
			float a0 = (float) (i * 2 * Math.PI / sides), a1 = (float) ((i + 1) * 2 * Math.PI / sides), a2 = (float) ((i + 2) * 2 * Math.PI / sides);
			m.quad(c, new float[] {cx + (float) Math.cos(a0) * rad, cy + (float) Math.sin(a0) * rad, z},
					new float[] {cx + (float) Math.cos(a1) * rad, cy + (float) Math.sin(a1) * rad, z},
					new float[] {cx + (float) Math.cos(a2) * rad, cy + (float) Math.sin(a2) * rad, z}, col, col, col, col, 0f, 0f, 1f, 1f);
			WingMesh.Quad q = m.quads.get(m.quads.size() - 1);
			java.util.Arrays.fill(q.fl, flow);
		}
	}

	private static float[] fill(int n, float v) {
		float[] a = new float[n];
		java.util.Arrays.fill(a, v);
		return a;
	}

	// ---------------------------------------------------------------- bliksem
	private static void bolt(WingMesh m, float x, float y, float ang, int segs, float segLen, float w0, Random rnd, int depth, float zBase, float fOff) {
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
		float[] fl = new float[n];
		float acc = fOff;
		fl[0] = acc;
		for (int i = 1; i < n; i++) {
			acc += (float) Math.hypot(pts[i][0] - pts[i - 1][0], pts[i][1] - pts[i - 1][1]);
			fl[i] = acc;
		}
		strip(m, pts, w, co, zBase, fl);
		strip(m, pts, wm, cm, zBase + 0.012f, fl);
		strip(m, pts, wc, cc, zBase + 0.024f, fl);
		for (int i = 1; i < n - 1; i++) {
			disc(m, pts[i][0], pts[i][1], w[i] / 2f, outer, zBase, fl[i]);
			disc(m, pts[i][0], pts[i][1], w[i] * 0.3f, mid, zBase + 0.012f, fl[i]);
			disc(m, pts[i][0], pts[i][1], w[i] * 0.125f, core, zBase + 0.024f, fl[i]);
		}
		if (depth > 0) {
			int fork = Math.max(1, segs / 2);
			bolt(m, pts[fork][0], pts[fork][1], a + (rnd.nextBoolean() ? 0.8f : -0.8f), Math.max(2, segs - 2), segLen * 0.8f, w0 * 0.6f, rnd, depth - 1, zBase + 0.03f, fl[fork]);
		}
	}

	static WingMesh lightning() {
		WingMesh m = new WingMesh();
		Random rnd = new Random(7);
		float[] angs = {0.75f, 0.35f, 0.0f, -0.4f, -0.8f};
		for (int k = 0; k < angs.length; k++) {
			m.currentPart = k % 3;
			bolt(m, 0.02f, 0.02f, angs[k], 6, 0.26f, 0.13f, rnd, 1, k * 0.02f, k * 0.45f);
		}
		return m;
	}

	/** Armlijn van de vleugel (van de schouder naar buiten en omhoog). */
	private static float[] arm(float t) {
		return new float[] {0.04f + 1.30f * t, 0.10f + 0.42f * (float) Math.sin(t * Math.PI * 0.8)};
	}

	// ---------------------------------------------------------------- vlammen
	static WingMesh flames() {
		WingMesh m = new WingMesh();
		Random rnd = new Random(5);
		int[][] base = {{120, 6, 6}, {235, 60, 8}, {255, 190, 40}};
		int[][] tip = {{255, 70, 10}, {255, 170, 30}, {255, 250, 190}};
		int[] counts = {7, 7, 6};
		for (int ly = 0; ly < 3; ly++) {
			for (int k = 0; k < counts[ly]; k++) {
				m.currentPart = k % 3;
				float t0 = 0.04f + 0.92f * (k + (ly == 2 ? 0.5f : 0f)) / counts[ly];
				float[] a = arm(t0);
				// veren wijzen schuin omlaag, naar buiten steeds meer zijwaarts
				float ang = (float) Math.toRadians(-66 + 48 * t0);
				float L = (0.7f + 0.6f * (float) Math.sin(Math.PI * (0.1f + 0.8f * t0))) * (1f - ly * 0.22f) * (0.9f + rnd.nextFloat() * 0.2f);
				float sway = 0.07f + rnd.nextFloat() * 0.04f;
				int n = 12;
				float[][] pts = new float[n][];
				float[] w = new float[n];
				int[] c = new int[n];
				float Wd = 0.30f * (1f - ly * 0.3f);
				float seed = rnd.nextFloat() * 6f;
				for (int i = 0; i < n; i++) {
					float t = i / (float) (n - 1);
					float px = a[0] + L * t * (float) Math.cos(ang) + sway * (float) Math.sin(t * Math.PI * 1.5);
					float py = a[1] + L * t * (float) Math.sin(ang) + 0.12f * t * t;
					pts[i] = new float[] {px, py};
					float taper = (float) Math.pow(1f - t, 0.55) * Math.min(1f, 0.5f + t * 4f);
					w[i] = Wd * taper * (1f + 0.22f * (float) Math.sin(t * 11 + seed));
					c[i] = WingMesh.rgb((int) (base[ly][0] * (1 - t) + tip[ly][0] * t), (int) (base[ly][1] * (1 - t) + tip[ly][1] * t), (int) (base[ly][2] * (1 - t) + tip[ly][2] * t));
				}
				strip(m, pts, w, c, ly * 0.04f + k * 0.002f);
			}
		}
		// vlammetjes boven op de arm
		for (int k = 0; k < 5; k++) {
			m.currentPart = k % 3;
			float t0 = 0.1f + 0.8f * k / 5f;
			float[] a = arm(t0);
			float ang = (float) Math.toRadians(70 - 40 * t0);
			float L = 0.28f + 0.12f * rnd.nextFloat();
			int n = 8;
			float[][] pts = new float[n][];
			float[] w = new float[n];
			int[] c = new int[n];
			for (int i = 0; i < n; i++) {
				float t = i / (float) (n - 1);
				pts[i] = new float[] {a[0] + L * t * (float) Math.cos(ang) + 0.05f * (float) Math.sin(t * 5), a[1] + L * t * (float) Math.sin(ang)};
				w[i] = 0.09f * (float) Math.pow(1f - t, 0.6) * Math.min(1f, 0.5f + t * 4f);
				c[i] = WingMesh.mix(rgb(255, 120, 20), rgb(255, 240, 160), t);
			}
			strip(m, pts, w, c, 0.14f + k * 0.002f);
		}
		return m;
	}

	// ---------------------------------------------------------------- machine
	static WingMesh mech() {
		WingMesh m = new WingMesh();
		int dark = rgb(30, 36, 50), steel = rgb(104, 114, 140), light = rgb(190, 200, 224), cyan = rgb(60, 235, 255), pink = rgb(255, 70, 225);
		int n = 8;
		for (int k = 0; k < n; k++) {
			m.currentPart = k * 3 / n;
			float t0 = 0.05f + 0.9f * k / (n - 1);
			float[] a = arm(t0);
			float ang = (float) Math.toRadians(-84 + 46 * t0);
			float L = 0.55f + 0.5f * (float) Math.sin(Math.PI * (0.1f + 0.8f * t0));
			float W = 0.21f;
			float ca = (float) Math.cos(ang), sa = (float) Math.sin(ang);
			float[] bx = {a[0], a[0] + ca * L * 0.8f, a[0] + ca * L};
			float[] by = {a[1], a[1] + sa * L * 0.8f, a[1] + sa * L};
			float[][] pts = {{bx[0], by[0]}, {bx[1], by[1]}, {bx[2], by[2]}};
			float[] w = {W, W, W * 0.05f};
			int[] c = {WingMesh.mix(dark, steel, 0.2f), WingMesh.mix(dark, steel, 0.8f), steel};
			strip(m, pts, w, c, k * 0.012f);
			// lichtstreep in het midden
			float[][] mid = {{bx[0], by[0]}, {bx[1], by[1]}};
			strip(m, mid, new float[] {W * 0.14f, W * 0.14f}, new int[] {cyan, WingMesh.mix(cyan, pink, 0.6f)}, k * 0.012f + 0.006f);
			// lichte rand
			float[][] edge = {{bx[0] - sa * W * 0.46f, by[0] + ca * W * 0.46f}, {bx[1] - sa * W * 0.46f, by[1] + ca * W * 0.46f}};
			strip(m, edge, new float[] {W * 0.1f, W * 0.1f}, new int[] {light, light}, k * 0.012f + 0.008f);
			disc(m, bx[2], by[2], 0.035f, pink, k * 0.012f + 0.01f);
		}
		// hoofdbalk langs de arm
		m.currentPart = 0;
		int steps = 10;
		float[][] sp = new float[steps][];
		float[] sw = new float[steps];
		int[] sc = new int[steps];
		for (int i = 0; i < steps; i++) {
			float t = i / (float) (steps - 1);
			sp[i] = arm(0.02f + 0.96f * t);
			sw[i] = 0.11f * (1f - 0.6f * t);
			sc[i] = WingMesh.mix(light, steel, t);
		}
		strip(m, sp, sw, sc, 0.14f);
		for (int i = 1; i < steps; i += 2) {
			disc(m, sp[i][0], sp[i][1], 0.03f, cyan, 0.15f);
		}
		disc(m, 0.05f, 0.1f, 0.15f, dark, 0.16f);
		disc(m, 0.05f, 0.1f, 0.09f, cyan, 0.17f);
		disc(m, 0.05f, 0.1f, 0.04f, rgb(255, 255, 255), 0.18f);
		return m;
	}

	private SmoothWings() { }
}
