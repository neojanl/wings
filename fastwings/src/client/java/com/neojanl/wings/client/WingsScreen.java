package com.neojanl.wings.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.CameraType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Menu: links kies je een vleugel (je ziet hem meteen op jezelf, je skin staat in het midden),
 * rechts staat hij groot met een Equip-knop eronder. Draaien kan met de pijltjes of automatisch.
 */
public class WingsScreen extends Screen {
	private static final int IW = 26;
	private static final int IH = 22;
	private static final Map<String, int[]> ICONS = new HashMap<>();

	private int page = 0;
	private int cols;
	private int rows;
	private int cw = 62;
	private int ch = 40;
	private final int gap = 5;
	private int gx;
	private int gy = 30;
	private int px;
	private int pw;
	private String selected;
	private boolean spin = true;
	private float angle;
	private boolean camSet = false;
	private CameraType prevCam;
	private Button equipBtn;
	private Button spinBtn;
	private Button onlineBtn;

	public WingsScreen() {
		super(Component.literal("Vleugels"));
		this.selected = WingStore.mine();
	}

	private static final Map<String, int[]> RECTS = new java.util.concurrent.ConcurrentHashMap<>();
	private static final int CW = 14;
	private static final int CH = 12;

	private static int[] rects(String id, int iw, int ih) {
		String key = id + "@" + iw;
		int[] r = RECTS.get(key);
		if (r == null) {
			WingMesh m = WingMesh.cached(id);
			int[] ic = m == null ? new int[iw * ih] : m.icon(iw, ih);
			r = IconRects.build(ic, iw, ih, 0xE0E0E0);
			RECTS.put(key, r);
		}
		return r;
	}

	/** Bouwt alle plaatjes alvast op de achtergrond, zodat het menu niet hapert. */
	public static void warm() {
		Thread t = new Thread(() -> {
			try {
				for (WingDef d : WingDefs.ALL) {
					WingMesh.cached(d.id());
					rects(d.id(), CW, CH);
					rects(d.id(), IW, IH);
				}
			} catch (Throwable e) {
				// niet erg: dan wordt het later alsnog gebouwd
			}
		}, "wings-icons");
		t.setDaemon(true);
		t.start();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		// leeg laten: je moet jezelf kunnen zien
	}

	private int perPage() {
		return cols * rows;
	}

	@Override
	protected void init() {
		if (!camSet && this.minecraft != null) {
			camSet = true;
			prevCam = this.minecraft.options.getCameraType();
			this.minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
			if (this.minecraft.player != null) {
				angle = this.minecraft.player.getYRot();
				origX = this.minecraft.player.getXRot();
			}
		}
		WingStore.preview(selected.equals(WingStore.mine()) ? null : selected);

		List<WingDef> all = WingDefs.ALL;
		cols = this.width >= 640 ? 3 : 2;
		rows = Math.max(2, Math.min(6, (this.height - 100) / (ch + gap + 10)));
		gx = 8;
		for (int i = 0; i < perPage(); i++) {
			int idx = page * perPage() + i;
			if (idx >= all.size()) {
				break;
			}
			final WingDef def = all.get(idx);
			int col = i % cols;
			int row = i / cols;
			this.addRenderableWidget(Button.builder(Component.empty(), b -> {
				selected = def.id();
				WingStore.preview(selected.equals(WingStore.mine()) ? null : selected);
				refresh();
			}).pos(gx + col * (cw + gap), gy + row * (ch + gap + 10)).size(cw, ch).build());
		}

		int gridW = cols * cw + (cols - 1) * gap;
		int navY = gy + rows * (ch + gap + 10) + 2;
		int pages = (all.size() + perPage() - 1) / perPage();
		Button prev = this.addRenderableWidget(Button.builder(Component.literal("<"), b -> {
			page--;
			this.rebuildWidgets();
		}).pos(gx, navY).size(24, 20).build());
		prev.active = page > 0;
		Button next = this.addRenderableWidget(Button.builder(Component.literal(">"), b -> {
			page++;
			this.rebuildWidgets();
		}).pos(gx + gridW - 24, navY).size(24, 20).build());
		next.active = page < pages - 1;
		this.addRenderableWidget(Button.builder(Component.literal("Geen vleugels"), b -> {
			selected = "none";
			WingStore.preview(null);
			WingStore.select("none");
			refresh();
		}).pos(gx + 28, navY).size(gridW - 56, 20).build());

		// rechterpaneel
		pw = Math.min(170, Math.max(120, this.width / 4));
		px = this.width - pw - 8;
		int by = this.height - 112;
		equipBtn = this.addRenderableWidget(Button.builder(Component.literal("Equip"), b -> {
			if (!selected.equals("none")) {
				WingStore.preview(null);
				WingStore.select(selected);
				refresh();
			}
		}).pos(px, by).size(pw, 22).build());
		this.addRenderableWidget(Button.builder(Component.literal("⟲"), b -> {
			spin = false;
			angle -= 30;
			refresh();
		}).pos(px, by + 26).size(30, 20).build());
		spinBtn = this.addRenderableWidget(Button.builder(Component.literal("Draai: aan"), b -> {
			spin = !spin;
			refresh();
		}).pos(px + 34, by + 26).size(pw - 68, 20).build());
		this.addRenderableWidget(Button.builder(Component.literal("⟳"), b -> {
			spin = false;
			angle += 30;
			refresh();
		}).pos(px + pw - 30, by + 26).size(30, 20).build());
		onlineBtn = this.addRenderableWidget(Button.builder(Component.literal("Online"), b -> {
			WingNet.setEnabled(!WingNet.enabled());
			refresh();
		}).pos(px, by + 50).size(pw, 20).build());
		this.addRenderableWidget(Button.builder(Component.literal("Sluiten"), b -> this.onClose())
				.pos(px, by + 74).size(pw, 20).build());
		refresh();
	}

	private void refresh() {
		if (equipBtn == null) {
			return;
		}
		boolean on = selected.equals(WingStore.mine());
		equipBtn.setMessage(Component.literal(on ? "✔ Aan" : "Equip"));
		equipBtn.active = !on && !selected.equals("none");
		spinBtn.setMessage(Component.literal(spin ? "Draai: aan" : "Draai: uit"));
		onlineBtn.setMessage(Component.literal(WingNet.enabled() ? "Online delen: aan" : "Online delen: uit"));
	}

	private float applied = Float.NaN;
	private boolean dragging = false;
	private boolean wasDown = false;
	private double lastMx;
	private double lastMy;
	private float origX = Float.NaN;

	/** Wordt na elke spel-tick aangeroepen (zie WingsClient), zodat het spel onze draaiing niet overschrijft. */
	public void postTick() {
		if (this.minecraft == null || this.minecraft.player == null) {
			return;
		}
		var p = this.minecraft.player;
		if (Float.isNaN(applied)) {
			applied = angle;
		}
		if (spin) {
			angle += 2.5f;
		}
		p.yBodyRotO = applied;
		p.yHeadRotO = applied;
		p.yBodyRot = angle;
		p.yHeadRot = angle;
		applied = angle;
	}

	@Override
	public void removed() {
		WingStore.preview(null);
		if (this.minecraft != null && this.minecraft.player != null && !Float.isNaN(origX)) {
			this.minecraft.player.setXRot(origX);
			this.minecraft.player.xRotO = origX;
		}
		if (camSet && this.minecraft != null && prevCam != null) {
			this.minecraft.options.setCameraType(prevCam);
		}
		super.removed();
	}

	private void drawIcon(GuiGraphics g, String id, float x, float y, float w, float h, boolean big) {
		int iw = big ? IW : CW;
		int ih = big ? IH : CH;
		int[] r = rects(id, iw, ih);
		float cs = Math.min(w / (2f * iw + 1), h / ih);
		float totalW = (2f * iw + 1) * cs;
		float ox = x + (w - totalW) / 2f;
		float oy = y + (h - ih * cs) / 2f;
		for (int i = 0; i < r.length; i += 5) {
			int cx = r[i], cy = r[i + 1], cw = r[i + 2], chh = r[i + 3], c = r[i + 4];
			int ya = (int) (oy + cy * cs);
			int yb = Math.max(ya + 1, (int) (oy + (cy + chh) * cs));
			int xa = (int) (ox + (iw + 1 + cx) * cs);
			int xb = Math.max(xa + 1, (int) (ox + (iw + 1 + cx + cw) * cs));
			g.fill(xa, ya, xb, yb, c);
			int xa2 = (int) (ox + (iw - cx - cw) * cs);
			int xb2 = Math.max(xa2 + 1, (int) (ox + (iw - cx) * cs));
			g.fill(xa2, ya, xb2, yb, c);
		}
	}

	/** Met de muis slepen: links/rechts draait je skin, omhoog/omlaag kantelt het beeld. */
	private void handleDrag(int mouseX) {
		if (this.minecraft == null || this.minecraft.player == null) {
			return;
		}
		var mh = this.minecraft.mouseHandler;
		boolean down = mh.isLeftPressed();
		double mx = mh.xpos();
		double my = mh.ypos();
		int gridW = cols * cw + (cols - 1) * gap;
		boolean inCenter = mouseX > gx + gridW + 8 && mouseX < px - 8;
		if (down && !wasDown && inCenter) {
			dragging = true;
			spin = false;
			refresh();
		}
		if (!down) {
			dragging = false;
		}
		if (dragging) {
			angle += (float) ((mx - lastMx) * 0.6);
			float xr = this.minecraft.player.getXRot() + (float) ((my - lastMy) * 0.4);
			xr = Math.max(-80f, Math.min(80f, xr));
			this.minecraft.player.setXRot(xr);
			this.minecraft.player.xRotO = xr;
			var pl = this.minecraft.player;
			pl.yBodyRot = angle;
			pl.yBodyRotO = angle;
			pl.yHeadRot = angle;
			pl.yHeadRotO = angle;
			applied = angle;
		}
		wasDown = down;
		lastMx = mx;
		lastMy = my;
	}

	private static void panel(GuiGraphics g, int x0, int y0, int x1, int y1) {
		g.fill(x0, y0, x1, y1, 0xB00A0614);
		int top = 0xFF9B6BFF;
		int bot = 0xFF4FD8FF;
		g.fill(x0, y0, x1, y0 + 2, top);
		g.fill(x0, y1 - 2, x1, y1, bot);
		int h = Math.max(1, y1 - y0);
		for (int i = 0; i < h; i += 2) {
			float t = i / (float) h;
			int c = WingMesh.mix(top, bot, t);
			g.fill(x0, y0 + i, x0 + 1, y0 + i + 2, c);
			g.fill(x1 - 1, y0 + i, x1, y0 + i + 2, c);
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		handleDrag(mouseX);
		List<WingDef> all = WingDefs.ALL;
		int gridW = cols * cw + (cols - 1) * gap;
		int gridH = rows * (ch + gap + 10) + 28;
		panel(graphics, gx - 4, gy - 6, gx + gridW + 4, gy + gridH);
		panel(graphics, px - 6, 24, px + pw + 6, this.height - 12);
		super.render(graphics, mouseX, mouseY, delta);

		int pages = (all.size() + perPage() - 1) / perPage();
		graphics.drawString(this.font, "\u2726 NEOWINGS \u2726  " + (page + 1) + "/" + pages, gx, 12, 0xFFC9A8FF);
		String mine = WingStore.mine();
		for (int i = 0; i < perPage(); i++) {
			int idx = page * perPage() + i;
			if (idx >= all.size()) {
				break;
			}
			WingDef def = all.get(idx);
			int bx = gx + (i % cols) * (cw + gap);
			int by = gy + (i / cols) * (ch + gap + 10);
			boolean worn = def.id().equals(mine);
			boolean sel = def.id().equals(selected);
			if (sel) {
				graphics.fill(bx - 2, by - 2, bx + cw + 2, by + ch + 2, 0xFFFFFF55);
			} else if (worn) {
				graphics.fill(bx - 2, by - 2, bx + cw + 2, by + ch + 2, 0xFF55FF55);
			}
			graphics.fill(bx + 1, by + 1, bx + cw - 1, by + ch - 1, 0xEE14141C);
			drawIcon(graphics, def.id(), bx + 3, by + 3, cw - 6, ch - 6, false);
			graphics.drawCenteredString(this.font, (worn ? "✔ " : "") + def.name(), bx + cw / 2, by + ch + 3, worn ? 0xFF55FF55 : 0xFFDDDDDD);
		}

		// groot voorbeeld rechts
		WingDef cur = WingDefs.byId(selected);
		String title = cur == null ? "Geen vleugels" : cur.name();
		graphics.drawCenteredString(this.font, title, px + pw / 2, 30, 0xFFFFFFFF);
		if (cur != null) {
			int bh = this.height - 112 - 54;
			drawIcon(graphics, cur.id(), px, 46, pw, Math.max(40, bh), true);
		}
		graphics.drawCenteredString(this.font, "\u2726 N E O W I N G S \u2726", this.width / 2, 8, 0xFFE0C8FF);
		graphics.drawCenteredString(this.font, "Sleep met de muis om te draaien", this.width / 2, this.height - 14, 0xFFBBBBBB);
	}
}
