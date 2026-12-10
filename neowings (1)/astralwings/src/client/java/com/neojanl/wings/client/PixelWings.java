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
	static WingMesh feathers(int light, int dark, int arm, int rows, int perRow, float lenScale, int accent) {
		Grid g = new Grid();
		float[][] bz = {{1, SHOULDER_Y}, {3, 4}, {26, 0}, {47, 12}};
		for (int r = 0; r < rows; r++) {
			int n = perRow - r;
			float rowK = 1f - 0.2f * r;
			for (int i = 0; i < n; i++) {
				float t = (i + 0.5f + (r % 2 == 0 ? 0f : 0.25f)) / n;
				float[] o = bez(bz, Math.min(0.99f, t * 0.97f + 0.01f));
				float phi = (float) Math.toRadians(2 + 82 * Math.pow(t, 0.9));
				float len = (9 + 19 * (float) Math.pow(t, 1.05)) * rowK * lenScale;
				float hw = 1.3f + 1.0f * t;
				float dx = (float) Math.sin(phi), dy = (float) Math.cos(phi);
				float px = -dy, py = dx; // loodrecht
				// een beetje ombuigen naar buiten
				for (int yy = 0; yy < H; yy++) {
					for (int xx = 0; xx < W; xx++) {
						float rx = xx + 0.5f - o[0], ry = yy + 0.5f - o[1];
						float along = rx * dx + ry * dy;
						if (along < -1f || along > len) {
							continue;
						}
						float u = Math.max(0f, along / len);
						float side = rx * px + ry * py;
						float w = hw * (float) Math.sqrt(Math.max(0.0, 1.0 - Math.pow(u, 2.6)));
						if (Math.abs(side) > Math.max(w, 0.3f)) {
							continue;
						}
						int base = mix(light, rgb(255, 255, 255), 0.18f * (rows - 1 - r) / Math.max(1, rows - 1));
						int tip = mix(dark, accent, (float) Math.pow(u, 3) * 0.7f);
						int col = mix(base, tip, (float) Math.pow(u, 0.8));
						if (Math.abs(side) < 0.55f) {
							col = mix(col, rgb(255, 255, 255), 0.22f); // schacht
						} else if (Math.abs(side) > w - 0.7f) {
							col = mix(col, dark, 0.45f); // rand
						}
						g.set(xx, yy, col, r);
					}
				}
			}
		}
		// arm bovenop
		float[] prev = bez(bz, 0);
		for (int i = 1; i <= 24; i++) {
			float[] cur = bez(bz, i / 24f);
			line(g, prev[0], prev[1], cur[0], cur[1], 3.2f - 1.4f * i / 24f, mix(arm, rgb(255, 255, 255), 0.25f), rows);
			prev = cur;
		}
		outline(g, dark, 0.5f);
		return toMesh(g);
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
		m.useFeatherTexture = false;
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				int c = g.c[y * W + x];
				if (c == 0) {
					continue;
				}
				float x0 = x * PS, x1 = (x + 1) * PS;
				float yT = (SHOULDER_Y - y) * PS, yB = (SHOULDER_Y - y - 1) * PS;
				m.currentPart = g.part[y * W + x];
				float z0 = g.layer[y * W + x] * 0.012f;
				float z1 = z0 + TH;
				int cFront = shade(c, 0.8f), cBack = shade(c, 1.0f);
				m.quad(new float[] {x0, yT, z0}, new float[] {x1, yT, z0}, new float[] {x1, yB, z0}, new float[] {x0, yB, z0}, cFront, cFront, cFront, cFront, 0.5f, 0.5f, 0.5f, 0.5f);
				m.quad(new float[] {x0, yT, z1}, new float[] {x1, yT, z1}, new float[] {x1, yB, z1}, new float[] {x0, yB, z1}, cBack, cBack, cBack, cBack, 0.5f, 0.5f, 0.5f, 0.5f);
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
		return m;
	}

	private static int shade(int c, float k) {
		int r = Math.min(255, (int) (((c >> 16) & 255) * k));
		int gg = Math.min(255, (int) (((c >> 8) & 255) * k));
		int b = Math.min(255, (int) ((c & 255) * k));
		return rgb(r, gg, b);
	}

	// ---------- Astral: twee waaiers per kant (boven groot, onder klein) ----------
	private static void fan(Grid g, float ax, float ay, float a0, float a1, float R, int ribs, int ly,
			int memA, int memB, int ribC, int ribHi, boolean topKnobs) {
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
				float edge = R * (0.80f + 0.20f * (float) Math.pow(2 * u - 1, 2)) * (0.92f + 0.08f * (float) Math.sin((k + u) * 1.3));
				if (rad > edge) {
					continue;
				}
				float kf = rad / R;
				int col = mix(memA, memB, kf * 0.8f + ((x + y) % 3 == 0 ? 0.12f : 0f));
				g.set(x, y, col, ly);
			}
		}
		// ribben
		for (int i = 0; i < ribs; i++) {
			double a = r0 + (r1 - r0) * i / (ribs - 1);
			float len = R * (i == 0 ? 0.98f : 0.92f);
			float cs = (float) Math.cos(a), sn = (float) Math.sin(a);
			int steps = (int) (len * 2);
			for (int s = 0; s <= steps; s++) {
				float rr = len * s / steps;
				float x = ax + cs * rr, y = ay + sn * rr;
				float f = rr / len;
				int col = f > 0.55f ? mix(ribC, ribHi, (f - 0.55f) / 0.45f) : mix(mix(ribC, rgb(30, 14, 70), 0.3f), ribC, f / 0.55f);
				g.set((int) x, (int) y, col, ly + 1);
				if (i == 0) {
					g.set((int) x, (int) y - (sn < 0 ? 0 : 0), mix(col, rgb(255, 255, 255), 0.4f), ly + 1);
				}
			}
			if (topKnobs && i % 2 == 0) {
				float tx = ax + cs * len, ty = ay + sn * len;
				for (int k = 1; k <= 2; k++) {
					g.set((int) (tx + cs * k), (int) (ty + sn * k), ribHi, ly + 1);
				}
			}
		}
	}

	static WingMesh astral() {
		Grid g = new Grid();
		int memA = rgb(24, 16, 66), memB = rgb(74, 44, 150);
		int rib = rgb(152, 82, 232), hi = rgb(252, 214, 255);
		// onderste waaier (deel 1)
		g.curPart = 1;
		fan(g, 3, 27, 18, 98, 17, 6, 0, memA, memB, rib, hi, false);
		// bovenste waaier (deel 0), valt over de onderste
		g.curPart = 0;
		fan(g, 2, 16, -24, 52, 33, 8, 3, memA, memB, rib, hi, true);
		// witte rand langs de bovenkant
		for (int x = 2; x < 34; x++) {
			double a = Math.toRadians(-24);
			int yy = (int) (16 + Math.tan(a) * (x - 2));
			g.set(x, yy, rgb(255, 240, 255), 5);
		}
		outline(g, rgb(20, 8, 50), 0.55f);
		WingMesh m = toMesh(g);
		m.flapAmp = 0.12f;
		m.roll = 0.04f;
		return m;
	}

	private PixelWings() { }
}
