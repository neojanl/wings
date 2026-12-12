package com.neojanl.wings.client;

import java.util.ArrayList;

/** Zet een klein plaatje om in een paar grote gekleurde vlakken (snel te tekenen). */
public final class IconRects {
	/** Geeft rijen van 5 getallen: x, y, breedte, hoogte, kleur. */
	public static int[] build(int[] ic, int iw, int ih, int mask) {
		int[] q = new int[iw * ih];
		for (int i = 0; i < q.length; i++) {
			int c = ic[i];
			q[i] = c == 0 ? 0 : (0xFF000000 | ((c & mask) + ((~mask & 0xFF) >> 1) * 0x010101));
		}
		boolean[] used = new boolean[iw * ih];
		ArrayList<Integer> out = new ArrayList<>();
		for (int y = 0; y < ih; y++) {
			for (int x = 0; x < iw; x++) {
				int c = q[y * iw + x];
				if (c == 0 || used[y * iw + x]) {
					continue;
				}
				int w = 1;
				while (x + w < iw && q[y * iw + x + w] == c && !used[y * iw + x + w]) {
					w++;
				}
				int h = 1;
				boolean ok = true;
				while (y + h < ih && ok) {
					for (int k = 0; k < w; k++) {
						if (q[(y + h) * iw + x + k] != c || used[(y + h) * iw + x + k]) {
							ok = false;
							break;
						}
					}
					if (ok) {
						h++;
					}
				}
				for (int yy = 0; yy < h; yy++) {
					for (int xx = 0; xx < w; xx++) {
						used[(y + yy) * iw + x + xx] = true;
					}
				}
				out.add(x);
				out.add(y);
				out.add(w);
				out.add(h);
				out.add(c);
			}
		}
		int[] r = new int[out.size()];
		for (int i = 0; i < r.length; i++) {
			r[i] = out.get(i);
		}
		return r;
	}

	private IconRects() { }
}
