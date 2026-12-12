package com.neojanl.wings.client;

import static com.neojanl.wings.client.WingMesh.mix;
import static com.neojanl.wings.client.WingMesh.rgb;

import java.util.ArrayList;
import java.util.List;

/** Maakt automatisch heel veel vleugels: elke vorm in elke kleurstelling. */
public final class Gen {
	private static final String[] FAM = {"veer", "draak", "hart", "ster", "maan", "raat", "vlok", "plaat", "bot", "vlinder", "schicht"};
	private static final String[] FAM_NAME = {"Veren", "Draak", "Hart", "Ster", "Maan", "Raat", "Vlok", "Platen", "Bot", "Vlinder", "Schicht"};
	private static final String[] PAL = {"rood", "oranje", "goud", "groen", "turkoois", "blauw", "paars", "roze", "zwart", "zilver"};
	private static final String[] PAL_NAME = {"Rood", "Oranje", "Goud", "Groen", "Turkoois", "Blauw", "Paars", "Roze", "Zwart", "Zilver"};
	/** Per kleurstelling: licht, midden, donker, accent. */
	private static final int[][][] COL = {
		{{255, 150, 140}, {225, 40, 50}, {90, 6, 18}, {255, 200, 120}},
		{{255, 200, 120}, {250, 130, 20}, {110, 40, 6}, {255, 240, 150}},
		{{255, 245, 170}, {245, 190, 50}, {120, 80, 10}, {255, 255, 255}},
		{{190, 255, 170}, {60, 190, 80}, {14, 70, 36}, {230, 255, 120}},
		{{180, 255, 245}, {30, 190, 200}, {8, 70, 90}, {255, 255, 255}},
		{{180, 215, 255}, {60, 120, 240}, {14, 30, 110}, {150, 230, 255}},
		{{230, 180, 255}, {150, 70, 230}, {40, 12, 90}, {255, 200, 255}},
		{{255, 210, 230}, {240, 110, 170}, {120, 20, 70}, {255, 255, 255}},
		{{120, 120, 140}, {50, 50, 66}, {10, 10, 16}, {200, 60, 255}},
		{{255, 255, 255}, {190, 200, 220}, {90, 100, 130}, {150, 200, 255}},
	};
	/** Deeltjes per kleurstelling. */
	private static final String[] HINT = {"flame", "flame", "rod", "happy", "glow", "snow", "witch", "heart", "ash", "rod"};
	/** Animatie per vorm: snelheid, tijdverschil, op-en-neer, flap, hangstand. */
	private static final float[][] ANIM = {
		{0.20f, 0.8f, 0.34f, 0.14f, 0f},
		{0.26f, 1.1f, 0.30f, 0.20f, 0f},
		{0.26f, 1.6f, 0.34f, 0.15f, 0f},
		{0.20f, 1.2f, 0.30f, 0.15f, 0f},
		{0.12f, 1.0f, 0.28f, 0.12f, 0f},
		{0.95f, 1.2f, 0.14f, 0.30f, 0f},
		{0.12f, 1.2f, 0.20f, 0.10f, -0.1f},
		{0.45f, 0.7f, 0.22f, 0.10f, 0f},
		{0.18f, 0.9f, 0.30f, 0.12f, 0f},
		{0.42f, 0f, 0.06f, 0.50f, 0f},
		{0.50f, 1.0f, 0.25f, 0.18f, 0f},
	};

	public static String[][] defs() {
		List<String[]> out = new ArrayList<>();
		for (int p = 0; p < PAL.length; p++) {
			for (int f = 0; f < FAM.length; f++) {
				out.add(new String[] {"g_" + FAM[f] + "_" + PAL[p], FAM_NAME[f] + " " + PAL_NAME[p]});
			}
		}
		return out.toArray(new String[0][]);
	}

	private static int c(int[] a) {
		return rgb(a[0], a[1], a[2]);
	}

	/** Deeltjes-sleutel voor een vleugel-id (of null). */
	public static String hint(String id) {
		int p = palOf(id);
		return p < 0 ? null : HINT[p];
	}

	private static int palOf(String id) {
		if (!id.startsWith("g_")) {
			return -1;
		}
		for (int p = 0; p < PAL.length; p++) {
			if (id.endsWith("_" + PAL[p])) {
				return p;
			}
		}
		return -1;
	}

	private static int famOf(String id) {
		for (int f = 0; f < FAM.length; f++) {
			if (id.startsWith("g_" + FAM[f] + "_")) {
				return f;
			}
		}
		return -1;
	}

	static WingMesh build(String id) {
		int p = palOf(id), f = famOf(id);
		if (p < 0 || f < 0) {
			return null;
		}
		int L = c(COL[p][0]), M = c(COL[p][1]), D = c(COL[p][2]), A = c(COL[p][3]);
		WingMesh m;
		switch (FAM[f]) {
			case "veer": m = PixelWings.feathers(L, D, M, 4, 12, 1.05f, A); break;
			case "draak": m = PixelWings.astralLike(mix(D, rgb(0, 0, 0), 0.3f), mix(D, M, 0.55f), M, mix(L, A, 0.4f), mix(D, rgb(0, 0, 0), 0.6f)); break;
			case "hart": m = PixelWings.hearts(L, M, rgb(255, 255, 255), D); break;
			case "ster": m = PixelWings.stars5(L, M, A); break;
			case "maan": m = PixelWings.crescents(L, M, A); break;
			case "raat": m = PixelWings.honeycomb(L, M, D, mix(D, rgb(0, 0, 0), 0.5f)); break;
			case "vlok": m = PixelWings.snowflake(L, M, A); break;
			case "plaat": m = PixelWings.plates(mix(D, rgb(70, 74, 90), 0.6f), mix(M, rgb(190, 195, 210), 0.4f), A, L); break;
			case "bot": m = PixelWings.skeleton(L, D, M, A); break;
			case "vlinder": m = PixelWings.butterfly(M, D, mix(M, L, 0.45f), mix(M, D, 0.4f), L, mix(D, rgb(0, 0, 0), 0.5f), 0); break;
			default: m = PixelWings.lightning(M, mix(L, A, 0.5f)); break;
		}
		float[] a = ANIM[f];
		float jit = 1f + 0.06f * (p - 4);
		m.speed = a[0] * jit;
		m.phase = a[1];
		m.rollAmp = a[2];
		m.flapAmp = a[3];
		m.roll += a[4];
		for (int i = 0; i < m.partRoll.length; i++) {
			m.partRoll[i] += a[4];
		}
		if (FAM[f].equals("vlinder")) {
			m.flapBase = 0.62f;
		}
		m.glow = true;
		return m;
	}

	private Gen() { }
}
