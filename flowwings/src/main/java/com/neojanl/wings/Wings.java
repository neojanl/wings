package com.neojanl.wings;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Wings implements ModInitializer {
	public static final String MOD_ID = "wings";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Wie draagt welke vleugels (alleen op de server / in singleplayer). */
	private static final Map<UUID, String> SERVER_WINGS = new ConcurrentHashMap<>();

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.playC2S().register(WingSelectPayload.TYPE, WingSelectPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(WingSyncPayload.TYPE, WingSyncPayload.CODEC);

		// Een speler kiest vleugels -> onthouden en naar alle spelers met de mod sturen
		ServerPlayNetworking.registerGlobalReceiver(WingSelectPayload.TYPE, (payload, context) -> {
			String wing = payload.wing();
			if (wing == null || wing.length() > 32 || !wing.matches("[a-z0-9_]+")) {
				return;
			}
			ServerPlayer player = context.player();
			if (wing.equals("none")) {
				SERVER_WINGS.remove(player.getUUID());
			} else {
				SERVER_WINGS.put(player.getUUID(), wing);
			}
			WingSyncPayload sync = new WingSyncPayload(player.getUUID(), wing);
			for (ServerPlayer other : context.player().level().getServer().getPlayerList().getPlayers()) {
				if (ServerPlayNetworking.canSend(other, WingSyncPayload.TYPE)) {
					ServerPlayNetworking.send(other, sync);
				}
			}
		});

		// Een nieuwe speler krijgt meteen alle vleugels te zien die al gekozen zijn
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			if (!ServerPlayNetworking.canSend(handler.getPlayer(), WingSyncPayload.TYPE)) {
				return;
			}
			for (Map.Entry<UUID, String> e : SERVER_WINGS.entrySet()) {
				sender.sendPacket(new WingSyncPayload(e.getKey(), e.getValue()));
			}
		});

		LOGGER.info("Wings geladen");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
