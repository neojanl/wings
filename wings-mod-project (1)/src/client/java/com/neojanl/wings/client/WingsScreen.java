package com.neojanl.wings.client;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Het menu waar je vleugels kiest. */
public class WingsScreen extends Screen {
	private static final int COLS = 4;
	private static final int ROWS = 3;
	private static final int PER_PAGE = COLS * ROWS;

	private int page = 0;

	public WingsScreen() {
		super(Component.literal("Vleugels"));
	}

	@Override
	protected void init() {
		List<WingDef> all = WingDefs.ALL;
		int bw = 110;
		int bh = 24;
		int gap = 6;
		int totalW = COLS * bw + (COLS - 1) * gap;
		int x0 = (this.width - totalW) / 2;
		int y0 = 50;
		String selected = WingStore.mine();

		for (int i = 0; i < PER_PAGE; i++) {
			int idx = page * PER_PAGE + i;
			if (idx >= all.size()) {
				break;
			}
			WingDef def = all.get(idx);
			Component label = def.id().equals(selected)
					? Component.literal("✔ " + def.name()).withStyle(ChatFormatting.GREEN)
					: Component.literal(def.name());
			int col = i % COLS;
			int row = i / COLS;
			this.addRenderableWidget(Button.builder(label, b -> {
				WingStore.select(def.id());
				this.rebuildWidgets();
			}).pos(x0 + col * (bw + gap), y0 + row * (bh + gap)).size(bw, bh).build());
		}

		int navY = y0 + ROWS * (bh + gap) + 10;
		int pages = (all.size() + PER_PAGE - 1) / PER_PAGE;
		Button prev = this.addRenderableWidget(Button.builder(Component.literal("<"), b -> {
			page--;
			this.rebuildWidgets();
		}).pos(this.width / 2 - 100, navY).size(30, 20).build());
		prev.active = page > 0;
		Button next = this.addRenderableWidget(Button.builder(Component.literal(">"), b -> {
			page++;
			this.rebuildWidgets();
		}).pos(this.width / 2 + 70, navY).size(30, 20).build());
		next.active = page < pages - 1;

		this.addRenderableWidget(Button.builder(Component.literal("Geen vleugels"), b -> {
			WingStore.select("none");
			this.rebuildWidgets();
		}).pos(this.width / 2 - 65, navY).size(130, 20).build());

		this.addRenderableWidget(Button.builder(Component.literal("Sluiten"), b -> this.onClose())
				.pos(this.width / 2 - 60, navY + 28).size(120, 20).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		this.renderBackground(graphics, mouseX, mouseY, delta);
		super.render(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(this.font, "Kies je vleugels", this.width / 2, 25, 0xFFFFFFFF);
	}
}
