package com.neojanl.wings.client;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;

import com.neojanl.wings.WingSyncPayload;

public class WingsClient implements ClientModInitializer {
	private static KeyMapping openMenu;

	@Override
	@SuppressWarnings({"rawtypes", "unchecked"})
	public void onInitializeClient() {
		WingStore.load();
		WingsScreen.warm();

		openMenu = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.wings.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, KeyMapping.Category.MISC));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			WingParticles.tick(client);
			WingNet.tick(client);
			if (client.screen instanceof WingsScreen ws) {
				ws.postTick();
			}
			while (openMenu.consumeClick()) {
				if (client.player != null) {
					client.setScreen(new WingsScreen());
				}
			}
		});

		// Vleugels tekenen op alle spelers
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
			if (entityRenderer instanceof AvatarRenderer) {
				registrationHelper.register(new WingLayer((AvatarRenderer) entityRenderer));
			}
		});

		// Vleugels van andere spelers ontvangen van de server
		ClientPlayNetworking.registerGlobalReceiver(WingSyncPayload.TYPE, (payload, context) -> WingStore.setOther(payload.player(), payload.wing()));

		// Bij het joinen: mijn keuze doorgeven
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			WingStore.clearOthers();
			WingStore.sendMine();
			WingNet.reset();
		});
	}
}
