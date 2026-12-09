package com.neojanl.wings.client;

import net.minecraft.resources.Identifier;

import com.neojanl.wings.Wings;

public record WingDef(String id, String name) {
	public Identifier texture() {
		return Wings.id("textures/wings/" + id + ".png");
	}
}
