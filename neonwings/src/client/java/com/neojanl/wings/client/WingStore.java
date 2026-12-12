package com.neojanl.wings.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;

import com.neojanl.wings.WingSelectPayload;
import com.neojanl.wings.WingSyncPayload;
import com.neojanl.wings.Wings;

/** Houdt bij welke vleugels jij draagt en welke andere spelers dragen. */
public final class WingStore {
	/** Mijn eigen keuze ("none" = geen). */
	private static String mine = "none";
	/** Vleugels van andere spelers (van de server). */
	private static final Map<UUID, String> OTHERS = new ConcurrentHashMap<>();

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("wings.txt");
	}

	public static void load() {
		try {
			if (Files.exists(file())) {
				String s = Files.readString(file()).trim();
				if (s.equals("none") || WingDefs.byId(s) != null) {
					mine = s;
				}
			}
		} catch (IOException e) {
			Wings.LOGGER.warn("Kon wings.txt niet lezen", e);
		}
	}

	private static void save() {
		try {
			Files.writeString(file(), mine);
		} catch (IOException e) {
			Wings.LOGGER.warn("Kon wings.txt niet opslaan", e);
		}
	}

	public static String mine() {
		return mine;
	}

	public static void select(String id) {
		mine = id;
		save();
		sendMine();
		WingNet.publish();
	}

	/** Tijdelijke voorvertoning in het menu (alleen jij ziet die). */
	private static volatile String preview = null;

	public static void preview(String id) {
		preview = id;
	}

	/** Stuurt mijn keuze naar de server (alleen als de server de mod heeft). */
	public static void sendMine() {
		if (ClientPlayNetworking.canSend(WingSelectPayload.TYPE)) {
			ClientPlayNetworking.send(new WingSelectPayload(mine));
		}
	}

	public static void setOther(UUID player, String wing) {
		if (wing.equals("none")) {
			OTHERS.remove(player);
		} else {
			OTHERS.put(player, wing);
		}
	}

	public static void clearOthers() {
		OTHERS.clear();
	}

	public static String forPlayer(UUID player, boolean isLocal) {
		if (isLocal) {
			return preview != null ? preview : mine;
		}
		return OTHERS.getOrDefault(player, "none");
	}

	private WingStore() { }
}
