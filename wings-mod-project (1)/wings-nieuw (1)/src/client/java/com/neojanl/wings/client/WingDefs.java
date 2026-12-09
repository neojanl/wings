package com.neojanl.wings.client;

import java.util.List;

public final class WingDefs {
	public static final List<WingDef> ALL = List.of(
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
			new WingDef("nature", "Natuur"),
			new WingDef("double_angel", "Dubbele engel"),
			new WingDef("golden", "Gouden"),
			new WingDef("ice", "IJs"),
			new WingDef("candy", "Zuurstok"),
			new WingDef("emerald", "Smaragd"),
			new WingDef("fire", "Vuur"),
			new WingDef("gothic", "Gotisch"),
			new WingDef("crimson_bat", "Rode vleermuis"),
			new WingDef("mech", "Mech"),
			new WingDef("warden", "Warden"),
			new WingDef("undead", "Undead"),
			new WingDef("monarch", "Monarch vlinder"),
			new WingDef("pixie", "Pixie"),
			new WingDef("moth", "Mot"),
			new WingDef("holly", "Kerst vlinder")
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
