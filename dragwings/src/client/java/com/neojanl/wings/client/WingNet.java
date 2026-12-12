package com.neojanl.wings.client;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;

/**
 * Deelt je vleugels via de gratis dienst ntfy.sh, zodat vrienden met de mod ze op ELKE server zien,
 * ook als de server de mod niet heeft. Er gaat alleen je speler-UUID + de naam van je vleugel naartoe.
 */
public final class WingNet {
	private static final String BASE = "https://ntfy.sh/";
	private static final Pattern MSG = Pattern.compile("\"message\"\\s*:\\s*\"([a-z0-9_]{1,32})\"");
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

	private static boolean enabled = true;
	private static boolean loaded = false;
	private static long lastPublish = 0;
	private static long lastPoll = 0;
	private static volatile boolean busy = false;
	private static final Map<UUID, Long> POLLED = new HashMap<>();
	private static int tick = 0;

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("wings_online.txt");
	}

	private static void load() {
		if (loaded) {
			return;
		}
		loaded = true;
		try {
			if (Files.exists(file())) {
				enabled = !Files.readString(file()).trim().equals("off");
			}
		} catch (Exception e) {
			// negeren
		}
	}

	public static boolean enabled() {
		load();
		return enabled;
	}

	public static void setEnabled(boolean on) {
		load();
		enabled = on;
		try {
			Files.writeString(file(), on ? "on" : "off");
		} catch (Exception e) {
			// negeren
		}
		if (on) {
			publish();
		}
	}

	private static String topic(UUID id) {
		return "wingsmod_" + id.toString().replace("-", "");
	}

	public static void reset() {
		POLLED.clear();
		lastPublish = 0;
		lastPoll = 0;
	}

	/** Zet mijn huidige keuze online. */
	public static void publish() {
		load();
		Minecraft mc = Minecraft.getInstance();
		if (!enabled || mc.player == null) {
			return;
		}
		try {
			HttpRequest req = HttpRequest.newBuilder(URI.create(BASE + topic(mc.player.getUUID())))
					.timeout(Duration.ofSeconds(8))
					.POST(HttpRequest.BodyPublishers.ofString(WingStore.mine()))
					.build();
			HTTP.sendAsync(req, HttpResponse.BodyHandlers.discarding());
			lastPublish = System.currentTimeMillis();
		} catch (Exception e) {
			// geen internet of zo: stil negeren
		}
	}

	/** Elke tick: af en toe iemand anders opvragen. */
	public static void tick(Minecraft mc) {
		load();
		if (!enabled || mc.level == null || mc.player == null) {
			return;
		}
		long now = System.currentTimeMillis();
		if (now - lastPublish > 60L * 60L * 1000L) {
			publish();
		}
		if (++tick % 20 != 0 || busy || now - lastPoll < 3000) {
			return;
		}
		UUID best = null;
		long bestT = Long.MAX_VALUE;
		for (AbstractClientPlayer p : mc.level.players()) {
			UUID id = p.getUUID();
			if (id.equals(mc.player.getUUID()) || id.version() != 4) {
				continue;
			}
			long t = POLLED.getOrDefault(id, 0L);
			if (now - t > 45000L && t < bestT) {
				best = id;
				bestT = t;
			}
		}
		if (best == null) {
			return;
		}
		final UUID target = best;
		POLLED.put(target, now);
		lastPoll = now;
		busy = true;
		try {
			HttpRequest req = HttpRequest.newBuilder(URI.create(BASE + topic(target) + "/json?poll=1&since=12h"))
					.timeout(Duration.ofSeconds(8)).GET().build();
			HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString()).whenComplete((res, err) -> {
				busy = false;
				if (err != null || res == null || res.statusCode() != 200) {
					return;
				}
				String last = null;
				Matcher m = MSG.matcher(res.body());
				while (m.find()) {
					last = m.group(1);
				}
				if (last != null && (last.equals("none") || WingDefs.byId(last) != null)) {
					WingStore.setOther(target, last);
				}
			});
		} catch (Exception e) {
			busy = false;
		}
	}

	private WingNet() { }
}
