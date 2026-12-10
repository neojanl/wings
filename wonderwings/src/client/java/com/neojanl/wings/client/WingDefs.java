package com.neojanl.wings.client;

import java.util.List;

public final class WingDefs {
	public static final List<WingDef> ALL = List.of(
			new WingDef("christmas", "Kerst"),
			new WingDef("love", "Liefde"),
			new WingDef("moon", "Maan"),
			new WingDef("bee", "Bij"),
			new WingDef("autumn", "Herfst"),
			new WingDef("rainbow", "Regenboog"),
			new WingDef("dragonfly", "Libel"),
			new WingDef("raven", "Raaf"),
			new WingDef("fairy", "Elfen"),
			new WingDef("blades", "Lemmet"),
			new WingDef("crystal", "Kristal"),
			new WingDef("ribbon", "Lint"),
			new WingDef("monarch", "Monarch"),
			new WingDef("swan", "Zwaan"),
			new WingDef("astral", "Astraal"),
			new WingDef("celestial", "Hemels"),
			new WingDef("eclipse", "Eclips"),
			new WingDef("aurora", "Aurora"),
			new WingDef("sakura", "Kersenbloesem"),
			new WingDef("storm", "Bliksem"),
			new WingDef("cosmos", "Sterren"),
			new WingDef("sunset", "Zonsondergang"),
			new WingDef("inferno", "Vlammen"),
			new WingDef("frost", "Sneeuwvlok"),
			new WingDef("ender", "Ender Draak"),
			new WingDef("angel", "Engel"),
			new WingDef("demon", "Demon"),
			new WingDef("wither", "Skelet"),
			new WingDef("icedragon", "IJsdraak"),
			new WingDef("phoenix", "Feniks"),
			new WingDef("magic", "Magie"),
			new WingDef("valkyrie", "Valkyrie"),
			new WingDef("butterfly", "Vlinder"),
			new WingDef("shadow", "Schaduw"),
			new WingDef("tech", "Machine"),
			new WingDef("nature", "Natuur")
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
