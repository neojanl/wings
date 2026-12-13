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
		return both(m);
	}

	/** Armlijn van de vleugel (van de schouder naar buiten en omhoog). */
	private static float[] arm(float t) {
		return new float[] {0.04f + 1.30f * t, 0.10f + 0.42f * (float) Math.sin(t * Math.PI * 0.8)};
	}

	/** Spiegelt alle vlakken in de dikte, zodat beide kanten van de vleugel dezelfde details hebben. */
	private static WingMesh both(WingMesh m) {
		float zmin = 1e9f, zmax = -1e9f;
		for (WingMesh.Quad q : m.quads) {
			for (int i = 0; i < 4; i++) {
				zmin = Math.min(zmin, q.p[i * 3 + 2]);
				zmax = Math.max(zmax, q.p[i * 3 + 2]);
			}
		}
		float zc = zmin + zmax;
		java.util.List<WingMesh.Quad> copy = new java.util.ArrayList<>(m.quads);
		for (WingMesh.Quad q : copy) {
			WingMesh.Quad n = new WingMesh.Quad();
			n.part = q.part;
			for (int i = 0; i < 4; i++) {
				n.p[i * 3] = q.p[i * 3];
				n.p[i * 3 + 1] = q.p[i * 3 + 1];
				n.p[i * 3 + 2] = zc - q.p[i * 3 + 2];
				n.c[i] = q.c[i];
				n.fl[i] = q.fl[i];
			}
			System.arraycopy(q.uv, 0, n.uv, 0, 8);
			m.quads.add(n);
		}
		return m;
	}

	private static float smooth(float a, float b, float x) {
		float t = Math.max(0f, Math.min(1f, (x - a) / (b - a)));
		return t * t * (3f - 2f * t);
	}

	// ---------------------------------------------------------------- vlammen
	static WingMesh flames() {
		WingMesh m = new WingMesh();
		Random rnd = new Random(11);
		int[][] base = {{110, 4, 4}, {225, 40, 6}, {255, 170, 30}};
		int[][] mid = {{200, 30, 6}, {255, 110, 10}, {255, 225, 90}};
		int[][] tip = {{255, 90, 10}, {255, 190, 40}, {255, 255, 210}};
		int[] counts = {7, 7, 6};
		for (int ly = 0; ly < 3; ly++) {
			for (int k = 0; k < counts[ly]; k++) {
				m.currentPart = k % 3;
				float t0 = 0.03f + 0.94f * (k + (ly == 1 ? 0.5f : ly == 2 ? 0.25f : 0f)) / counts[ly];
				float[] a = arm(t0);
				float ang = (float) Math.toRadians(-70 + 52 * t0);
				float L = (0.75f + 0.55f * (float) Math.sin(Math.PI * (0.1f + 0.8f * t0))) * (1f - ly * 0.2f) * (0.9f + rnd.nextFloat() * 0.2f);
				float sway = ((k % 2 == 0) ? 1f : -1f) * (0.04f + rnd.nextFloat() * 0.05f);
				float Wd = (0.25f - ly * 0.05f) * (0.9f + rnd.nextFloat() * 0.2f);
				int n = 22;
				float[][] pts = new float[n][];
				float[] w = new float[n];
				int[] c = new int[n];
				float seed = rnd.nextFloat() * 6f;
				for (int i = 0; i < n; i++) {
					float t = i / (float) (n - 1);
					float px = a[0] + L * t * (float) Math.cos(ang) + sway * (float) Math.sin(t * Math.PI * 1.4);
					float py = a[1] + L * t * (float) Math.sin(ang) + 0.30f * L * smooth(0.5f, 1f, t) * smooth(0.5f, 1f, t);
					pts[i] = new float[] {px, py};
					float body = (float) Math.pow(Math.sin(Math.PI * Math.min(1f, 0.08f + t * 0.92f)), 0.7);
					w[i] = Wd * body * (float) Math.pow(1f - t * 0.92f, 0.45) * (1f + 0.06f * (float) Math.sin(t * 9 + seed));
					float tt = t < 0.5f ? t * 2f : 1f;
					float u = t < 0.5f ? 0f : (t - 0.5f) * 2f;
					int[] c0 = t < 0.5f ? base[ly] : mid[ly];
					int[] c1 = t < 0.5f ? mid[ly] : tip[ly];
					float f = t < 0.5f ? tt : u;
					float flick = 1f;
					int r = (int) Math.min(255, (c0[0] * (1 - f) + c1[0] * f) * flick);
					int g = (int) Math.min(255, (c0[1] * (1 - f) + c1[1] * f) * flick);
					int bl = (int) Math.min(255, (c0[2] * (1 - f) + c1[2] * f) * flick);
					c[i] = WingMesh.rgb(r, g, bl);
				}
				strip(m, pts, w, c, ly * 0.045f + k * 0.0025f);
			}
		}
		return both(m);
	}

	// ---------------------------------------------------------------- machine
	static WingMesh mech() {
		WingMesh m = new WingMesh();
		int navy = rgb(18, 26, 62), blue = rgb(40, 84, 150), teal = rgb(40, 150, 170), steel = rgb(104, 118, 150), light = rgb(205, 216, 236), cyan = rgb(60, 235, 255), pink = rgb(255, 70, 225), gold = rgb(255, 190, 60);
		int n = 8;
		for (int k = 0; k < n; k++) {
			m.currentPart = k * 3 / n;
			float t0 = 0.05f + 0.9f * k / (n - 1);
			float[] a = arm(t0);
			float ang = (float) Math.toRadians(-84 + 46 * t0);
			float L = 0.6f + 0.5f * (float) Math.sin(Math.PI * (0.1f + 0.8f * t0));
			float W = 0.22f;
			float ca = (float) Math.cos(ang), sa = (float) Math.sin(ang);
			float[] ts = {0f, 0.35f, 0.7f, 0.9f, 1f};
			float[][] pts = new float[5][];
			float[] w = {W, W, W * 0.95f, W * 0.7f, W * 0.04f};
			int[] c = new int[5];
			int top = (k % 2 == 0) ? blue : teal;
			for (int i = 0; i < 5; i++) {
				pts[i] = new float[] {a[0] + ca * L * ts[i], a[1] + sa * L * ts[i]};
				c[i] = WingMesh.mix(navy, top, ts[i] * 0.9f);
			}
			float z = k * 0.012f;
			strip(m, pts, w, c, z);
			// dwarsnaden tussen de plaatdelen
			for (int i = 1; i <= 3; i++) {
				float px = pts[i][0], py = pts[i][1];
				float hw = w[i] * 0.5f;
				float[][] seam = {{px - sa * hw, py + ca * hw}, {px + sa * hw, py - ca * hw}};
				strip(m, seam, new float[] {0.018f, 0.018f}, new int[] {light, light}, z + 0.005f);
			}
			// lichtstreep in het midden
			float[][] mid = {pts[0], pts[3]};
			strip(m, mid, new float[] {W * 0.12f, W * 0.12f}, new int[] {cyan, WingMesh.mix(cyan, pink, 0.7f)}, z + 0.007f);
			// gouden rand
			float[][] e1 = new float[4][];
			for (int i = 0; i < 4; i++) {
				e1[i] = new float[] {pts[i][0] - sa * w[i] * 0.5f, pts[i][1] + ca * w[i] * 0.5f};
			}
			strip(m, e1, new float[] {0.025f, 0.025f, 0.025f, 0.025f}, new int[] {gold, gold, gold, gold}, z + 0.009f);
			disc(m, pts[4][0], pts[4][1], 0.04f, pink, z + 0.011f);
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
			sw[i] = 0.12f * (1f - 0.55f * t);
			sc[i] = WingMesh.mix(light, steel, t);
		}
		strip(m, sp, sw, sc, 0.14f);
		for (int i = 1; i < steps; i += 2) {
			disc(m, sp[i][0], sp[i][1], 0.032f, cyan, 0.15f);
		}
		disc(m, 0.05f, 0.1f, 0.16f, navy, 0.16f);
		disc(m, 0.05f, 0.1f, 0.12f, steel, 0.165f);
		disc(m, 0.05f, 0.1f, 0.085f, cyan, 0.17f);
		disc(m, 0.05f, 0.1f, 0.04f, rgb(255, 255, 255), 0.18f);
		return both(m);
	}

	private SmoothWings() { }
}
