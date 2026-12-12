package com.neojanl.wings.client;

import static com.neojanl.wings.client.WingMesh.mix;
import static com.neojanl.wings.client.WingMesh.rgb;

/**
 * Pixel-art vleugels: een rasterplaatje wordt per pixel een klein blokje (voxel).
 * Zo krijg je echt 3D vleugels met de blokkerige pixel-look van Minecraft.
 */
public final class PixelWings {
	static final int W = 50;
	static final int H = 48;
	static final int SHOULDER_Y = 16;
	static final float PS = 0.04f;
	static final float TH = 0.03f;

	/** Het rasterplaatje. 0 = leeg. */
	static final class Grid {
		final int[] c = new int[W * H];
		final int[] layer = new int[W * H];
		final int[] part = new int[W * H];

		boolean in(int x, int y) {
			return x >= 0 && y >= 0 && x < W && y < H;
		}

		boolean filled(int x, int y) {
			return in(x, y) && c[y * W + x] != 0;
		}

		int curPart = 0;
		float ps = PS;
		float th = TH;
		boolean smooth = false;

		void set(int x, int y, int color, int ly) {
			if (in(x, y)) {
				c[y * W + x] = color;
				layer[y * W + x] = ly;
				part[y * W + x] = curPart;
			}
		}
	}

	private static float[] bez(float[][] p, float t) {
		float u = 1 - t;
		float x = u * u * u * p[0][0] + 3 * u * u * t * p[1][0] + 3 * u * t * t * p[2][0] + t * t * t * p[3][0];
		float y = u * u * u * p[0][1] + 3 * u * u * t * p[1][1] + 3 * u * t * t * p[2][1] + t * t * t * p[3][1];
		return new float[] {x, y};
	}

	private static void line(Grid g, float x0, float y0, float x1, float y1, float thick, int color, int ly) {
		float dx = x1 - x0, dy = y1 - y0;
		int steps = (int) (Math.max(Math.abs(dx), Math.abs(dy)) * 3) + 1;
		for (int i = 0; i <= steps; i++) {
			float t = (float) i / steps;
			float cx = x0 + dx * t, cy = y0 + dy * t;
			int r = (int) Math.ceil(thick);
			for (int yy = (int) cy - r; yy <= (int) cy + r; yy++) {
				for (int xx = (int) cx - r; xx <= (int) cx + r; xx++) {
					float ddx = xx + 0.5f - cx, ddy = yy + 0.5f - cy;
					if (ddx * ddx + ddy * ddy <= thick * thick * 0.25f + 0.2f) {
						g.set(xx, yy, color, ly);
					}
				}
			}
		}
	}

	// ---------- veervleugel ----------
	interface ColorFn {
		int color(int row, int idx, float t, float u);
	}

	static final class Spec {
		int rows = 4;
		int perRow = 12;
		float lenScale = 1f;
		float tipPow = 2.6f;
		float hwScale = 1f;
		boolean smooth = true;
		float wave = 0f;
		float sc = 0.72f;
		int arm = rgb(220, 220, 230);
		int outline = rgb(40, 40, 60);
		ColorFn cf;
		java.util.function.Consumer<Grid> decor;
	}

	static float[][] armCurve(float sc) {
		return new float[][] {{1, SHOULDER_Y}, {3, SHOULDER_Y + (4 - SHOULDER_Y) * sc}, {24 * sc, SHOULDER_Y + (0 - SHOULDER_Y) * sc}, {42 * sc, SHOULDER_Y + (10 - SHOULDER_Y) * sc}};
	}

	static void paintFeathers(Grid g, Spec s) {
		float sc = s.sc;
		float[][] bz = armCurve(sc);
		for (int r = 0; r < s.rows; r++) {
			int n = s.perRow - r;
			float rowK = 1f - 0.2f * r;
			for (int i = 0; i < n; i++) {
				float t = (i + 0.5f + (r % 2 == 0 ? 0f : 0.25f)) / n;
				float[] o = bez(bz, Math.min(0.99f, t * 0.97f + 0.01f));
				float phi = (float) Math.toRadians(2 + 82 * Math.pow(t, 0.9));
				float len = (9 + 19 * (float) Math.pow(t, 1.05)) * rowK * s.lenScale * sc * (1.6f - 0.6f * t);
				float hw = Math.max(1.0f, (1.3f + 1.0f * t) * sc * 1.15f) * s.hwScale;
				float dx = (float) Math.sin(phi), dy = (float) Math.cos(phi);
				float px = -dy, py = dx;
				for (int yy = 0; yy < H; yy++) {
					for (int xx = 0; xx < W; xx++) {
						float rx = xx + 0.5f - o[0], ry = yy + 0.5f - o[1];
						float along = rx * dx + ry * dy;
						if (along < -1f || along > len) {
							continue;
						}
						float u = Math.max(0f, along / len);
						float side = rx * px + ry * py - s.wave * (float) Math.sin(along * 0.45f + i * 1.3f + r);
						float w = hw * (float) Math.sqrt(Math.max(0.0, 1.0 - Math.pow(u, s.tipPow)));
						if (Math.abs(side) > Math.max(w, 0.3f)) {
							continue;
						}
						int col = s.cf.color(r, i, t, u);
						if (Math.abs(side) < 0.55f) {
							col = mix(col, rgb(255, 255, 255), 0.22f);
						} else if (Math.abs(side) > w - 0.7f) {
							col = mix(col, s.outline, 0.4f);
						}
						g.set(xx, yy, col, r);
					}
				}
			}
		}
		float[] prev = bez(bz, 0);
		for (int i = 1; i <= 24; i++) {
			float[] cur = bez(bz, i / 24f);
			line(g, prev[0], prev[1], cur[0], cur[1], (3.2f - 1.4f * i / 24f) * 0.8f, mix(s.arm, rgb(255, 255, 255), 0.25f), s.rows);
			prev = cur;
		}
		if (s.decor != null) {
			s.decor.accept(g);
		}
		outline(g, s.outline, 0.5f);
	}

	static WingMesh feathers(int light, int dark, int arm, int rows, int perRow, float lenScale, int accent) {
		Spec s = new Spec();
		s.rows = rows;
		s.perRow = perRow;
		s.lenScale = lenScale;
		s.arm = arm;
		s.outline = dark;
		s.cf = (r, i, t, u) -> {
			int base = mix(light, rgb(255, 255, 255), 0.18f * (rows - 1 - r) / Math.max(1, rows - 1));
			int tip = mix(dark, accent, (float) Math.pow(u, 3) * 0.7f);
			return mix(base, tip, (float) Math.pow(u, 0.8));
		};
		return single(s);
	}

	static Grid newGrid(Spec s) {
		Grid g = new Grid();
		g.ps = PS / s.sc;
		g.th = TH * 1.1f;
		g.smooth = s.smooth;
		return g;
	}

	static WingMesh single(Spec s) {
		Grid g = newGrid(s);
		paintFeathers(g, s);
		return toMesh(g);
	}

	/** Twee vleugels over elkaar heen: een grote achterste (schuin omhoog) en een kleinere voorste (schuin omlaag). */
	static WingMesh pair(Spec back, Spec front, float backTilt, float frontTilt) {
		Grid g1 = newGrid(back);
		paintFeathers(g1, back);
		Grid g2 = newGrid(front);
		paintFeathers(g2, front);
		WingMesh m = new WingMesh();
		addTo(m, g1, 0, 0f);
		addTo(m, g2, 1, 0.12f);
		m.roll = 0f;
		m.partRoll[0] = backTilt;
		m.partRoll[1] = frontTilt;
		m.flapAmp = 0.18f;
		m.rollAmp = 0.30f;
		return m;
	}

	// ---------- versiering ----------
	static void stars(Grid g, int seed, int thr, int color) {
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				if (g.filled(x, y)) {
					int h = ((x * 73856093) ^ (y * 19349663) ^ (seed * 83492791)) & 255;
					if (h < thr) {
						g.c[y * W + x] = color;
					}
				}
			}
		}
	}

	static void armLights(Grid g, float sc, int[] colors, int count) {
		float[][] bz = armCurve(sc);
		for (int i = 0; i < count; i++) {
			float[] p = bez(bz, 0.06f + 0.9f * i / (count - 1));
			int col = colors[i % colors.length];
			g.set((int) p[0], (int) p[1] - 2, col, 9);
			g.set((int) p[0], (int) p[1] - 3, mix(col, rgb(255, 255, 255), 0.5f), 9);
		}
	}

	static void flowers(Grid g, float sc, int petal, int centre, int count) {
		float[][] bz = armCurve(sc);
		for (int i = 0; i < count; i++) {
			float[] p = bez(bz, 0.12f + 0.8f * i / (count - 1));
			int x = (int) p[0], y = (int) p[1] + 1;
			g.set(x - 1, y, petal, 9);
			g.set(x + 1, y, petal, 9);
			g.set(x, y - 1, petal, 9);
			g.set(x, y + 1, petal, 9);
			g.set(x, y, centre, 9);
		}
	}

	static int grad(float t, int... stops) {
		t = Math.max(0f, Math.min(0.9999f, t));
		float f = t * (stops.length - 1);
		int k = (int) f;
		return mix(stops[k], stops[k + 1], f - k);
	}

	// ---- de nieuwe vleugels ----
	static WingMesh christmas() {
		int red = rgb(214, 28, 40), redD = rgb(120, 10, 22), white = rgb(255, 255, 255), whiteD = rgb(206, 222, 240);
		int green = rgb(40, 160, 70), greenD = rgb(10, 80, 40), gold = rgb(255, 205, 70);
		Spec b = new Spec();
		b.rows = 4;
		b.perRow = 12;
		b.lenScale = 1.12f;
		b.arm = gold;
		b.outline = rgb(90, 8, 20);
		b.cf = (r, i, t, u) -> (i % 2 == 0)
				? mix(mix(red, rgb(255, 90, 80), 0.25f), redD, (float) Math.pow(u, 1.4) * 0.8f)
				: mix(white, whiteD, (float) Math.pow(u, 1.6) * 0.9f);
		b.decor = g -> armLights(g, 0.72f, new int[] {rgb(255, 60, 60), rgb(255, 220, 80), rgb(80, 200, 255), rgb(90, 255, 120)}, 14);
		Spec f = new Spec();
		f.rows = 3;
		f.perRow = 9;
		f.lenScale = 0.78f;
		f.arm = gold;
		f.outline = rgb(6, 50, 28);
		f.cf = (r, i, t, u) -> mix(mix(green, rgb(130, 230, 140), 0.2f * (2 - r)), greenD, (float) Math.pow(u, 1.2) * 0.8f);
		f.decor = g -> {
			float[][] bz = armCurve(0.72f);
			for (int i = 0; i < 5; i++) {
				float[] p = bez(bz, 0.2f + 0.16f * i);
				g.set((int) p[0], (int) p[1] + 1, rgb(230, 20, 30), 9);
				g.set((int) p[0] + 1, (int) p[1] + 1, rgb(230, 20, 30), 9);
				g.set((int) p[0], (int) p[1] + 2, rgb(255, 120, 110), 9);
			}
			stars(g, 3, 10, rgb(255, 255, 255));
		};
		return pair(b, f, 0.55f, -0.05f);
	}

	static WingMesh celestial() {
		Spec b = new Spec();
		b.rows = 4;
		b.perRow = 13;
		b.lenScale = 1.2f;
		b.arm = rgb(255, 215, 110);
		b.outline = rgb(150, 120, 60);
		b.cf = (r, i, t, u) -> grad(u, rgb(255, 255, 255), rgb(236, 244, 255), rgb(255, 236, 170));
		Spec f = new Spec();
		f.rows = 3;
		f.perRow = 9;
		f.lenScale = 0.8f;
		f.arm = rgb(255, 215, 110);
		f.outline = rgb(170, 110, 30);
		f.cf = (r, i, t, u) -> grad(u, rgb(255, 238, 160), rgb(250, 200, 70), rgb(220, 140, 30));
		f.decor = g -> stars(g, 5, 14, rgb(255, 255, 255));
		return pair(b, f, 0.55f, -0.05f);
	}

	static WingMesh eclipse() {
		Spec b = new Spec();
		b.rows = 4;
		b.perRow = 12;
		b.lenScale = 1.15f;
		b.arm = rgb(60, 50, 60);
		b.outline = rgb(255, 120, 20);
		b.cf = (r, i, t, u) -> grad(u, rgb(12, 8, 16), rgb(30, 16, 28), rgb(255, 120, 20));
		Spec f = new Spec();
		f.rows = 3;
		f.perRow = 9;
		f.lenScale = 0.8f;
		f.arm = rgb(255, 190, 60);
		f.outline = rgb(255, 190, 60);
		f.cf = (r, i, t, u) -> grad(u, rgb(20, 12, 20), rgb(48, 22, 28), rgb(255, 190, 60));
		return pair(b, f, 0.55f, -0.05f);
	}

	static WingMesh aurora() {
		Spec b = new Spec();
		b.rows = 4;
		b.perRow = 13;
		b.lenScale = 1.2f;
		b.arm = rgb(190, 255, 235);
		b.outline = rgb(20, 90, 110);
		b.cf = (r, i, t, u) -> grad(Math.min(1f, u * 0.75f + t * 0.35f), rgb(70, 255, 170), rgb(40, 220, 230), rgb(120, 140, 255), rgb(240, 110, 230));
		Spec f = new Spec();
		f.rows = 3;
		f.perRow = 9;
		f.lenScale = 0.8f;
		f.arm = rgb(190, 255, 235);
		f.outline = rgb(60, 40, 130);
		f.cf = (r, i, t, u) -> grad(Math.min(1f, u * 0.7f + t * 0.3f), rgb(240, 110, 230), rgb(150, 110, 255), rgb(60, 200, 255));
		f.decor = g -> stars(g, 7, 12, rgb(255, 255, 255));
		return pair(b, f, 0.55f, -0.05f);
	}

	static WingMesh sakura() {
		Spec b = new Spec();
		b.rows = 4;
		b.perRow = 12;
		b.lenScale = 1.1f;
		b.tipPow = 6.0f;
		b.arm = rgb(120, 76, 60);
		b.outline = rgb(190, 80, 120);
		b.cf = (r, i, t, u) -> grad(u, rgb(255, 245, 248), rgb(255, 200, 220), rgb(255, 140, 185));
		b.decor = g -> flowers(g, 0.72f, rgb(255, 255, 255), rgb(255, 210, 60), 5);
		Spec f = new Spec();
		f.rows = 3;
		f.perRow = 9;
		f.lenScale = 0.8f;
		f.tipPow = 6.0f;
		f.arm = rgb(120, 76, 60);
		f.outline = rgb(180, 70, 110);
		f.cf = (r, i, t, u) -> grad(u, rgb(255, 190, 215), rgb(255, 130, 175), rgb(230, 80, 140));
		return pair(b, f, 0.55f, -0.05f);
	}

	static WingMesh storm() {
		Spec b = new Spec();
		b.rows = 4;
		b.perRow = 12;
		b.lenScale = 1.15f;
		b.arm = rgb(200, 230, 255);
		b.outline = rgb(30, 70, 160);
		b.cf = (r, i, t, u) -> grad(u, rgb(255, 255, 255), rgb(150, 210, 255), rgb(40, 130, 255));
		Spec f = new Spec();
		f.rows = 3;
		f.perRow = 9;
		f.lenScale = 0.8f;
		f.arm = rgb(255, 245, 160);
		f.outline = rgb(20, 40, 120);
		f.cf = (r, i, t, u) -> grad(u, rgb(60, 90, 210), rgb(30, 50, 150), rgb(255, 245, 120));
		f.decor = g -> stars(g, 9, 16, rgb(255, 250, 170));
		return pair(b, f, 0.55f, -0.05f);
	}

	static WingMesh cosmos() {
		Spec b = new Spec();
		b.rows = 4;
		b.perRow = 12;
		b.lenScale = 1.15f;
		b.arm = rgb(150, 120, 230);
		b.outline = rgb(10, 6, 40);
		b.cf = (r, i, t, u) -> grad(u, rgb(30, 20, 90), rgb(80, 40, 170), rgb(230, 90, 200));
		b.decor = g -> stars(g, 11, 26, rgb(255, 255, 255));
		Spec f = new Spec();
		f.rows = 3;
		f.perRow = 9;
		f.lenScale = 0.8f;
		f.arm = rgb(150, 120, 230);
		f.outline = rgb(10, 6, 40);
		f.cf = (r, i, t, u) -> grad(u, rgb(16, 12, 60), rgb(50, 30, 130), rgb(90, 200, 255));
		f.decor = g -> stars(g, 13, 24, rgb(255, 240, 160));
		return pair(b, f, 0.55f, -0.05f);
	}

	static WingMesh sunset() {
		Spec b = new Spec();
		b.rows = 4;
		b.perRow = 12;
		b.lenScale = 1.15f;
		b.arm = rgb(255, 225, 160);
		b.outline = rgb(130, 40, 90);
		b.cf = (r, i, t, u) -> grad(Math.min(1f, u * 0.6f + r * 0.12f), rgb(255, 240, 150), rgb(255, 150, 50), rgb(235, 70, 110), rgb(140, 60, 190));
		Spec f = new Spec();
		f.rows = 3;
		f.perRow = 9;
		f.lenScale = 0.8f;
		f.arm = rgb(255, 225, 160);
		f.outline = rgb(90, 30, 120);
		f.cf = (r, i, t, u) -> grad(Math.min(1f, u * 0.6f + r * 0.12f), rgb(255, 190, 90), rgb(240, 90, 120), rgb(100, 50, 180));
		return pair(b, f, 0.55f, -0.05f);
	}


	// ---------- extra soorten ----------
	static WingMesh multi(Spec[] specs, float[] tilts, float zStep) {
		WingMesh m = new WingMesh();
		for (int i = 0; i < specs.length; i++) {
			Grid g = newGrid(specs[i]);
			paintFeathers(g, specs[i]);
			addTo(m, g, i, zStep * i);
			m.partRoll[i] = tilts[i];
		}
		m.roll = 0f;
		return m;
	}

	private static Spec feat(int rows, int perRow, float len, float tipPow, float hw, int arm, int outline, ColorFn cf) {
		Spec s = new Spec();
		s.rows = rows;
		s.perRow = perRow;
		s.lenScale = len;
		s.tipPow = tipPow;
		s.hwScale = hw;
		s.arm = arm;
		s.outline = outline;
		s.cf = cf;
		return s;
	}

	static WingMesh raven() {
		Spec s = feat(5, 12, 1.3f, 2.2f, 1f, rgb(50, 54, 80), rgb(6, 6, 14), (r, i, t, u) -> grad(u, rgb(20, 20, 30), rgb(32, 38, 70), rgb(70, 110, 200)));
		s.decor = g -> stars(g, 17, 14, rgb(120, 160, 255));
		return single(s);
	}

	static WingMesh swan() {
		Spec s = feat(5, 13, 1.35f, 2.4f, 1f, rgb(235, 238, 248), rgb(150, 160, 190), (r, i, t, u) -> grad(u, rgb(255, 255, 255), rgb(240, 244, 255), rgb(200, 212, 236)));
		return single(s);
	}

	static WingMesh blades() {
		Spec s = feat(3, 9, 1.35f, 1.3f, 0.75f, rgb(70, 70, 86), rgb(20, 14, 34), (r, i, t, u) -> grad(u, rgb(46, 46, 60), rgb(100, 70, 170), rgb(235, 80, 255)));
		s.decor = g -> armLights(g, 0.72f, new int[] {rgb(235, 80, 255), rgb(120, 230, 255)}, 9);
		return single(s);
	}

	static WingMesh crystal() {
		Spec s = feat(3, 8, 1.25f, 1.15f, 0.85f, rgb(150, 230, 255), rgb(20, 90, 160), (r, i, t, u) -> grad(u, rgb(230, 252, 255), rgb(120, 220, 255), rgb(40, 150, 240)));
		s.decor = g -> stars(g, 19, 22, rgb(255, 255, 255));
		return single(s);
	}

	static WingMesh ribbon() {
		Spec a = feat(1, 10, 1.55f, 4.0f, 0.75f, rgb(255, 230, 245), rgb(160, 60, 130), (r, i, t, u) -> grad(u, rgb(255, 220, 240), rgb(255, 130, 190), rgb(230, 80, 150)));
		Spec b = feat(1, 9, 1.4f, 4.0f, 0.75f, rgb(230, 255, 250), rgb(30, 130, 130), (r, i, t, u) -> grad(u, rgb(210, 255, 245), rgb(80, 220, 210), rgb(30, 160, 190)));
		Spec c = feat(1, 8, 1.25f, 4.0f, 0.75f, rgb(240, 230, 255), rgb(90, 60, 170), (r, i, t, u) -> grad(u, rgb(235, 220, 255), rgb(170, 130, 255), rgb(110, 80, 220)));
		return multi(new Spec[] {a, b, c}, new float[] {0.15f, -0.10f, -0.35f}, 0.07f);
	}

	/** Een gewone ellips-vleugel (libel / insect) met aders. */
	private static void insect(Grid g, float cx, float cy, float a, float b, float rot, int base, int edge, int vein, int spot, int ly) {
		float cr = (float) Math.cos(rot), sr = (float) Math.sin(rot);
		float ox = cx - cr * a, oy = cy - sr * a;
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				float rx = x + 0.5f - cx, ry = y + 0.5f - cy;
				float u = (rx * cr + ry * sr) / a;
				float v = (-rx * sr + ry * cr) / b;
				float d = u * u + v * v;
				if (d > 1f) {
					continue;
				}
				float k = (float) Math.sqrt(d);
				int col = mix(base, edge, (float) Math.pow(k, 2.2));
				float ang = (float) Math.atan2(y + 0.5f - oy, x + 0.5f - ox);
				float rad = (float) Math.hypot(x + 0.5f - ox, y + 0.5f - oy);
				if (Math.abs(Math.sin(ang * 6.5f)) > 0.955f || ((int) (rad / 3.2f)) % 2 == 0 && Math.abs(Math.sin(ang * 14f)) > 0.985f) {
					col = mix(col, vein, 0.8f);
				}
				if (k > 0.9f) {
					col = mix(col, vein, 0.8f);
				}
				if (u > 0.55f && u < 0.75f && v > -0.62f && v < -0.32f) {
					col = spot;
				}
				g.set(x, y, col, ly);
			}
		}
	}

	static WingMesh dragonfly() {
		Grid g1 = new Grid();
		g1.ps = 0.05f;
		g1.th = 0.025f;
		insect(g1, 22, 12, 21, 6.5f, -0.18f, rgb(205, 245, 255), rgb(120, 205, 235), rgb(40, 90, 120), rgb(40, 60, 90), 1);
		Grid g2 = new Grid();
		g2.ps = 0.05f;
		g2.th = 0.025f;
		insect(g2, 17, 25, 16, 6f, 0.4f, rgb(225, 235, 255), rgb(150, 170, 235), rgb(50, 70, 130), rgb(40, 60, 90), 0);
		outline(g1, rgb(30, 70, 100), 0.4f);
		outline(g2, rgb(40, 50, 110), 0.4f);
		WingMesh m = new WingMesh();
		addTo(m, g1, 0, 0f);
		addTo(m, g2, 1, 0.06f);
		m.roll = 0.15f;
		return m;
	}

	/** Een blad met nerven. */
	private static void leaf(Grid g, float ox, float oy, float ang, float len, float wid, int c0, int c1, int vein, int ly) {
		float cr = (float) Math.cos(ang), sr = (float) Math.sin(ang);
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				float rx = x + 0.5f - ox, ry = y + 0.5f - oy;
				float along = (rx * cr + ry * sr) / len;
				float side = (-rx * sr + ry * cr);
				if (along < 0f || along > 1f) {
					continue;
				}
				float w = wid * (float) Math.pow(Math.sin(Math.PI * Math.pow(along, 0.8)), 0.85);
				if (Math.abs(side) > w) {
					continue;
				}
				int col = mix(c0, c1, along * 0.8f + Math.abs(side) / Math.max(0.5f, wid) * 0.25f);
				if (Math.abs(side) < 0.6f) {
					col = vein;
				} else if (Math.abs(Math.abs(side) - (along * 8f % 4f)) < 0.5f) {
					col = mix(col, vein, 0.5f);
				}
				if (Math.abs(side) > w - 0.8f) {
					col = mix(col, vein, 0.35f);
				}
				g.set(x, y, col, ly);
			}
		}
	}

	static WingMesh fairy() {
		Grid g = new Grid();
		g.ps = 0.055f;
		g.th = 0.03f;
		int c0 = rgb(150, 235, 120), c1 = rgb(30, 150, 70), vein = rgb(230, 255, 190);
		leaf(g, 2, 17, -0.75f, 26, 5.5f, c0, c1, vein, 0);
		leaf(g, 2, 17, -0.05f, 30, 6f, c0, c1, vein, 1);
		leaf(g, 2, 18, 0.65f, 24, 5f, c0, c1, vein, 2);
		leaf(g, 2, 19, 1.25f, 16, 3.8f, mix(c0, rgb(255, 255, 160), 0.4f), c1, vein, 3);
		stars(g, 23, 12, rgb(255, 255, 200));
		outline(g, rgb(10, 70, 36), 0.55f);
		return toMesh(g);
	}


	// ================= nog meer unieke vormen =================
	private static boolean inPoly(float[] xs, float[] ys, float px, float py) {
		boolean in = false;
		for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
			if ((ys[i] > py) != (ys[j] > py) && px < (xs[j] - xs[i]) * (py - ys[i]) / (ys[j] - ys[i]) + xs[i]) {
				in = !in;
			}
		}
		return in;
	}

	private static Grid fresh(float ps, float th) {
		Grid g = new Grid();
		g.ps = ps;
		g.th = th;
		return g;
	}

	private static void disc(Grid g, float cx, float cy, float r, int col, int ly) {
		for (int y = (int) (cy - r - 1); y <= cy + r + 1; y++) {
			for (int x = (int) (cx - r - 1); x <= cx + r + 1; x++) {
				float dx = x + 0.5f - cx, dy = y + 0.5f - cy;
				if (dx * dx + dy * dy <= r * r) {
					g.set(x, y, col, ly);
				}
			}
		}
	}

	/** Skelet: alleen botten, geen vel. */
	static WingMesh skeleton(int bone, int boneDark, int claw, int glow) {
		Grid g = fresh(0.05f, 0.04f);
		float[] S = {1, 16}, E = {11, 5}, Wr = {27, 4};
		float[][] F = {{49, 10}, {48, 21}, {40, 32}, {27, 39}, {12, 37}};
		// dwarsbalkjes (ribben) eerst
		for (int i = 0; i < F.length - 1; i++) {
			for (float k : new float[] {0.5f, 0.72f, 0.9f}) {
				float ax = Wr[0] + (F[i][0] - Wr[0]) * k, ay = Wr[1] + (F[i][1] - Wr[1]) * k;
				float bx = Wr[0] + (F[i + 1][0] - Wr[0]) * k, by = Wr[1] + (F[i + 1][1] - Wr[1]) * k;
				line(g, ax, ay, bx, by, 1.0f, boneDark, 0);
			}
		}
		line(g, S[0], S[1], E[0], E[1], 3.4f, bone, 1);
		line(g, E[0], E[1], Wr[0], Wr[1], 3.0f, bone, 1);
		for (float[] f : F) {
			float mx = (Wr[0] + f[0]) / 2, my = (Wr[1] + f[1]) / 2;
			line(g, Wr[0], Wr[1], mx, my, 2.2f, bone, 2);
			line(g, mx, my, f[0], f[1], 1.5f, bone, 2);
			disc(g, mx, my, 1.8f, mix(bone, rgb(255, 255, 255), 0.35f), 3);
			float dx = f[0] - Wr[0], dy = f[1] - Wr[1];
			float l = (float) Math.hypot(dx, dy);
			line(g, f[0], f[1], f[0] + dx / l * 4f, f[1] + dy / l * 4f, 1.1f, claw, 3);
		}
		disc(g, E[0], E[1], 2.6f, mix(bone, rgb(255, 255, 255), 0.3f), 4);
		disc(g, Wr[0], Wr[1], 3.0f, mix(bone, rgb(255, 255, 255), 0.3f), 4);
		g.set((int) Wr[0], (int) Wr[1], glow, 5);
		g.set((int) E[0], (int) E[1], glow, 5);
		outline(g, boneDark, 0.7f);
		WingMesh m = toMesh(g);
		m.roll = 0.1f;
		return m;
	}

	/** Sneeuwvlok-vleugel. */
	static WingMesh snowflake(int c0, int c1, int core) {
		Grid g1 = fresh(0.05f, 0.04f);
		flake(g1, 23, 17, 17, 0.26f, c0, c1, core, 0);
		Grid g2 = fresh(0.05f, 0.04f);
		flake(g2, 13, 36, 9, 0.5f, c0, c1, core, 0);
		outline(g1, c1, 0.5f);
		outline(g2, c1, 0.5f);
		WingMesh m = new WingMesh();
		addTo(m, g1, 0, 0f);
		addTo(m, g2, 1, 0.08f);
		m.roll = 0.15f;
		return m;
	}

	private static void flake(Grid g, float cx, float cy, float R, float rot, int c0, int c1, int core, int ly) {
		for (int k = 0; k < 6; k++) {
			double a = rot + k * Math.PI / 3;
			float dx = (float) Math.cos(a), dy = (float) Math.sin(a);
			line(g, cx, cy, cx + dx * R, cy + dy * R, 1.9f, mix(c0, c1, 0.3f), ly);
			for (float f : new float[] {0.45f, 0.72f}) {
				float bx = cx + dx * R * f, by = cy + dy * R * f;
				float bl = R * (f < 0.6f ? 0.38f : 0.26f);
				for (int s = -1; s <= 1; s += 2) {
					double ba = a + s * Math.PI / 3;
					line(g, bx, by, bx + (float) Math.cos(ba) * bl, by + (float) Math.sin(ba) * bl, 1.3f, c0, ly + 1);
				}
			}
			disc(g, cx + dx * R, cy + dy * R, 1.3f, c0, ly + 1);
		}
		disc(g, cx, cy, R * 0.2f, core, ly + 2);
	}

	/** Hartjes. */
	static WingMesh hearts(int c0, int c1, int hi, int outlineC) {
		Grid g1 = fresh(0.05f, 0.05f);
		heart(g1, 25, 15, 11.5f, -0.5f, c0, c1, hi);
		Grid g2 = fresh(0.05f, 0.05f);
		heart(g2, 15, 33, 7.5f, 0.35f, c0, c1, hi);
		outline(g1, outlineC, 0.7f);
		outline(g2, outlineC, 0.7f);
		WingMesh m = new WingMesh();
		addTo(m, g1, 0, 0f);
		addTo(m, g2, 1, 0.08f);
		m.roll = 0.1f;
		return m;
	}

	private static void heart(Grid g, float cx, float cy, float size, float rot, int c0, int c1, int hi) {
		float cr = (float) Math.cos(rot), sr = (float) Math.sin(rot);
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				float rx = x + 0.5f - cx, ry = y + 0.5f - cy;
				float u = (rx * cr + ry * sr) / size;
				float v = -(-rx * sr + ry * cr) / size + 0.15f;
				double a = u * u + v * v - 1;
				if (a * a * a - u * u * v * v * v > 0) {
					continue;
				}
				int col = mix(c0, c1, (float) (0.5 - v * 0.45));
				if ((u + 0.5) * (u + 0.5) + (v - 0.45) * (v - 0.45) < 0.05) {
					col = hi;
				} else if ((u - 0.5) * (u - 0.5) + (v - 0.5) * (v - 0.5) < 0.012) {
					col = mix(col, hi, 0.6f);
				}
				g.set(x, y, col, 0);
			}
		}
	}

	/** Sterren. */
	static WingMesh stars5(int c0, int c1, int spark) {
		Grid g1 = fresh(0.05f, 0.05f);
		starShape(g1, 24, 15, 16, -1.2f, c0, c1);
		Grid g2 = fresh(0.05f, 0.05f);
		starShape(g2, 14, 34, 9, -1.4f, c0, c1);
		for (Grid g : new Grid[] {g1, g2}) {
			stars(g, 31, 14, spark);
			outline(g, mix(c1, rgb(0, 0, 0), 0.5f), 0.6f);
		}
		// kleine sterretjes eromheen
		int[][] pts = {{40, 4}, {46, 20}, {33, 40}, {4, 44}, {42, 32}};
		for (int[] q : pts) {
			g1.set(q[0], q[1], spark, 3);
			g1.set(q[0] - 1, q[1], c0, 3);
			g1.set(q[0] + 1, q[1], c0, 3);
			g1.set(q[0], q[1] - 1, c0, 3);
			g1.set(q[0], q[1] + 1, c0, 3);
		}
		WingMesh m = new WingMesh();
		addTo(m, g1, 0, 0f);
		addTo(m, g2, 1, 0.08f);
		m.roll = 0.1f;
		return m;
	}

	private static void starShape(Grid g, float cx, float cy, float R, float rot, int c0, int c1) {
		float[] xs = new float[10], ys = new float[10];
		for (int i = 0; i < 10; i++) {
			double a = rot + i * Math.PI / 5;
			float r = (i % 2 == 0) ? R : R * 0.42f;
			xs[i] = cx + (float) Math.cos(a) * r;
			ys[i] = cy + (float) Math.sin(a) * r;
		}
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				if (inPoly(xs, ys, x + 0.5f, y + 0.5f)) {
					float d = (float) Math.hypot(x + 0.5f - cx, y + 0.5f - cy) / R;
					g.set(x, y, mix(c0, c1, d), 0);
				}
			}
		}
	}

	/** Maansikkels. */
	static WingMesh crescents(int c0, int c1, int rim) {
		Grid g1 = fresh(0.05f, 0.05f);
		crescent(g1, 25, 18, 17, 11, -4, c0, c1, rim);
		Grid g2 = fresh(0.05f, 0.05f);
		crescent(g2, 15, 36, 9, 6, -2, c0, c1, rim);
		outline(g1, c1, 0.6f);
		outline(g2, c1, 0.6f);
		WingMesh m = new WingMesh();
		addTo(m, g1, 0, 0f);
		addTo(m, g2, 1, 0.08f);
		m.roll = 0.1f;
		return m;
	}

	private static void crescent(Grid g, float cx, float cy, float R, float shift, float shiftY, int c0, int c1, int rim) {
		float R2 = R * 0.86f;
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				float dx = x + 0.5f - cx, dy = y + 0.5f - cy;
				float d1 = (float) Math.hypot(dx, dy);
				float d2 = (float) Math.hypot(dx + shift, dy - shiftY);
				if (d1 > R || d2 < R2) {
					continue;
				}
				float k = (R - d1) / R;
				int col = mix(c0, c1, 1f - Math.min(1f, (d2 - R2) / (R * 0.8f)));
				if (d2 - R2 < 1.6f) {
					col = rim;
				}
				if ((x * 5 + y * 11) % 23 == 0 && k > 0.2f) {
					col = mix(col, c1, 0.5f);
				}
				g.set(x, y, col, 0);
			}
		}
	}

	/** Bliksemschichten. */
	static WingMesh lightning(int outer, int core) {
		Grid g = fresh(0.05f, 0.04f);
		for (int k = 0; k < 5; k++) {
			float a = (float) Math.toRadians(-48 + k * 27);
			float x = 1, y = 16;
			int segs = 6;
			float segLen = 5.2f + (k % 2) * 1.2f;
			float[][] path = new float[segs + 1][2];
			path[0] = new float[] {x, y};
			for (int s = 1; s <= segs; s++) {
				float jit = ((((k * 31 + s * 17) % 7) - 3) / 3f) * 0.7f;
				a += (s % 2 == 0 ? 1 : -1) * 0.35f + jit * 0.2f;
				x += (float) Math.cos(a) * segLen;
				y += (float) Math.sin(a) * segLen;
				path[s] = new float[] {x, y};
			}
			for (int s = 0; s < segs; s++) {
				line(g, path[s][0], path[s][1], path[s + 1][0], path[s + 1][1], 3.2f, outer, 0);
			}
			for (int s = 0; s < segs; s++) {
				line(g, path[s][0], path[s][1], path[s + 1][0], path[s + 1][1], 1.2f, core, 1);
			}
			// zijtakje
			float bx = path[3][0], by = path[3][1];
			float ba = a + 0.9f;
			line(g, bx, by, bx + (float) Math.cos(ba) * 9, by + (float) Math.sin(ba) * 9, 2.0f, outer, 0);
			line(g, bx, by, bx + (float) Math.cos(ba) * 9, by + (float) Math.sin(ba) * 9, 0.8f, core, 1);
		}
		outline(g, outer, 0.2f);
		return toMesh(g);
	}

	/** Honingraat-vleugels. */
	static WingMesh honeycomb(int c0, int c1, int cell, int stripe) {
		Grid g1 = fresh(0.05f, 0.03f);
		hexWing(g1, 23, 12, 22, 7.5f, -0.2f, c0, c1, cell, stripe, 1);
		Grid g2 = fresh(0.05f, 0.03f);
		hexWing(g2, 17, 26, 15, 6.5f, 0.38f, c0, c1, cell, stripe, 0);
		outline(g1, cell, 0.5f);
		outline(g2, cell, 0.5f);
		WingMesh m = new WingMesh();
		addTo(m, g1, 0, 0f);
		addTo(m, g2, 1, 0.06f);
		m.roll = 0.15f;
		return m;
	}

	private static void hexWing(Grid g, float cx, float cy, float a, float b, float rot, int c0, int c1, int cell, int stripe, int ly) {
		float cr = (float) Math.cos(rot), sr = (float) Math.sin(rot);
		float s = 3.3f;
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				float rx = x + 0.5f - cx, ry = y + 0.5f - cy;
				float u = (rx * cr + ry * sr) / a;
				float v = (-rx * sr + ry * cr) / b;
				float d = u * u + v * v;
				if (d > 1f) {
					continue;
				}
				float q = (2f / 3f * (x + 0.5f)) / s;
				float r = (-1f / 3f * (x + 0.5f) + (float) Math.sqrt(3) / 3f * (y + 0.5f)) / s;
				float cxh = q, czh = r, cyh = -q - r;
				float rxh = Math.round(cxh), ryh = Math.round(cyh), rzh = Math.round(czh);
				float dxh = Math.abs(rxh - cxh), dyh = Math.abs(ryh - cyh), dzh = Math.abs(rzh - czh);
				float edge = Math.max(dxh, Math.max(dyh, dzh));
				int col = mix(c0, c1, (float) Math.pow(Math.sqrt(d), 1.8));
				if (Math.max(dxh, Math.max(dyh, dzh)) > 0.38f && dxh + dyh + dzh > 0.62f) {
					col = cell;
				}
				if (u < -0.55f && ((int) ((u + 1f) * 14)) % 3 == 0) {
					col = stripe;
				}
				g.set(x, y, col, ly);
			}
		}
	}

	/** Pantserplaten rond een tandwiel. */
	static WingMesh plates(int metal, int metalHi, int seam, int accent) {
		Grid g = fresh(0.05f, 0.05f);
		float cx = 4, cy = 15;
		int n = 7;
		for (int i = 0; i < n; i++) {
			float a = (float) Math.toRadians(-30 + i * (100f / (n - 1)));
			float L = 22 + 14 * (float) Math.sin(Math.PI * (i + 0.5f) / n);
			float dx = (float) Math.cos(a), dy = (float) Math.sin(a);
			for (int y = 0; y < H; y++) {
				for (int x = 0; x < W; x++) {
					float rx = x + 0.5f - cx, ry = y + 0.5f - cy;
					float along = rx * dx + ry * dy;
					float side = -rx * dy + ry * dx;
					if (along < 6 || along > L) {
						continue;
					}
					float u = (along - 6) / (L - 6);
					float hw = 2.4f * (1f - 0.45f * u);
					if (Math.abs(side) > hw) {
						continue;
					}
					int seg = (int) ((along - 6) / 6.5f);
					if ((along - 6) % 6.5f < 0.9f && seg > 0) {
						continue;
					}
					int col = mix(metal, metalHi, 0.5f + 0.5f * (-side / hw));
					if (Math.abs(side) < 0.5f) {
						col = seam;
					}
					if (u > 0.86f) {
						col = accent;
					}
					g.set(x, y, col, i % 3);
				}
			}
		}
		// tandwiel
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				float dx = x + 0.5f - cx, dy = y + 0.5f - cy;
				float d = (float) Math.hypot(dx, dy);
				float ang = (float) Math.atan2(dy, dx);
				float rr = 5.4f + ((Math.floor(ang * 8 / Math.PI) % 2 == 0) ? 1.4f : 0f);
				if (d <= rr) {
					int col = d < 2f ? seam : mix(metalHi, metal, d / rr);
					g.set(x, y, col, 3);
				}
			}
		}
		outline(g, mix(metal, rgb(0, 0, 0), 0.6f), 0.7f);
		WingMesh m = toMesh(g);
		m.roll = 0.2f;
		return m;
	}

	static WingMesh flames() {
		Spec s = feat(3, 9, 1.35f, 1.4f, 1.1f, rgb(255, 120, 20), rgb(90, 10, 4),
				(r, i, t, u) -> grad(u, rgb(255, 250, 210), rgb(255, 205, 50), rgb(255, 90, 12), rgb(110, 20, 10)));
		s.wave = 1.8f;
		return single(s);
	}

	static WingMesh rainbow() {
		Spec b = feat(4, 12, 1.15f, 2.6f, 1f, rgb(255, 255, 255), rgb(90, 60, 140),
				(r, i, t, u) -> grad(Math.min(1f, t * 0.85f + r * 0.05f), rgb(240, 50, 60), rgb(250, 140, 30), rgb(250, 225, 60), rgb(70, 210, 90), rgb(60, 140, 240), rgb(150, 80, 220)));
		Spec f = feat(2, 8, 0.7f, 5.0f, 1.2f, rgb(255, 255, 255), rgb(120, 150, 200),
				(r, i, t, u) -> grad(u, rgb(255, 255, 255), rgb(225, 238, 255), rgb(190, 215, 250)));
		return pair(b, f, 0.55f, -0.05f);
	}

	static WingMesh autumn() {
		int[][] rc = {{150, 30, 20, 215, 70, 20}, {235, 125, 20, 190, 70, 15}, {252, 195, 55, 220, 140, 30}, {150, 100, 45, 100, 60, 30}};
		Spec s = feat(4, 12, 1.2f, 3.2f, 1.15f, rgb(120, 76, 40), rgb(60, 26, 10), (r, i, t, u) -> {
			int[] c = rc[Math.min(3, r)];
			return mix(rgb(c[0], c[1], c[2]), rgb(c[3], c[4], c[5]), u);
		});
		s.decor = g -> stars(g, 41, 12, rgb(110, 50, 20));
		return single(s);
	}

	// ---------- vleermuisvleugel ----------
	static WingMesh bat(int mem, int memDark, int bone, int claw, int edge) {
		Grid g = new Grid();
		float[] S = {1, SHOULDER_Y}, E = {10, 5}, Wr = {26, 3};
		float[][] F = {{49, 7}, {49, 17}, {44, 28}, {33, 36}};
		float[] Hh = {7, 27};
		// vel: waaier rond de pols + driehoek naar de romp
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				float px = x + 0.5f, py = y + 0.5f;
				boolean fill = false;
				float rad = 0, rmax = 1;
				double ang = Math.atan2(py - Wr[1], px - Wr[0]);
				double a0 = Math.atan2(F[0][1] - Wr[1], F[0][0] - Wr[0]);
				double aN = Math.atan2(Hh[1] - Wr[1], Hh[0] - Wr[0]);
				if (aN < a0) {
					aN += 2 * Math.PI;
				}
				double an = ang;
				if (an < a0) {
					an += 2 * Math.PI;
				}
				if (an >= a0 && an <= aN) {
					float[][] tips = {F[0], F[1], F[2], F[3], Hh};
					for (int k = 0; k < 4; k++) {
						double ak = Math.atan2(tips[k][1] - Wr[1], tips[k][0] - Wr[0]);
						double bk = Math.atan2(tips[k + 1][1] - Wr[1], tips[k + 1][0] - Wr[0]);
						if (ak < a0) {
							ak += 2 * Math.PI;
						}
						if (bk < a0) {
							bk += 2 * Math.PI;
						}
						if (an >= ak && an <= bk) {
							double u = (an - ak) / Math.max(1e-6, bk - ak);
							float l0 = (float) Math.hypot(tips[k][0] - Wr[0], tips[k][1] - Wr[1]);
							float l1 = (float) Math.hypot(tips[k + 1][0] - Wr[0], tips[k + 1][1] - Wr[1]);
							float lim = (l0 * (1 - (float) u) + l1 * (float) u) * (0.74f + 0.26f * (float) Math.pow(2 * u - 1, 2));
							rad = (float) Math.hypot(px - Wr[0], py - Wr[1]);
							rmax = lim;
							fill = rad <= lim;
							break;
						}
					}
				}
				if (!fill && inTri(px, py, S, E, Wr) || !fill && inTri(px, py, S, Wr, Hh)) {
					fill = true;
					rad = 0;
					rmax = 1;
				}
				if (fill) {
					float k = Math.min(1f, rad / rmax);
					int col = mix(mem, memDark, 0.15f + 0.6f * k);
					if (((x + y) & 3) == 0) {
						col = mix(col, memDark, 0.15f);
					}
					g.set(x, y, col, 0);
				}
			}
		}
		outline(g, edge, 0.85f);
		// botten
		line(g, S[0], S[1], E[0], E[1], 3.0f, bone, 1);
		line(g, E[0], E[1], Wr[0], Wr[1], 2.6f, bone, 1);
		for (float[] f : F) {
			line(g, Wr[0], Wr[1], f[0], f[1], 1.7f, bone, 1);
			float dx = f[0] - Wr[0], dy = f[1] - Wr[1];
			float l = (float) Math.hypot(dx, dy);
			line(g, f[0], f[1], f[0] + dx / l * 3.5f, f[1] + dy / l * 3.5f, 1.2f, claw, 2);
		}
		// punt bovenop de pols
		line(g, Wr[0], Wr[1], Wr[0] + 2, Wr[1] - 6, 1.8f, claw, 2);
		line(g, E[0], E[1], E[0] - 1, E[1] - 5, 1.5f, claw, 2);
		return toMesh(g);
	}

	private static boolean inTri(float px, float py, float[] a, float[] b, float[] c) {
		float d1 = (px - b[0]) * (a[1] - b[1]) - (a[0] - b[0]) * (py - b[1]);
		float d2 = (px - c[0]) * (b[1] - c[1]) - (b[0] - c[0]) * (py - c[1]);
		float d3 = (px - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (py - a[1]);
		boolean neg = d1 < 0 || d2 < 0 || d3 < 0;
		boolean pos = d1 > 0 || d2 > 0 || d3 > 0;
		return !(neg && pos);
	}

	// ---------- vlinder ----------
	static WingMesh butterfly(int centre, int edge, int lower, int lowerEdge, int spot, int border, int dots) {
		Grid g = new Grid();
		lobe(g, 23, 11, 20, 10, -0.3f, centre, edge, spot, border, dots, 0);
		lobe(g, 19, 27, 14, 9, 0.45f, lower, lowerEdge, spot, border, dots, 0);
		outline(g, border, 0.95f);
		outline(g, border, 0.95f);
		line(g, 1, SHOULDER_Y, 12, 14, 2.4f, border, 1);
		// lichaamskant: een paar aderen
		return toMesh(g);
	}

	private static void lobe(Grid g, float cx, float cy, float a, float b, float rot, int cc, int ce, int spot, int border, int dots, int ly) {
		float cr = (float) Math.cos(rot), sr = (float) Math.sin(rot);
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				float rx = x + 0.5f - cx, ry = y + 0.5f - cy;
				float u = (rx * cr + ry * sr) / a;
				float v = (-rx * sr + ry * cr) / b;
				float d = u * u + v * v;
				if (d > 1f) {
					continue;
				}
				float k = (float) Math.sqrt(d);
				int col = mix(cc, ce, (float) Math.pow(k, 1.6));
				if (k > 0.86f) {
					col = mix(col, border, 0.85f);
				} else if (k > 0.72f && ((x * 7 + y * 3) % 5 == 0 || Math.abs(Math.sin(Math.atan2(v, u) * 7)) > 0.93)) {
					col = mix(col, spot, 0.85f);
				}
				if (k < 0.62f && k > 0.22f && Math.abs(Math.sin(Math.atan2(v, u) * 5)) > 0.96) {
					col = mix(col, border, 0.5f);
				}
				if (dots != 0 && k < 0.7f && ((x / 3 + y / 3) % 4 == 0) && ((x % 3 == 1) && (y % 3 == 1))) {
					col = dots;
				}
				g.set(x, y, col, ly);
			}
		}
	}

	// ---------- hulp ----------
	/** Maakt de buitenste pixels donkerder / gekleurd voor een nette rand. */
	static void outline(Grid g, int color, float amount) {
		boolean[] edge = new boolean[W * H];
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				if (g.filled(x, y) && (!g.filled(x + 1, y) || !g.filled(x - 1, y) || !g.filled(x, y + 1) || !g.filled(x, y - 1))) {
					edge[y * W + x] = true;
				}
			}
		}
		for (int i = 0; i < W * H; i++) {
			if (edge[i]) {
				g.c[i] = mix(g.c[i], color, amount * 0.7f);
			}
		}
	}

	static WingMesh toMesh(Grid g) {
		WingMesh m = new WingMesh();
		addTo(m, g, 0, 0f);
		return m;
	}

	static void addTo(WingMesh m, Grid g, int partOffset, float zBase) {
		m.useFeatherTexture = false;
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				int c = g.c[y * W + x];
				if (c == 0) {
					continue;
				}
				float x0 = x * g.ps, x1 = (x + 1) * g.ps;
				float yT = (SHOULDER_Y - y) * g.ps, yB = (SHOULDER_Y - y - 1) * g.ps;
				m.currentPart = Math.min(2, g.part[y * W + x] + partOffset);
				float z0 = zBase + g.layer[y * W + x] * 0.012f;
				float z1 = z0 + g.th;
				int cFront = shade(c, 0.8f), cBack = shade(c, 1.0f);
				int f0 = cFront, f1 = cFront, f2 = cFront, f3 = cFront, b0 = cBack, b1 = cBack, b2 = cBack, b3 = cBack;
				if (g.smooth) {
					int k0 = corner(g, x - 1, y - 1, c), k1 = corner(g, x, y - 1, c), k2 = corner(g, x, y, c), k3 = corner(g, x - 1, y, c);
					f0 = shade(k0, 0.8f);
					f1 = shade(k1, 0.8f);
					f2 = shade(k2, 0.8f);
					f3 = shade(k3, 0.8f);
					b0 = shade(k0, 1.0f);
					b1 = shade(k1, 1.0f);
					b2 = shade(k2, 1.0f);
					b3 = shade(k3, 1.0f);
				}
				m.quad(new float[] {x0, yT, z0}, new float[] {x1, yT, z0}, new float[] {x1, yB, z0}, new float[] {x0, yB, z0}, f0, f1, f2, f3, 0.5f, 0.5f, 0.5f, 0.5f);
				m.quad(new float[] {x0, yT, z1}, new float[] {x1, yT, z1}, new float[] {x1, yB, z1}, new float[] {x0, yB, z1}, b0, b1, b2, b3, 0.5f, 0.5f, 0.5f, 0.5f);
				int top = shade(c, 1.1f), bot = shade(c, 0.65f), side = shade(c, 0.85f);
				if (!g.filled(x, y - 1)) {
					m.quad(new float[] {x0, yT, z0}, new float[] {x1, yT, z0}, new float[] {x1, yT, z1}, new float[] {x0, yT, z1}, top, top, top, top, 0.5f, 0.5f, 0.5f, 0.5f);
				}
				if (!g.filled(x, y + 1)) {
					m.quad(new float[] {x0, yB, z0}, new float[] {x1, yB, z0}, new float[] {x1, yB, z1}, new float[] {x0, yB, z1}, bot, bot, bot, bot, 0.5f, 0.5f, 0.5f, 0.5f);
				}
				if (!g.filled(x - 1, y)) {
					m.quad(new float[] {x0, yT, z0}, new float[] {x0, yB, z0}, new float[] {x0, yB, z1}, new float[] {x0, yT, z1}, side, side, side, side, 0.5f, 0.5f, 0.5f, 0.5f);
				}
				if (!g.filled(x + 1, y)) {
					m.quad(new float[] {x1, yT, z0}, new float[] {x1, yB, z0}, new float[] {x1, yB, z1}, new float[] {x1, yT, z1}, side, side, side, side, 0.5f, 0.5f, 0.5f, 0.5f);
				}
			}
		}
	}

	/** Gemiddelde kleur rond een hoekpunt (pixels links-boven van punt (x,y) t/m rechts-onder). */
	private static int corner(Grid g, int x, int y, int self) {
		int r = 0, gg = 0, b = 0, n = 0;
		for (int dy = 0; dy <= 1; dy++) {
			for (int dx = 0; dx <= 1; dx++) {
				int px = x + dx, py = y + dy;
				int c = g.filled(px, py) ? g.c[py * W + px] : 0;
				if (c != 0) {
					r += (c >> 16) & 255;
					gg += (c >> 8) & 255;
					b += c & 255;
					n++;
				}
			}
		}
		if (n == 0) {
			return self;
		}
		return rgb(r / n, gg / n, b / n);
	}

	private static int shade(int c, float k) {
		int r = Math.min(255, (int) (((c >> 16) & 255) * k));
		int gg = Math.min(255, (int) (((c >> 8) & 255) * k));
		int b = Math.min(255, (int) ((c & 255) * k));
		return rgb(r, gg, b);
	}

	// ---------- Astral: twee waaiers per kant (boven groot, onder klein) ----------
	private static void fan(Grid g, float ax, float ay, float a0, float a1, float R, int ribs, int ly,
			int memA, int memB, int ribC, int ribHi, boolean knobs) {
		double r0 = Math.toRadians(a0), r1 = Math.toRadians(a1);
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				float px = x + 0.5f - ax, py = y + 0.5f - ay;
				double ang = Math.atan2(py, px);
				if (ang < r0 || ang > r1) {
					continue;
				}
				float rad = (float) Math.hypot(px, py);
				double pos = (ang - r0) / (r1 - r0) * (ribs - 1);
				int k = (int) Math.min(ribs - 2, Math.floor(pos));
				float u = (float) (pos - k);
				float edge = R * (0.78f + 0.22f * (float) Math.pow(2 * u - 1, 2));
				if (rad > edge) {
					continue;
				}
				float kf = rad / R;
				int col = mix(memA, memB, kf * 0.9f);
				if (rad > edge - 1.3f) {
					col = mix(memB, ribHi, 0.85f); // lichte boogrand
				} else if (rad > edge - 2.6f) {
					col = mix(col, ribC, 0.55f);
				} else if (Math.abs(rad - 0.6f * edge) < 0.7f && u > 0.2f && u < 0.8f) {
					col = mix(memB, ribHi, 0.6f); // korte boogjes in het vel
				} else if (Math.abs(rad - 0.38f * edge) < 0.6f && u > 0.3f && u < 0.7f) {
					col = mix(memB, ribC, 0.7f);
				}
				g.set(x, y, col, ly);
			}
		}
		// ribben: dik, met oplichtende punt
		for (int i = 0; i < ribs; i++) {
			double a = r0 + (r1 - r0) * i / (ribs - 1);
			float len = R * 0.99f;
			float cs = (float) Math.cos(a), sn = (float) Math.sin(a);
			int steps = (int) (len * 3);
			for (int s = 0; s <= steps; s++) {
				float rr = len * s / steps;
				float f = rr / len;
				int col = f > 0.5f ? mix(ribC, ribHi, (f - 0.5f) / 0.5f) : mix(rgb(70, 36, 150), ribC, f / 0.5f);
				float x = ax + cs * rr, y = ay + sn * rr;
				g.set((int) x, (int) y, col, ly + 1);
				if (i == 0) {
					// tweede pixel naast de rib = dikkere rib
					g.set((int) (x + 0.9f * -sn), (int) (y + 0.9f * cs), mix(col, rgb(30, 14, 80), 0.25f), ly + 1);
				}
			}
			if (knobs) {
				float tx = ax + cs * len, ty = ay + sn * len;
				g.set((int) (tx + cs * 1.2f), (int) (ty + sn * 1.2f), ribHi, ly + 1);
			}
		}
	}

	static WingMesh astral() {
		return astralLike(rgb(22, 12, 66), rgb(70, 40, 150), rgb(166, 96, 246), rgb(255, 226, 255), rgb(22, 8, 60));
	}

	static WingMesh astralLike(int memA, int memB, int rib, int hi, int outlineC) {
		Grid g = new Grid();
		g.ps = 0.046f;
		g.th = 0.035f;
		g.smooth = true;
		// kleine onderste waaier (deel 1)
		g.curPart = 1;
		fan(g, 2, 24, 20, 100, 15, 6, 0, memA, memB, rib, hi, false);
		// grote bovenste waaier (deel 0), valt over de onderste
		g.curPart = 0;
		fan(g, 2, 15, -26, 56, 29, 9, 3, memA, memB, rib, hi, true);
		outline(g, outlineC, 0.6f);
		WingMesh m = toMesh(g);
		m.flapAmp = 0.2f;
		m.rollAmp = 0.34f;
		m.roll = 0.04f;
		return m;
	}

	private PixelWings() { }

	// ================= nieuwe, echt andere ontwerpen =================

	private static void ring(Grid g, float cx, float cy, float r, float thick, int col, int ly) {
		for (int y = (int) (cy - r - thick - 1); y <= cy + r + thick + 1; y++) {
			for (int x = (int) (cx - r - thick - 1); x <= cx + r + thick + 1; x++) {
				float d = (float) Math.hypot(x + 0.5f - cx, y + 0.5f - cy);
				if (Math.abs(d - r) <= thick / 2f) {
					g.set(x, y, col, ly);
				}
			}
		}
	}

	/** Kwal: koepels met lange golvende sliertjes. */
	static WingMesh jellyfish(int c0, int c1, int rim, int tent0, int tent1) {
		Grid g = fresh(0.05f, 0.04f);
		g.smooth = true;
		float[][] bells = {{26, 13, 14}, {13, 29, 9.5f}};
		for (int b = 0; b < bells.length; b++) {
			float cx = bells[b][0], cy = bells[b][1], R = bells[b][2];
			g.curPart = 0;
			for (int y = (int) (cy - R); y <= cy + 2; y++) {
				for (int x = (int) (cx - R); x <= cx + R; x++) {
					float dx = x + 0.5f - cx, dy = y + 0.5f - cy;
					float sc = (float) Math.sqrt(dx * dx + (dy * dy) / 0.8f);
					float scallop = dy > -1 ? (float) (Math.cos(dx * 1.1) * 1.4) : 0;
					if (sc <= R && dy <= 1.5f + scallop) {
						float t = sc / R;
						int col = mix(c0, c1, t * t);
						if (sc > R - 1.6f || dy > scallop - 0.5f) {
							col = rim;
						} else if (((x * 7 + y * 3) % 11) == 0) {
							col = mix(col, rim, 0.5f);
						}
						g.set(x, y, col, 0);
					}
				}
			}
			g.curPart = 2;
			int n = b == 0 ? 7 : 5;
			for (int k = 0; k < n; k++) {
				float bx = cx - R * 0.8f + (2f * R * 0.8f) * k / (n - 1);
				float len = (b == 0 ? 24 : 16) + (k % 3) * 3;
				float prevX = bx, prevY = cy + 1;
				for (int s = 1; s <= (int) len; s++) {
					float yy = cy + 1 + s;
					float xx = bx + (float) Math.sin(s * 0.45 + k * 1.3) * (1f + s * 0.07f);
					int col = mix(tent0, tent1, s / len);
					line(g, prevX, prevY, xx, yy, 1.0f, col, 1);
					prevX = xx;
					prevY = yy;
				}
			}
		}
		return toMesh(g);
	}

	private static void twig(Grid g, float x, float y, float ang, float len, int depth, int bark, int leaf1, int leaf2, int seed) {
		float x2 = x + (float) Math.cos(ang) * len, y2 = y + (float) Math.sin(ang) * len;
		line(g, x, y, x2, y2, 0.8f + depth * 0.55f, mix(bark, rgb(60, 36, 20), (4 - depth) * 0.12f), 0);
		if (depth <= 0 || len < 3.5f) {
			disc(g, x2, y2, 2.6f, ((seed * 7) % 3 == 0) ? leaf2 : leaf1, 1);
			disc(g, x2 + 1, y2 - 1, 1.1f, rgb(255, 255, 255), 2);
			return;
		}
		if (depth <= 2) {
			disc(g, x2, y2, 1.8f, ((seed * 5) % 2 == 0) ? leaf1 : leaf2, 1);
		}
		twig(g, x2, y2, ang - 0.55f, len * 0.74f, depth - 1, bark, leaf1, leaf2, seed * 3 + 1);
		twig(g, x2, y2, ang + 0.5f, len * 0.7f, depth - 1, bark, leaf1, leaf2, seed * 5 + 2);
	}

	/** Takken met bladeren en bloesem. */
	static WingMesh branches(int bark, int leaf1, int leaf2) {
		Grid g = fresh(0.05f, 0.04f);
		g.smooth = false;
		twig(g, 1, 16, (float) Math.toRadians(-60), 14, 4, bark, leaf1, leaf2, 1);
		twig(g, 1, 17, (float) Math.toRadians(-8), 15, 4, bark, leaf1, leaf2, 2);
		twig(g, 1, 18, (float) Math.toRadians(40), 12, 3, bark, leaf1, leaf2, 3);
		return toMesh(g);
	}

	private static void gear(Grid g, float cx, float cy, float R, int teeth, float rot, int metal, int dark, int gem, int ly) {
		for (int y = (int) (cy - R - 4); y <= cy + R + 4; y++) {
			for (int x = (int) (cx - R - 4); x <= cx + R + 4; x++) {
				float dx = x + 0.5f - cx, dy = y + 0.5f - cy;
				float r = (float) Math.hypot(dx, dy);
				float a = (float) Math.atan2(dy, dx);
				float tooth = Math.cos(teeth * (a - rot)) > -0.1 ? 3.2f : 0f;
				if (r > R + tooth) {
					continue;
				}
				boolean ringPart = r >= R * 0.72f;
				boolean hub = r <= R * 0.28f;
				boolean spoke = Math.cos(3 * (a - rot)) > 0.9f && r < R * 0.72f;
				if (!(ringPart || hub || spoke)) {
					continue;
				}
				int col = mix(metal, dark, (float) (0.5 + 0.5 * Math.sin((x - y) * 0.4)) * 0.35f + (r / (R + 4)) * 0.3f);
				if (hub && r <= R * 0.14f) {
					col = gem;
				} else if (hub && r >= R * 0.24f) {
					col = dark;
				}
				if (ringPart && r < R * 0.8f) {
					col = dark;
				}
				g.set(x, y, col, ly);
			}
		}
	}

	/** Tandwielen (steampunk). */
	static WingMesh gears(int metal, int dark, int gem) {
		Grid g1 = fresh(0.05f, 0.05f);
		gear(g1, 24, 17, 14, 12, 0f, metal, dark, gem, 0);
		Grid g2 = fresh(0.05f, 0.05f);
		gear(g2, 13, 34, 9, 9, 0.2f, mix(metal, rgb(255, 255, 255), 0.15f), dark, gem, 0);
		Grid g3 = fresh(0.05f, 0.05f);
		gear(g3, 38, 34, 7, 8, 0.1f, mix(metal, dark, 0.3f), dark, gem, 0);
		outline(g1, dark, 0.8f);
		outline(g2, dark, 0.8f);
		outline(g3, dark, 0.8f);
		WingMesh m = new WingMesh();
		addTo(m, g1, 0, 0f);
		addTo(m, g2, 1, 0.07f);
		addTo(m, g3, 2, 0.14f);
		m.roll = 0.05f;
		return m;
	}

	/** Pauw: waaier van pluimen met ogen. */
	static WingMesh peacock() {
		Grid g = fresh(0.05f, 0.04f);
		g.smooth = true;
		int n = 9;
		for (int k = 0; k < n; k++) {
			float ang = (float) Math.toRadians(-82 + k * (150f / (n - 1)));
			float len = 30 + (float) Math.sin(k * 1.7) * 4 + (k == 3 || k == 4 ? 5 : 0);
			g.curPart = k < 3 ? 0 : (k < 6 ? 1 : 2);
			float sx = 1, sy = 16;
			float ex = sx + (float) Math.cos(ang) * len, ey = sy + (float) Math.sin(ang) * len;
			line(g, sx, sy, ex, ey, 2.6f, rgb(44, 150, 110), 0);
			line(g, sx, sy, ex, ey, 1.0f, rgb(180, 240, 200), 1);
			float ox = ex + (float) Math.cos(ang) * 3, oy = ey + (float) Math.sin(ang) * 3;
			disc(g, ox, oy, 5.4f, rgb(40, 130, 70), 1);
			disc(g, ox, oy, 4.4f, rgb(230, 190, 60), 2);
			disc(g, ox, oy, 3.2f, rgb(30, 160, 200), 3);
			disc(g, ox, oy, 1.9f, rgb(20, 30, 120), 4);
			disc(g, ox - 0.4f, oy - 0.4f, 0.8f, rgb(140, 255, 255), 5);
		}
		outline(g, rgb(10, 50, 40), 0.5f);
		return toMesh(g);
	}

	/** Spinnenweb met dauwdruppels. */
	static WingMesh web(int silk, int silkDark, int dew) {
		Grid g = fresh(0.05f, 0.03f);
		int spokes = 7;
		float[] ax = new float[spokes];
		float[] ay = new float[spokes];
		for (int k = 0; k < spokes; k++) {
			float a = (float) Math.toRadians(-84 + k * 28);
			ax[k] = (float) Math.cos(a);
			ay[k] = (float) Math.sin(a);
			line(g, 1, 16, 1 + ax[k] * 45, 16 + ay[k] * 45, 1.6f, silk, 0);
		}
		for (int ringI = 1; ringI <= 6; ringI++) {
			float r = ringI * 7f;
			for (int k = 0; k < spokes - 1; k++) {
				float x0 = 1 + ax[k] * r, y0 = 16 + ay[k] * r, x1 = 1 + ax[k + 1] * r, y1 = 16 + ay[k + 1] * r;
				float mx = (x0 + x1) / 2f - (x1 - x0 + y1 - y0) * 0f, my = (y0 + y1) / 2f;
				float cxm = 1 + (mx - 1) * 0.95f, cym = 16 + (my - 16) * 0.95f;
				int col = mix(silk, silkDark, ringI / 7f);
				line(g, x0, y0, cxm, cym, 1.4f, col, 1);
				line(g, cxm, cym, x1, y1, 1.4f, col, 1);
				if ((ringI + k) % 3 == 0) {
					disc(g, cxm, cym, 1.3f, dew, 2);
				}
			}
		}
		return toMesh(g);
	}

	/** Zonnebloem. */
	static WingMesh sunflower() {
		Grid g1 = fresh(0.05f, 0.05f);
		sunflowerAt(g1, 25, 17, 7.5f, 7);
		Grid g2 = fresh(0.05f, 0.05f);
		sunflowerAt(g2, 14, 36, 5f, 6);
		outline(g1, rgb(120, 60, 0), 0.6f);
		outline(g2, rgb(120, 60, 0), 0.6f);
		WingMesh m = new WingMesh();
		addTo(m, g1, 0, 0f);
		addTo(m, g2, 1, 0.08f);
		m.roll = 0.1f;
		return m;
	}

	private static void sunflowerAt(Grid g, float cx, float cy, float core, int n) {
		for (int y = (int) (cy - core * 3); y <= cy + core * 3; y++) {
			for (int x = (int) (cx - core * 3); x <= cx + core * 3; x++) {
				float dx = x + 0.5f - cx, dy = y + 0.5f - cy;
				float r = (float) Math.hypot(dx, dy);
				float a = (float) Math.atan2(dy, dx);
				if (r <= core) {
					int col = ((x * 3 + y * 5) % 4 == 0) ? rgb(40, 20, 6) : rgb(96, 54, 16);
					if (r > core - 1.3f) {
						col = rgb(60, 30, 8);
					}
					g.set(x, y, col, 1);
				} else {
					float L = core + 1 + core * 1.25f * (float) Math.pow(Math.abs(Math.cos(n * a)), 0.55);
					if (r <= L) {
						int col = mix(rgb(255, 150, 0), rgb(255, 225, 40), (r - core) / (L - core + 0.01f));
						g.set(x, y, col, 0);
					}
				}
			}
		}
	}

	/** Zeepbellen. */
	static WingMesh bubbles() {
		Grid g = fresh(0.05f, 0.03f);
		g.smooth = false;
		float[][] b = {{22, 14, 12}, {12, 30, 8}, {34, 26, 9}, {40, 10, 6}, {28, 40, 5}, {6, 14, 5}, {44, 38, 4}, {20, 4, 3.5f}, {38, 44, 3}, {4, 42, 3}};
		for (int i = 0; i < b.length; i++) {
			g.curPart = i % 3;
			float hue = (i * 0.13f) % 1f;
			int col = java.awt.Color.HSBtoRGB(hue, 0.35f, 1f);
			ring(g, b[i][0], b[i][1], b[i][2], 1.4f, col, i % 4);
			int col2 = java.awt.Color.HSBtoRGB((hue + 0.35f) % 1f, 0.4f, 1f);
			float r = b[i][2];
			for (int y = 0; y < H; y++) {
				for (int x = 0; x < W; x++) {
					float dx = x + 0.5f - b[i][0], dy = y + 0.5f - b[i][1];
					float d = (float) Math.hypot(dx, dy);
					float a = (float) Math.atan2(dy, dx);
					if (Math.abs(d - r) <= 0.9f && a > 0.6f && a < 1.7f) {
						g.set(x, y, col2, i % 4 + 1);
					}
					if (Math.abs(d - r * 0.62f) <= 0.7f && a > -2.6f && a < -1.8f) {
						g.set(x, y, rgb(255, 255, 255), i % 4 + 1);
					}
				}
			}
		}
		return toMesh(g);
	}

	/** Twee paar vleugels boven elkaar (groot paar + kleiner paar eronder). */
	static WingMesh doubleBat(int mem, int memDark, int bone, int claw, int edge) {
		WingMesh m = bat(mem, memDark, bone, claw, edge);
		WingMesh s = bat(mix(mem, memDark, 0.25f), memDark, bone, claw, edge);
		float ang = -0.85f;
		float ca = (float) Math.cos(ang), sa = (float) Math.sin(ang);
		for (WingMesh.Quad q : s.quads) {
			WingMesh.Quad n = new WingMesh.Quad();
			for (int i = 0; i < 4; i++) {
				float x = q.p[i * 3] * 0.62f;
				float y = q.p[i * 3 + 1] * 0.62f;
				n.p[i * 3] = x * ca - y * sa;
				n.p[i * 3 + 1] = x * sa + y * ca;
				n.p[i * 3 + 2] = q.p[i * 3 + 2] * 0.62f + 0.03f;
				n.c[i] = q.c[i];
				n.uv[i * 2] = q.uv[i * 2];
				n.uv[i * 2 + 1] = q.uv[i * 2 + 1];
			}
			n.part = 1;
			m.quads.add(n);
		}
		return m;
	}
}
