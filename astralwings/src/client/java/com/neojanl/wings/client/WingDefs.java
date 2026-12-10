package com.neojanl.wings.client;

import java.util.List;

public final class WingDefs {
	public static final List<WingDef> ALL = List.of(
			new WingDef("astral", "Astraal"),
			new WingDef("ender", "Ender Draak"),
			new WingDef("angel", "Engel"),
			new WingDef("demon", "Demon"),
			new WingDef("wither", "Wither"),
			new WingDef("icedragon", "IJsdraak"),
			new WingDef("phoenix", "Feniks"),
			new WingDef("magic", "Magie"),
			new WingDef("valkyrie", "Valkyrie"),
			new WingDef("butterfly", "Vlinder"),
			new WingDef("shadow", "Schaduw"),
			new WingDef("tech", "Tech"),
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
