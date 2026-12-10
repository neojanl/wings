package com.neojanl.wings.client;

import java.util.ArrayList;
import java.util.List;

/**
 * Een 3D-vleugel opgebouwd uit blokjes en vlakken (puur wiskunde, geen Minecraft-code).
 * Coordinaten: x = naar buiten, y = omhoog, z = naar achteren (weg van de rug), in blokken.
 */
public final class WingMesh {
	/** Een vierhoek met 4 hoekpunten, kleuren en uv's. */
	public static final class Quad {
		public final float[] p = new float[12];
		public final int[] c = new int[4];
		public final float[] uv = new float[8];
		/** Welk deel van de vleugel (voor een eigen flap): 0 of 1. */
		public int part;
	}

	int currentPart;
	/** Hoeveel de vleugel flapt (radialen). */
	public float flapAmp = 0.10f;
	/** Kanteling omhoog (radialen). */
	public float roll = 0.38f;

	public final List<Quad> quads = new ArrayList<>();
	public boolean useFeatherTexture;
	/** Lichtgevend: tekent altijd op volle helderheid. */
	public boolean glow;

	// ---------- kleuren ----------
	public static int rgb(int r, int g, int b) {
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}

	public static int mix(int a, int b, float t) {
		t = Math.max(0f, Math.min(1f, t));
		int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return rgb(r, g, bl);
	}

	// ---------- basis ----------
	void quad(float[] a, float[] b, float[] c, float[] d, int ca, int cb, int cc, int cd, float u0, float v0, float u1, float v1) {
		Quad q = new Quad();
		q.part = currentPart;
		float[][] pts = {a, b, c, d};
		for (int i = 0; i < 4; i++) {
			q.p[i * 3] = pts[i][0];
			q.p[i * 3 + 1] = pts[i][1];
			q.p[i * 3 + 2] = pts[i][2];
		}
		q.c[0] = ca;
		q.c[1] = cb;
		q.c[2] = cc;
		q.c[3] = cd;
		q.uv[0] = u0; q.uv[1] = v0;
		q.uv[2] = u1; q.uv[3] = v0;
		q.uv[4] = u1; q.uv[5] = v1;
		q.uv[6] = u0; q.uv[7] = v1;
		quads.add(q);
	}

	static float[] add(float[] a, float[] b, float k) {
		return new float[] {a[0] + b[0] * k, a[1] + b[1] * k, a[2] + b[2] * k};
	}

	static float[] sub(float[] a, float[] b) {
		return new float[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]};
	}

	static float[] cross(float[] a, float[] b) {
		return new float[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
	}

	static float len(float[] a) {
		return (float) Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
	}

	static float[] norm(float[] a) {
		float l = len(a);
		if (l < 1e-6f) {
			return new float[] {1, 0, 0};
		}
		return new float[] {a[0] / l, a[1] / l, a[2] / l};
	}

	static float[] v(float x, float y, float z) {
		return new float[] {x, y, z};
	}

	/**
	 * Een balkje (met verloop in breedte) van P naar Q. Dikte th. Kleuren cP -> cQ.
	 * uvAcross: true = breedte van de veer loopt over u (voor de veertextuur).
	 */
	void prism(float[] P, float[] Q, float w0, float w1, float th, int cP, int cQ, float vStart, float vEnd, boolean cap) {
		float[] d = norm(sub(Q, P));
		float[] s = cross(d, v(0, 0, 1));
		if (len(s) < 1e-3f) {
			s = v(1, 0, 0);
		}
		s = norm(s);
		float[] t = norm(cross(s, d));
		float[] ps1 = add(add(P, s, -w0 / 2), t, th / 2), ps2 = add(add(P, s, w0 / 2), t, th / 2);
		float[] ps3 = add(add(P, s, w0 / 2), t, -th / 2), ps4 = add(add(P, s, -w0 / 2), t, -th / 2);
		float[] qs1 = add(add(Q, s, -w1 / 2), t, th / 2), qs2 = add(add(Q, s, w1 / 2), t, th / 2);
		float[] qs3 = add(add(Q, s, w1 / 2), t, -th / 2), qs4 = add(add(Q, s, -w1 / 2), t, -th / 2);
		quad(ps1, ps2, qs2, qs1, cP, cP, cQ, cQ, 0f, vStart, 1f, vEnd);       // voorkant
		quad(ps3, ps4, qs4, qs3, cP, cP, cQ, cQ, 0f, vStart, 1f, vEnd);       // achterkant
		quad(ps4, ps1, qs1, qs4, cP, cP, cQ, cQ, 0f, vStart, 0.1f, vEnd);     // zijkant
		quad(ps2, ps3, qs3, qs2, cP, cP, cQ, cQ, 0.9f, vStart, 1f, vEnd);     // zijkant
		if (cap) {
			quad(qs4, qs1, qs2, qs3, cQ, cQ, cQ, cQ, 0f, vEnd, 1f, vEnd);
		}
	}

	/** Een vlakke driehoek (dubbelzijdig getekend). */
	void tri(float[] a, float[] b, float[] c, int ca, int cb, int cc) {
		quad(a, b, c, c, ca, cb, cc, cc, 0.5f, 0.5f, 0.5f, 0.5f);
	}

	// ---------- bouwen ----------
	static float[] bez(float[] p0, float[] p1, float[] p2, float[] p3, float t) {
		float u = 1 - t;
		float[] r = new float[3];
		for (int i = 0; i < 3; i++) {
			r[i] = u * u * u * p0[i] + 3 * u * u * t * p1[i] + 3 * u * t * t * p2[i] + t * t * t * p3[i];
		}
		return r;
	}

	/** Een veer: gebogen uit meerdere stukjes. phi = hoek vanaf recht-omlaag naar buiten (radialen). */
	void feather(float[] origin, float phi, float length, float width, float thick, int cBase, int cTip, float curl, int segs) {
		float[] s = origin.clone();
		float ang = phi;
		for (int i = 0; i < segs; i++) {
			float t0 = (float) i / segs;
			float t1 = (float) (i + 1) / segs;
			float a0 = ang;
			float a1 = ang + curl;
			float mid = (a0 + a1) / 2;
			float seg = length / segs;
			float[] e = v(s[0] + (float) Math.sin(mid) * seg, s[1] - (float) Math.cos(mid) * seg, s[2] + 0.004f * length);
			float w0 = width * taper(t0);
			float w1 = width * taper(t1);
			// breedte-richting staat loodrecht op de veer, in het vlak
			float[] p0 = v((float) Math.cos(a0), (float) Math.sin(a0), 0);
			float[] p1 = v((float) Math.cos(a1), (float) Math.sin(a1), 0);
			float[] t = v(0, 0, 1);
			float h = thick / 2;
			float[] s1 = add(add(s, p0, -w0 / 2), t, h), s2 = add(add(s, p0, w0 / 2), t, h);
			float[] s3 = add(add(s, p0, w0 / 2), t, -h), s4 = add(add(s, p0, -w0 / 2), t, -h);
			float[] e1 = add(add(e, p1, -w1 / 2), t, h), e2 = add(add(e, p1, w1 / 2), t, h);
			float[] e3 = add(add(e, p1, w1 / 2), t, -h), e4 = add(add(e, p1, -w1 / 2), t, -h);
			int cs = mix(cBase, cTip, t0);
			int ce = mix(cBase, cTip, t1);
			quad(s1, s2, e2, e1, cs, cs, ce, ce, 0f, t0, 1f, t1);
			quad(s3, s4, e4, e3, cs, cs, ce, ce, 0f, t0, 1f, t1);
			int dark = mix(cs, rgb(0, 0, 0), 0.3f);
			int darkE = mix(ce, rgb(0, 0, 0), 0.3f);
			quad(s4, s1, e1, e4, dark, dark, darkE, darkE, 0f, t0, 0.1f, t1);
			quad(s2, s3, e3, e2, dark, dark, darkE, darkE, 0.9f, t0, 1f, t1);
			if (i == segs - 1) {
				quad(e4, e1, e2, e3, darkE, darkE, darkE, darkE, 0.5f, 1f, 0.5f, 1f);
			}
			s = e;
			ang = a1;
		}
	}

	static float taper(float t) {
		return (float) Math.max(0.06, Math.sqrt(Math.max(0.0, 1.0 - Math.pow(t, 2.4))));
	}

	// ---------- vleugelsoorten ----------
	/** Veervleugel: boog (arm) met rijen veren die eronder hangen. */
	public static WingMesh feathered(int light, int dark, int armColor, int rows, int perRow, float lenScale) {
		WingMesh m = new WingMesh();
		m.useFeatherTexture = true;
		float[] p0 = v(0f, 0f, 0f), p1 = v(0.12f, 0.62f, 0.06f), p2 = v(0.75f, 0.82f, 0.12f), p3 = v(1.2f, 0.4f, 0.2f);
		for (int r = 0; r < rows; r++) {
			int n = perRow - r;
			float rowK = 1f - r * 0.17f;
			for (int i = 0; i < n; i++) {
				float t = (i + 0.5f) / n;
				float[] o = bez(p0, p1, p2, p3, t * 0.98f);
				o[1] -= r * 0.06f;
				o[2] += r * 0.04f + t * 0.02f + ((i & 1) == 0 ? 0.012f : 0f);
				float phi = (float) Math.toRadians(4 + 78 * Math.pow(t, 0.85));
				float len = (0.42f + 0.7f * (float) Math.pow(t, 1.1)) * rowK * lenScale;
				float width = (1.9f / n) * 1.9f + 0.03f * t;
				int cb = mix(light, rgb(255, 255, 255), 0.12f * (rows - 1 - r) / Math.max(1, rows - 1));
				int ct = mix(dark, light, r * 0.14f);
				m.feather(o, phi, len, width, 0.022f, cb, ct, (float) Math.toRadians(5.5), 3);
			}
		}
		// de arm zelf als dikke balk langs de boog
		float[] prev = bez(p0, p1, p2, p3, 0f);
		for (int i = 1; i <= 14; i++) {
			float[] cur = bez(p0, p1, p2, p3, i / 14f);
			float w = 0.075f * (1f - 0.55f * i / 14f);
			m.prism(prev, cur, w, w * 0.9f, 0.065f * (1f - 0.4f * i / 14f), mix(armColor, rgb(255, 255, 255), 0.3f), armColor, 0f, 1f, i == 14);
			prev = cur;
		}
		return m;
	}

	/** Vleermuisvleugel: botten met een vel ertussen. */
	public static WingMesh bat(int membrane, int membraneDark, int bone, int claw) {
		WingMesh m = new WingMesh();
		float[] S = v(0, 0, 0), E = v(0.40f, 0.52f, 0.03f), W = v(1.00f, 0.78f, 0.12f);
		float[][] F = {v(1.95f, 0.62f, 0.32f), v(1.90f, 0.12f, 0.34f), v(1.50f, -0.36f, 0.32f), v(0.95f, -0.66f, 0.26f)};
		float[] H = v(0.14f, -0.55f, 0.06f);
		int mem = membrane;
		int dk = membraneDark;
		// vel
		m.tri(E, W, F[0], mix(mem, bone, 0.25f), mix(mem, bone, 0.25f), mem);
		for (int i = 0; i < 4; i++) {
			float[] a = F[i];
			float[] b = i < 3 ? F[i + 1] : H;
			float[] mid = v((a[0] + b[0]) / 2 + (W[0] - (a[0] + b[0]) / 2) * 0.22f, (a[1] + b[1]) / 2 + (W[1] - (a[1] + b[1]) / 2) * 0.22f, (a[2] + b[2]) / 2 - 0.02f);
			int c1 = (i % 2 == 0) ? mem : mix(mem, dk, 0.5f);
			m.tri(W, a, mid, mix(mem, bone, 0.3f), dk, dk);
			m.tri(W, mid, b, mix(mem, bone, 0.3f), dk, c1);
		}
		m.tri(S, E, H, mix(mem, bone, 0.2f), mem, dk);
		m.tri(E, W, H, mem, mix(mem, bone, 0.3f), dk);
		// botten
		m.prism(S, E, 0.07f, 0.06f, 0.06f, bone, bone, 0, 1, true);
		m.prism(E, W, 0.06f, 0.05f, 0.055f, bone, bone, 0, 1, true);
		for (float[] f : F) {
			m.prism(W, f, 0.04f, 0.02f, 0.035f, bone, mix(bone, claw, 0.6f), 0, 1, true);
			float[] dir = norm(sub(f, W));
			m.prism(f, add(f, dir, 0.12f), 0.035f, 0.004f, 0.03f, claw, claw, 0, 1, true);
		}
		return m;
	}

	/** Vlindervleugel: bovenste en onderste lob met verloop, vlekken en randen. */
	public static WingMesh butterfly(int centre, int edge, int lower, int lowerEdge, int spot, int border) {
		WingMesh m = new WingMesh();
		lobe(m, v(0.7f, 0.46f, 0.04f), 0.72f, 0.46f, 0.3f, 0f, centre, edge, spot, border, new float[][] {{0.2f, 0.12f, 0.14f}, {-0.22f, 0.02f, 0.09f}, {0.4f, -0.1f, 0.12f}});
		lobe(m, v(0.5f, -0.42f, 0.1f), 0.5f, 0.44f, -0.5f, 0.02f, lower, lowerEdge, spot, border, new float[][] {{0.08f, -0.05f, 0.13f}, {-0.12f, 0.06f, 0.09f}});
		return m;
	}

	private static void lobe(WingMesh m, float[] c, float a, float b, float rot, float zOff, int cc, int ce, int spot, int border, float[][] spots) {
		int n = 28;
		float[] centre = v(c[0], c[1], c[2] + zOff);
		float[] attach = v(0, 0, 0);
		float[] prev = null;
		float[] first = null;
		float cr = (float) Math.cos(rot), sr = (float) Math.sin(rot);
		for (int i = 0; i <= n; i++) {
			float ang = (float) (i * 2 * Math.PI / n);
			float ex = a * (float) Math.cos(ang), ey = b * (float) Math.sin(ang);
			float[] p = v(c[0] + ex * cr - ey * sr, c[1] + ex * sr + ey * cr, c[2] + zOff + 0.05f * (float) Math.hypot(ex, ey) / Math.max(a, b));
			if (prev != null) {
				m.tri(centre, prev, p, cc, ce, ce);
				m.prism(prev, p, 0.035f, 0.035f, 0.03f, border, border, 0, 1, false);
			}
			prev = p;
			if (first == null) {
				first = p;
			}
		}
		// dichtbij het lichaam: de aanhechting
		m.tri(attach, v(c[0] - a * 0.55f * cr, c[1] - a * 0.55f * sr, c[2] + zOff), centre, mix(cc, border, 0.5f), cc, cc);
		for (float[] s : spots) {
			float[] sc = v(c[0] + s[0] * 1.2f, c[1] + s[1] * 1.2f, c[2] + zOff + 0.012f);
			float r = s[2] * 0.5f;
			for (int i = 0; i < 12; i++) {
				float a0 = (float) (i * 2 * Math.PI / 12), a1 = (float) ((i + 1) * 2 * Math.PI / 12);
				m.tri(sc, v(sc[0] + r * (float) Math.cos(a0), sc[1] + r * (float) Math.sin(a0), sc[2]), v(sc[0] + r * (float) Math.cos(a1), sc[1] + r * (float) Math.sin(a1), sc[2]), spot, mix(spot, border, 0.5f), mix(spot, border, 0.5f));
			}
		}
		// aders
		for (int i = 0; i < 5; i++) {
			float ang = (float) (rot + (i - 2) * 0.5);
			float[] tip = v(c[0] + (float) Math.cos(ang) * a * 0.9f, c[1] + (float) Math.sin(ang) * b * 0.9f, c[2] + zOff + 0.018f);
			m.prism(attach, tip, 0.016f, 0.008f, 0.012f, mix(border, cc, 0.4f), mix(border, ce, 0.4f), 0, 1, false);
		}
	}

	// ---------- stijlen ----------
	public static WingMesh forId(String id) {
		WingMesh m = build(id);
		if (m != null) {
			switch (id) {
				case "astral": case "ice": case "fire": case "golden": case "ender": case "demon": case "phoenix": case "magic":
				case "valkyrie": case "shadow": case "tech": case "icedragon": case "mech": case "warden": case "pixie": case "butterfly":
					m.glow = true;
					break;
				default:
					break;
			}
		}
		return m;
	}

	private static WingMesh build(String id) {
		switch (id) {
			case "ender": return PixelWings.bat(rgb(62, 22, 112), rgb(14, 6, 30), rgb(120, 50, 200), rgb(235, 160, 255), rgb(190, 80, 255));
			case "demon": return PixelWings.bat(rgb(190, 20, 30), rgb(50, 2, 8), rgb(40, 12, 16), rgb(255, 110, 70), rgb(255, 50, 40));
			case "wither": return PixelWings.bat(rgb(34, 34, 40), rgb(10, 10, 12), rgb(80, 80, 90), rgb(160, 160, 172), rgb(60, 60, 70));
			case "icedragon": return PixelWings.feathers(rgb(190, 238, 255), rgb(30, 120, 225), rgb(120, 200, 250), 4, 12, 1.05f, rgb(120, 220, 255));
			case "phoenix": return PixelWings.feathers(rgb(255, 224, 70), rgb(205, 28, 8), rgb(250, 120, 20), 4, 12, 1.1f, rgb(255, 80, 20));
			case "magic": return PixelWings.feathers(rgb(236, 150, 255), rgb(96, 18, 186), rgb(170, 70, 235), 4, 12, 1.05f, rgb(210, 90, 255));
			case "valkyrie": return PixelWings.feathers(rgb(255, 240, 150), rgb(215, 140, 24), rgb(250, 205, 60), 4, 12, 1.1f, rgb(255, 190, 40));
			case "shadow": return PixelWings.bat(rgb(72, 26, 120), rgb(14, 4, 30), rgb(110, 50, 170), rgb(200, 130, 255), rgb(150, 60, 230));
			case "tech": return PixelWings.bat(rgb(36, 30, 60), rgb(10, 8, 20), rgb(40, 220, 250), rgb(255, 80, 230), rgb(40, 230, 255));
			case "nature": return PixelWings.butterfly(rgb(100, 200, 90), rgb(40, 130, 56), rgb(120, 210, 100), rgb(50, 140, 64), rgb(255, 150, 190), rgb(28, 84, 36), rgb(255, 110, 170));
			case "butterfly": return PixelWings.butterfly(rgb(70, 160, 255), rgb(60, 40, 220), rgb(70, 210, 255), rgb(50, 100, 235), rgb(200, 240, 255), rgb(12, 16, 60), 0);
			default: break;
		}
		switch (id) {
			case "astral": return PixelWings.astral();
			case "angel": return PixelWings.feathers(rgb(250, 251, 255), rgb(150, 164, 200), rgb(215, 222, 240), 4, 12, 1.05f, rgb(190, 205, 235));
			case "double_angel": return feathered(rgb(250, 250, 255), rgb(150, 166, 204), rgb(200, 210, 232), 5, 13, 1.05f);
			case "golden": return feathered(rgb(255, 238, 150), rgb(196, 128, 28), rgb(235, 190, 60), 4, 12, 0.95f);
			case "ice": return feathered(rgb(236, 252, 255), rgb(56, 156, 228), rgb(150, 215, 245), 4, 12, 0.95f);
			case "candy": return feathered(rgb(255, 255, 255), rgb(222, 32, 50), rgb(230, 40, 55), 4, 12, 0.95f);
			case "emerald": return feathered(rgb(150, 250, 186), rgb(14, 122, 68), rgb(40, 170, 100), 4, 12, 0.95f);
			case "fire": return feathered(rgb(255, 238, 112), rgb(226, 44, 10), rgb(240, 130, 30), 4, 12, 0.95f);
			case "gothic": return bat(rgb(46, 36, 64), rgb(14, 10, 22), rgb(100, 86, 130), rgb(180, 170, 200));
			case "crimson_bat": return bat(rgb(176, 28, 60), rgb(70, 8, 26), rgb(86, 16, 36), rgb(230, 190, 190));
			case "mech": return bat(rgb(74, 66, 98), rgb(26, 22, 40), rgb(170, 78, 222), rgb(255, 140, 255));
			case "warden": return bat(rgb(14, 64, 74), rgb(4, 20, 26), rgb(40, 215, 205), rgb(160, 255, 240));
			case "undead": return bat(rgb(96, 56, 160), rgb(34, 18, 64), rgb(56, 36, 96), rgb(200, 160, 250));
			case "monarch": return butterfly(rgb(255, 150, 30), rgb(238, 112, 18), rgb(240, 120, 20), rgb(220, 96, 10), rgb(255, 252, 238), rgb(30, 18, 10));
			case "pixie": return butterfly(rgb(255, 240, 210), rgb(250, 206, 150), rgb(252, 215, 165), rgb(240, 190, 130), rgb(255, 255, 255), rgb(196, 146, 90));
			case "moth": return butterfly(rgb(182, 152, 112), rgb(132, 102, 72), rgb(150, 120, 86), rgb(110, 84, 58), rgb(228, 208, 172), rgb(74, 54, 38));
			case "holly": return butterfly(rgb(224, 34, 50), rgb(160, 14, 32), rgb(34, 140, 66), rgb(18, 96, 44), rgb(255, 218, 84), rgb(250, 250, 250));
			default: return null;
		}
	}
}
