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
		/** Positie langs een bliksemschicht (0..1+), voor de stromende kleuren. */
		public final float[] fl = new float[4];
	}

	int currentPart;
	/** Hoeveel de vleugel flapt (radialen). */
	public float flapAmp = 0.15f;
	/** Hoe ver de vleugel op en neer slaat (radialen). */
	public float rollAmp = 0.28f;
	/** Vaste kanteling per deel (voor schuine, overlappende vleugels). */
	public final float[] partRoll = new float[3];
	/** Animatie: snelheid, tijdverschil per deel, basisstand van de flap. */
	public float speed = 0.3f;
	public float phase = 1.1f;
	public float flapBase = 0.30f;
	/** Golfbeweging: de tip loopt achter op de schouder. */
	public float wave = 0.20f;
	public float waveK = 2.4f;
	/** Bolling: de vleugel buigt naar achteren. */
	public float curl = 0.12f;
	/** Kanteling omhoog (radialen). */
	public float roll = 0.38f;

	public final List<Quad> quads = new ArrayList<>();
	public boolean useFeatherTexture;
	/** Lichtgevend: tekent altijd op volle helderheid. */
	public boolean glow;
	/** Kleuren stromen door de vleugel (bliksem). */
	public boolean flowing;
	/** Knik in de vleugel: draaipunt en hoek per deel. */
	public final float[] pivX = new float[3];
	public final float[] pivY = new float[3];
	public final float[] foldBase = new float[3];
	public final float[] foldAmp = new float[3];
	public final float[] foldSpan = new float[3];

	// ---------- platte arrays voor snel tekenen ----------
	public float[] fP;
	public int[] fC;
	public float[] fUV;
	public byte[] fPart;
	public float[] fFL;
	public int nQ;

	/** Zet alle vlakken in platte arrays (veel sneller dan objecten doorlopen). */
	public void flatten() {
		nQ = quads.size();
		fP = new float[nQ * 12];
		fC = new int[nQ * 4];
		fUV = new float[nQ * 8];
		fPart = new byte[nQ];
		fFL = new float[nQ * 4];
		for (int i = 0; i < nQ; i++) {
			Quad q = quads.get(i);
			System.arraycopy(q.p, 0, fP, i * 12, 12);
			System.arraycopy(q.c, 0, fC, i * 4, 4);
			System.arraycopy(q.uv, 0, fUV, i * 8, 8);
			System.arraycopy(q.fl, 0, fFL, i * 4, 4);
			fPart[i] = (byte) q.part;
		}
	}

	private static final java.util.concurrent.ConcurrentHashMap<String, WingMesh> CACHE = new java.util.concurrent.ConcurrentHashMap<>();

	/** Gebouwd en klaar om te tekenen; wordt maar een keer gemaakt. */
	public static WingMesh cached(String id) {
		WingMesh m = CACHE.get(id);
		if (m == null) {
			m = forId(id);
			if (m == null) {
				return null;
			}
			m.flatten();
			WingMesh old = CACHE.putIfAbsent(id, m);
			if (old != null) {
				m = old;
			}
		}
		return m;
	}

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
			shrinkAndThicken(m);
			snapToBody(m);
			tune(m, id);
			switch (id) {
				case "love": case "moon": case "bee": case "rainbow": case "dragonfly": case "fairy": case "blades": case "crystal": case "monarch": case "astral": case "christmas": case "celestial": case "eclipse": case "aurora": case "storm": case "cosmos": case "sunset": case "inferno": case "frost": case "ice": case "fire": case "golden": case "ender": case "demon": case "phoenix": case "magic":
				case "vuurdraak": case "nachtbat": case "demonisch": case "vlinder": case "kwal": case "pauw": case "web": case "bellen": case "tandwiel": case "draak": case "zonnebloem": case "valkyrie": case "shadow": case "tech": case "icedragon": case "mech": case "warden": case "pixie": case "butterfly":
					m.glow = true;
					break;
				default:
					break;
			}
		}
		return m;
	}

	/**
	 * Maakt een klein plaatje (iw x ih, ARGB, 0 = leeg) van een vleugel, van achter gezien, voor het menu.
	 */
	public int[] icon(int iw, int ih) {
		float minX = 1e9f, maxX = -1e9f, minY = 1e9f, maxY = -1e9f;
		for (Quad q : quads) {
			if (!isFace(q)) {
				continue;
			}
			float rl = roll + partRoll[q.part];
			float cr = (float) Math.cos(rl), sr = (float) Math.sin(rl);
			for (int i = 0; i < 4; i++) {
				float x = q.p[i * 3] * cr - q.p[i * 3 + 1] * sr;
				float y = q.p[i * 3] * sr + q.p[i * 3 + 1] * cr;
				minX = Math.min(minX, x);
				maxX = Math.max(maxX, x);
				minY = Math.min(minY, y);
				maxY = Math.max(maxY, y);
			}
		}
		int[] out = new int[iw * ih];
		if (maxX <= minX || maxY <= minY) {
			return out;
		}
		float s = Math.min(iw / (maxX - minX), ih / (maxY - minY));
		float[] zmax = new float[iw * ih];
		java.util.Arrays.fill(zmax, -1e9f);
		for (int pass = 0; pass < 2; pass++) {
			long[] sum = new long[iw * ih * 3];
			int[] cnt = new int[iw * ih];
			for (Quad q : quads) {
				if (!isFace(q)) {
					continue;
				}
				float rl = roll + partRoll[q.part];
				float cr = (float) Math.cos(rl), sr = (float) Math.sin(rl);
				float qx0 = 1e9f, qx1 = -1e9f, qy0 = 1e9f, qy1 = -1e9f;
				for (int i = 0; i < 4; i++) {
					float x = q.p[i * 3] * cr - q.p[i * 3 + 1] * sr;
					float y = q.p[i * 3] * sr + q.p[i * 3 + 1] * cr;
					qx0 = Math.min(qx0, x);
					qx1 = Math.max(qx1, x);
					qy0 = Math.min(qy0, y);
					qy1 = Math.max(qy1, y);
				}
				float z = q.p[2];
				int cx0 = (int) Math.floor((qx0 - minX) * s), cx1 = (int) Math.floor((qx1 - minX) * s - 1e-4f);
				int cy0 = (int) Math.floor((maxY - qy1) * s), cy1 = (int) Math.floor((maxY - qy0) * s - 1e-4f);
				cx1 = Math.max(cx0, cx1);
				cy1 = Math.max(cy0, cy1);
				for (int cy = Math.max(0, cy0); cy <= Math.min(ih - 1, cy1); cy++) {
					for (int cx = Math.max(0, cx0); cx <= Math.min(iw - 1, cx1); cx++) {
						int idx = cy * iw + cx;
						if (pass == 0) {
							zmax[idx] = Math.max(zmax[idx], z);
						} else if (z >= zmax[idx] - 0.03f) {
							int c = q.c[0];
							sum[idx * 3] += (c >> 16) & 255;
							sum[idx * 3 + 1] += (c >> 8) & 255;
							sum[idx * 3 + 2] += c & 255;
							cnt[idx]++;
						}
					}
				}
			}
			if (pass == 1) {
				for (int i = 0; i < iw * ih; i++) {
					if (cnt[i] > 0) {
						out[i] = 0xFF000000 | ((int) (sum[i * 3] / cnt[i]) << 16) | ((int) (sum[i * 3 + 1] / cnt[i]) << 8) | (int) (sum[i * 3 + 2] / cnt[i]);
					}
				}
			}
		}
		return out;
	}

	private static boolean isFace(Quad q) {
		return Math.abs(q.p[2] - q.p[5]) < 1e-4f && Math.abs(q.p[2] - q.p[8]) < 1e-4f && Math.abs(q.p[2] - q.p[11]) < 1e-4f;
	}

	/** Maximale lengte van een vleugel (in blokken) en extra dikte. */
	static void shrinkAndThicken(WingMesh m) {
		float len = 0f;
		for (Quad q : m.quads) {
			for (int i = 0; i < 4; i++) {
				len = Math.max(len, (float) Math.hypot(q.p[i * 3], q.p[i * 3 + 1]));
			}
		}
		float s = len > 1.55f ? 1.55f / len : 1f;
		float y0 = 1e9f, y1 = -1e9f;
		for (Quad q : m.quads) {
			for (int i = 0; i < 4; i++) {
				y0 = Math.min(y0, q.p[i * 3 + 1] * s);
				y1 = Math.max(y1, q.p[i * 3 + 1] * s);
			}
		}
		float h = y1 - y0;
		float ys = 1f, xs = 1f;
		if (h < 1.0f && h > 0.05f) {
			// smalle (lange dunne) vleugels voller maken
			ys = Math.min(1.8f, 1.15f / h);
			xs = 0.92f;
		}
		for (Quad q : m.quads) {
			for (int i = 0; i < 4; i++) {
				q.p[i * 3] *= s * xs;
				q.p[i * 3 + 1] *= s * ys;
				q.p[i * 3 + 2] *= 1.5f;
			}
		}
	}

	/** Schuift de vleugel naar de rug toe, zodat er geen stuk lucht tussen je skin en de vleugel zit. */
	static void snapToBody(WingMesh m) {
		float minX = 1e9f;
		for (Quad q : m.quads) {
			for (int i = 0; i < 4; i++) {
				minX = Math.min(minX, q.p[i * 3]);
			}
		}
		if (minX > 0.04f && minX < 1e8f) {
			float d = minX - 0.02f;
			for (Quad q : m.quads) {
				for (int i = 0; i < 4; i++) {
					q.p[i * 3] -= d;
				}
			}
		}
	}

	/** Eigen animatie per vleugel: snelheid, verschil per deel, op-en-neer, flap, hangstand. */
	private static void tune(WingMesh m, String id) {
		float speed = m.speed, phase = m.phase, rollAmp = m.rollAmp, flapAmp = m.flapAmp, droop = 0f, flapBase = m.flapBase;
		switch (id) {
			case "angel": case "valkyrie": case "celestial": speed = 0.14f; phase = 0.6f; rollAmp = 0.36f; flapAmp = 0.12f; break;
			case "swan": speed = 0.10f; phase = 0.5f; rollAmp = 0.10f; flapAmp = 0.10f; droop = -0.55f; break;
			case "raven": speed = 0.12f; phase = 0.5f; rollAmp = 0.12f; flapAmp = 0.12f; droop = -0.45f; break;
			case "icedragon": case "magic": speed = 0.20f; phase = 0.8f; rollAmp = 0.30f; flapAmp = 0.15f; break;
			case "phoenix": case "sunset": speed = 0.38f; phase = 0.6f; rollAmp = 0.42f; flapAmp = 0.22f; droop = 0.05f; break;
			case "christmas": speed = 0.18f; phase = 1.0f; rollAmp = 0.30f; flapAmp = 0.14f; break;
			case "aurora": case "cosmos": speed = 0.16f; phase = 1.6f; rollAmp = 0.30f; flapAmp = 0.16f; break;
			case "eclipse": case "storm": speed = 0.30f; phase = 0.9f; rollAmp = 0.38f; flapAmp = 0.2f; break;
			case "sakura": speed = 0.22f; phase = 1.4f; rollAmp = 0.26f; flapAmp = 0.2f; droop = -0.12f; break;
			case "blades": speed = 0.32f; phase = 0.8f; rollAmp = 0.28f; flapAmp = 0.14f; droop = -0.35f; break;
			case "crystal": speed = 0.10f; phase = 0.8f; rollAmp = 0.22f; flapAmp = 0.10f; droop = -0.2f; break;
			case "ribbon": speed = 0.20f; phase = 1.4f; rollAmp = 0.30f; flapAmp = 0.25f; droop = -0.1f; break;
			case "kwal": speed = 0.14f; phase = 1.6f; rollAmp = 0.22f; flapAmp = 0.10f; droop = -0.1f; break;
			case "takken": speed = 0.12f; phase = 0.9f; rollAmp = 0.18f; flapAmp = 0.08f; break;
			case "tandwiel": speed = 0.10f; phase = 1.2f; rollAmp = 0.12f; flapAmp = 0.08f; break;
			case "pauw": speed = 0.14f; phase = 0.8f; rollAmp = 0.24f; flapAmp = 0.10f; break;
			case "web": speed = 0.10f; phase = 0.5f; rollAmp = 0.08f; flapAmp = 0.06f; droop = -0.2f; break;
			case "zonnebloem": speed = 0.12f; phase = 1.0f; rollAmp = 0.22f; flapAmp = 0.12f; break;
			case "bellen": speed = 0.08f; phase = 2.0f; rollAmp = 0.28f; flapAmp = 0.14f; break;
			case "draak": speed = 0.28f; phase = 0.0f; rollAmp = 0.7f; flapAmp = 0.18f; droop = -0.2f; break;
			case "wither": speed = 0.18f; phase = 0.9f; rollAmp = 0.30f; flapAmp = 0.12f; break;
			case "frost": speed = 0.12f; phase = 1.2f; rollAmp = 0.20f; flapAmp = 0.10f; droop = -0.1f; break;
			case "tech": speed = 0.45f; phase = 0.7f; rollAmp = 0.22f; flapAmp = 0.10f; break;
			case "inferno": speed = 0.5f; phase = 0.6f; rollAmp = 0.30f; flapAmp = 0.18f; droop = 0.25f; break;
			case "love": speed = 0.26f; phase = 1.6f; rollAmp = 0.34f; flapAmp = 0.15f; break;
			case "moon": speed = 0.12f; phase = 1.0f; rollAmp = 0.28f; flapAmp = 0.12f; break;
			case "bee": speed = 0.95f; phase = 1.2f; rollAmp = 0.14f; flapAmp = 0.30f; break;
			case "autumn": speed = 0.16f; phase = 0.8f; rollAmp = 0.18f; flapAmp = 0.22f; droop = -0.3f; break;
			case "rainbow": speed = 0.22f; phase = 1.3f; rollAmp = 0.34f; flapAmp = 0.16f; break;
			case "dragonfly": speed = 1.1f; phase = 1.0f; rollAmp = 0.16f; flapAmp = 0.28f; break;
			case "fairy": speed = 0.55f; phase = 1.0f; rollAmp = 0.22f; flapAmp = 0.30f; break;
			case "butterfly": case "nature": case "monarch": speed = 0.42f; phase = 0.0f; rollAmp = 0.06f; flapAmp = 0.50f; flapBase = 0.62f; break;
			default: break;
		}
		float[] mo = MOTION.get(id);
		if (mo != null) {
			speed = mo[0];
			phase = mo[1];
			rollAmp = mo[2];
			droop = mo[3];
			flapBase = mo[4];
			flapAmp = mo[5];
			m.wave = mo[6];
			m.waveK = mo[7];
		}
		m.speed = speed;
		m.phase = phase;
		m.rollAmp = rollAmp;
		m.flapAmp = flapAmp;
		m.flapBase = flapBase;
		if (id.equals("draak") || id.equals("vuurdraak") || id.equals("nachtbat") || id.equals("demonisch")) {
			m.curl = 0.05f;
		}
		// zwaartepunt van de vleugel op de gewenste hoek boven de horizontaal zetten
		float sx = 0f, sy = 0f;
		int n = 0;
		for (Quad q : m.quads) {
			float cr = (float) Math.cos(m.partRoll[q.part]), sr = (float) Math.sin(m.partRoll[q.part]);
			for (int i = 0; i < 4; i++) {
				float x = q.p[i * 3], y = q.p[i * 3 + 1];
				sx += x * cr - y * sr;
				sy += x * sr + y * cr;
				n++;
			}
		}
		float theta = n == 0 ? 0f : (float) Math.atan2(sy / n, Math.max(0.05f, sx / n));
		m.roll = Math.max(-0.9f, Math.min(0.9f, droop - theta));
		if (id.equals("draak") || id.equals("vuurdraak") || id.equals("nachtbat") || id.equals("demonisch")) {
			float maxX = 0f;
			for (Quad q : m.quads) {
				if (q.part == 0) {
					for (int i = 0; i < 4; i++) {
						maxX = Math.max(maxX, q.p[i * 3]);
					}
				}
			}
			float wx = maxX * 0.48f;
			float wy = -1e9f;
			for (Quad q : m.quads) {
				if (q.part == 0) {
					for (int i = 0; i < 4; i++) {
						if (Math.abs(q.p[i * 3] - wx) < 0.06f) {
							wy = Math.max(wy, q.p[i * 3 + 1]);
						}
					}
				}
			}
			m.pivX[0] = wx;
			m.pivY[0] = wy;
			m.foldSpan[0] = Math.max(0.15f, maxX * 0.3f);
			m.foldBase[0] = -0.2f;
			m.foldAmp[0] = 0.5f;
		}
	}

	/** Eigen beweging per vleugel: {snelheid, fase, op/neer, basishoek, sweep-basis, sweep, golf, golflengte}. */
	private static final java.util.Map<String, float[]> MOTION = new java.util.HashMap<>();

	private static void mo(String id, float... v) {
		MOTION.put(id, v);
	}

	static {
		// {snelheid, fase, op/neer, gewenste hoek, sweep-basis, sweep, golf, golflengte}
		mo("angel", 0.20f, 0.4f, 0.50f, 0.20f, 0.10f, 0.10f, 0.20f, 0.8f);
		mo("christmas", 0.16f, 0.3f, 0.38f, 0.20f, 0.08f, 0.08f, 0.18f, 0.8f);
		mo("astral", 0.19f, 0.4f, 0.45f, 0.22f, 0.10f, 0.10f, 0.22f, 0.8f);
		mo("rainbow", 0.22f, 0.5f, 0.38f, 0.15f, 0.08f, 0.10f, 0.25f, 1.0f);
		mo("ribbon", 0.18f, 0.6f, 0.32f, 0.05f, 0.05f, 0.08f, 0.30f, 1.0f);
		mo("blades", 0.30f, 0.15f, 0.45f, 0.22f, 0.12f, 0.08f, 0.05f, 1.0f);
		mo("crystal", 0.12f, 0.10f, 0.22f, 0.22f, 0.08f, 0.05f, 0.03f, 1.0f);
		mo("frost", 0.10f, 0.20f, 0.28f, 0.18f, 0.08f, 0.06f, 0.05f, 1.0f);
		mo("tech", 0.26f, 0.05f, 0.40f, 0.20f, 0.10f, 0.08f, 0.0f, 1.0f);
		mo("tandwiel", 0.10f, 0.10f, 0.12f, 0.15f, 0.05f, 0.04f, 0.0f, 1.0f);
		mo("storm", 0.50f, 0.20f, 0.30f, 0.20f, 0.10f, 0.10f, 0.05f, 1.0f);
		mo("love", 0.30f, 0.0f, 0.18f, 0.15f, 0.12f, 0.12f, 0.10f, 1.0f);
		mo("moon", 0.10f, 0.40f, 0.25f, 0.10f, 0.08f, 0.06f, 0.15f, 1.0f);
		mo("cosmos", 0.08f, 0.40f, 0.28f, 0.15f, 0.08f, 0.08f, 0.15f, 1.0f);
		mo("bellen", 0.09f, 0.80f, 0.15f, 0.10f, 0.05f, 0.06f, 0.25f, 0.8f);
		mo("kwal", 0.20f, 0.60f, 0.12f, 0.00f, 0.08f, 0.10f, 0.30f, 1.2f);
		mo("takken", 0.10f, 0.50f, 0.15f, 0.15f, 0.05f, 0.06f, 0.25f, 1.0f);
		mo("web", 0.08f, 0.40f, 0.10f, 0.12f, 0.05f, 0.05f, 0.20f, 1.0f);
		mo("zonnebloem", 0.10f, 0.40f, 0.20f, 0.15f, 0.08f, 0.08f, 0.12f, 1.0f);
		mo("pauw", 0.15f, 0.30f, 0.15f, 0.15f, 0.25f, 0.25f, 0.12f, 1.0f);
		mo("inferno", 0.35f, 0.80f, 0.25f, 0.20f, 0.08f, 0.08f, 0.30f, 1.2f);
		mo("wither", 0.13f, 0.30f, 0.45f, 0.22f, 0.10f, 0.08f, 0.20f, 0.8f);
		mo("draak", 0.20f, 0.10f, 0.40f, 0.05f, 0.10f, 0.12f, 0.05f, 0.8f);
		mo("vuurdraak", 0.20f, 0.10f, 0.40f, 0.05f, 0.10f, 0.12f, 0.05f, 0.8f);
		mo("nachtbat", 0.24f, 0.10f, 0.40f, 0.05f, 0.10f, 0.12f, 0.05f, 0.8f);
		mo("demonisch", 0.22f, 0.10f, 0.38f, 0.05f, 0.10f, 0.12f, 0.05f, 0.8f);
		mo("fairy", 0.55f, 0.60f, 0.22f, 0.15f, 0.15f, 0.18f, 0.10f, 1.0f);
		mo("bee", 0.95f, 1.20f, 0.14f, 0.10f, 0.00f, 0.30f, 0.0f, 1.0f);
		mo("dragonfly", 1.10f, 1.00f, 0.16f, 0.10f, 0.00f, 0.28f, 0.0f, 1.0f);
		mo("monarch", 0.36f, 0.00f, 0.06f, 0.10f, 0.62f, 0.50f, 0.10f, 1.0f);
		mo("vlinder", 0.30f, 0.00f, 0.06f, 0.10f, 0.62f, 0.50f, 0.10f, 1.0f);
		mo("butterfly", 0.42f, 0.00f, 0.06f, 0.10f, 0.62f, 0.50f, 0.10f, 1.0f);
	}

	private static WingMesh build(String id) {
		if (id.startsWith("g_")) {
			return Gen.build(id);
		}
		switch (id) {
			case "ender": return PixelWings.astralLike(rgb(14, 6, 30), rgb(66, 24, 120), rgb(190, 80, 255), rgb(240, 170, 255), rgb(8, 3, 18));
			case "demon": return PixelWings.astralLike(rgb(40, 2, 8), rgb(150, 16, 26), rgb(255, 56, 44), rgb(255, 180, 130), rgb(24, 2, 6));
			case "wither": return PixelWings.skeleton(rgb(214, 214, 204), rgb(60, 58, 56), rgb(120, 120, 116), rgb(90, 200, 255));
			case "icedragon": return PixelWings.feathers(rgb(190, 238, 255), rgb(30, 120, 225), rgb(120, 200, 250), 4, 12, 1.05f, rgb(120, 220, 255));
			case "phoenix": return PixelWings.feathers(rgb(255, 224, 70), rgb(205, 28, 8), rgb(250, 120, 20), 4, 12, 1.1f, rgb(255, 80, 20));
			case "magic": return PixelWings.feathers(rgb(236, 150, 255), rgb(96, 18, 186), rgb(170, 70, 235), 4, 12, 1.05f, rgb(210, 90, 255));
			case "valkyrie": return PixelWings.feathers(rgb(255, 240, 150), rgb(215, 140, 24), rgb(250, 205, 60), 4, 12, 1.1f, rgb(255, 190, 40));
			case "shadow": return PixelWings.astralLike(rgb(12, 4, 28), rgb(70, 26, 122), rgb(150, 60, 230), rgb(215, 150, 255), rgb(8, 2, 18));
			case "tech": return SmoothWings.mech();
			case "nature": return PixelWings.butterfly(rgb(100, 200, 90), rgb(40, 130, 56), rgb(120, 210, 100), rgb(50, 140, 64), rgb(255, 150, 190), rgb(28, 84, 36), rgb(255, 110, 170));
			case "butterfly": return PixelWings.butterfly(rgb(70, 160, 255), rgb(60, 40, 220), rgb(70, 210, 255), rgb(50, 100, 235), rgb(200, 240, 255), rgb(12, 16, 60), 0);
			default: break;
		}
		switch (id) {
			case "astral": return PixelWings.astral();
			case "kwal": return PixelWings.jellyfish(rgb(255, 150, 230), rgb(70, 120, 255), rgb(255, 235, 250), rgb(255, 120, 220), rgb(80, 230, 255));
			case "takken": return PixelWings.branches(rgb(120, 78, 44), rgb(90, 190, 80), rgb(255, 170, 205));
			case "tandwiel": return PixelWings.gears(rgb(220, 160, 60), rgb(80, 50, 22), rgb(90, 240, 255));
			case "pauw": return PixelWings.peacock();
			case "web": return PixelWings.web(rgb(245, 248, 255), rgb(150, 160, 190), rgb(120, 230, 255));
			case "zonnebloem": return PixelWings.sunflower();
			case "bellen": return PixelWings.bubbles();
			case "vuurdraak": return PixelWings.bat(rgb(255, 140, 20), rgb(200, 60, 10), rgb(90, 30, 10), rgb(255, 230, 140), rgb(255, 200, 60));
			case "nachtbat": return PixelWings.bat(rgb(190, 90, 255), rgb(90, 30, 160), rgb(30, 10, 60), rgb(255, 210, 255), rgb(235, 150, 255));
			case "demonisch": return PixelWings.doubleBat(rgb(255, 60, 150), rgb(160, 20, 90), rgb(70, 8, 40), rgb(255, 200, 230), rgb(255, 120, 190));
			case "vlinder": return PixelWings.butterfly(rgb(255, 238, 200), rgb(235, 200, 140), rgb(255, 246, 220), rgb(240, 214, 160), rgb(255, 255, 255), rgb(120, 90, 50), 0);
			case "draak": return PixelWings.bat(rgb(200, 30, 20), rgb(70, 6, 8), rgb(60, 24, 20), rgb(255, 210, 120), rgb(255, 120, 40));
			case "love": return PixelWings.hearts(rgb(255, 150, 190), rgb(220, 30, 90), rgb(255, 235, 245), rgb(110, 10, 50));
			case "moon": return PixelWings.crescents(rgb(235, 240, 255), rgb(70, 90, 200), rgb(255, 250, 200));
			case "bee": return PixelWings.honeycomb(rgb(255, 215, 80), rgb(255, 150, 20), rgb(140, 80, 8), rgb(30, 20, 10));
			case "autumn": return PixelWings.autumn();
			case "rainbow": return PixelWings.rainbow();
			case "raven": return PixelWings.raven();
			case "swan": return PixelWings.swan();
			case "blades": return PixelWings.blades();
			case "crystal": return PixelWings.crystal();
			case "ribbon": return PixelWings.ribbon();
			case "dragonfly": return PixelWings.dragonfly();
			case "fairy": return PixelWings.fairy();
			case "monarch": return PixelWings.butterfly(rgb(255, 140, 24), rgb(232, 86, 10), rgb(255, 165, 44), rgb(236, 100, 16), rgb(255, 255, 255), rgb(18, 10, 8), 0);
			case "christmas": return PixelWings.christmas();
			case "celestial": return PixelWings.celestial();
			case "eclipse": return PixelWings.eclipse();
			case "aurora": return PixelWings.aurora();
			case "sakura": return PixelWings.sakura();
			case "storm": { WingMesh w = SmoothWings.lightning(); w.flowing = true; return w; }
			case "cosmos": return PixelWings.stars5(rgb(255, 232, 130), rgb(130, 60, 220), rgb(255, 255, 255));
			case "sunset": return PixelWings.sunset();
			case "inferno": return SmoothWings.flames();
			case "frost": return PixelWings.snowflake(rgb(235, 252, 255), rgb(60, 150, 225), rgb(255, 255, 255));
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
			case "pixie": return butterfly(rgb(255, 240, 210), rgb(250, 206, 150), rgb(252, 215, 165), rgb(240, 190, 130), rgb(255, 255, 255), rgb(196, 146, 90));
			case "moth": return butterfly(rgb(182, 152, 112), rgb(132, 102, 72), rgb(150, 120, 86), rgb(110, 84, 58), rgb(228, 208, 172), rgb(74, 54, 38));
			case "holly": return butterfly(rgb(224, 34, 50), rgb(160, 14, 32), rgb(34, 140, 66), rgb(18, 96, 44), rgb(255, 218, 84), rgb(250, 250, 250));
			default: return null;
		}
	}
}
