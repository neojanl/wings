package com.neojanl.wings.client;

import java.util.List;

public final class WingDefs {
	public static final List<WingDef> ALL = List.of(
			new WingDef("christmas", "Kerst"),
			new WingDef("love", "Liefde"),
			new WingDef("moon", "Maan"),
			new WingDef("bee", "Bij"),
			new WingDef("rainbow", "Regenboog"),
			new WingDef("dragonfly", "Libel"),
			new WingDef("fairy", "Elfen"),
			new WingDef("blades", "Lemmet"),
			new WingDef("crystal", "Kristal"),
			new WingDef("ribbon", "Lint"),
			new WingDef("monarch", "Monarch"),
			new WingDef("astral", "Astraal"),
			new WingDef("kwal", "Kwal"),
			new WingDef("takken", "Takken"),
			new WingDef("tandwiel", "Tandwielen"),
			new WingDef("pauw", "Pauw"),
			new WingDef("web", "Spinnenweb"),
			new WingDef("zonnebloem", "Zonnebloem"),
			new WingDef("bellen", "Zeepbellen"),
			new WingDef("draak", "Draak"),
			new WingDef("vuurdraak", "Vuurdraak"),
			new WingDef("nachtbat", "Nachtbat"),
			new WingDef("demonisch", "Dubbel demonisch"),
			new WingDef("vlinder", "Vlinder"),
			new WingDef("angel", "Engel"),
			new WingDef("storm", "Bliksem"),
			new WingDef("cosmos", "Sterren"),
			new WingDef("inferno", "Vlammen"),
			new WingDef("frost", "Sneeuwvlok"),
			new WingDef("tech", "Machine"),
			new WingDef("wither", "Skelet")
	);

	public static WingDef byId(String id) {
		for (WingDef d : ALL) {
			if (d.id().equals(id)) {
				return d;
			}
		}
		return null;
	}

	private WingDefs() { }
}
