package com.neojanl.wings.client;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

/** Eigen deeltjes per vleugel (alleen visueel, op jouw scherm). */
public final class WingParticles {
	/** Een deeltjessoort: type, kans per tick, verticale snelheid. */
	private record P(ParticleOptions type, float rate, double vy) { }

	private static final Map<String, P[]> CFG = new HashMap<>();

	private static void put(String id, P... p) {
		CFG.put(id, p);
	}

	static {
		put("kwal", new P(ParticleTypes.GLOW, 0.3f, -0.02), new P(ParticleTypes.BUBBLE_POP, 0.1f, 0.0));
		put("takken", new P(ParticleTypes.HAPPY_VILLAGER, 0.2f, -0.03));
		put("tandwiel", new P(ParticleTypes.CRIT, 0.2f, 0.0), new P(ParticleTypes.SMOKE, 0.08f, 0.03));
		put("pauw", new P(ParticleTypes.END_ROD, 0.15f, 0.01), new P(ParticleTypes.HAPPY_VILLAGER, 0.1f, 0.0));
		put("web", new P(ParticleTypes.GLOW, 0.2f, -0.01));
		put("zonnebloem", new P(ParticleTypes.HAPPY_VILLAGER, 0.2f, 0.02));
		put("bellen", new P(ParticleTypes.BUBBLE_POP, 0.3f, 0.03));
		put("vuurdraak", new P(ParticleTypes.FLAME, 0.35f, 0.04), new P(ParticleTypes.LAVA, 0.05f, 0.0));
		put("nachtbat", new P(ParticleTypes.WITCH, 0.4f, 0.02), new P(ParticleTypes.END_ROD, 0.2f, 0.01));
		put("demonisch", new P(ParticleTypes.END_ROD, 0.4f, 0.02), new P(ParticleTypes.WITCH, 0.3f, 0.02));
		put("vlinder", new P(ParticleTypes.END_ROD, 0.2f, 0.01));
		put("draak", new P(ParticleTypes.FLAME, 0.3f, 0.04), new P(ParticleTypes.SMOKE, 0.15f, 0.04));
		put("christmas", new P(ParticleTypes.SNOWFLAKE, 0.45f, -0.03), new P(ParticleTypes.END_ROD, 0.08f, 0.0));
		put("love", new P(ParticleTypes.HEART, 0.18f, 0.05));
		put("moon", new P(ParticleTypes.END_ROD, 0.25f, 0.0), new P(ParticleTypes.GLOW, 0.12f, 0.0));
		put("bee", new P(ParticleTypes.DRIPPING_HONEY, 0.15f, 0.0), new P(ParticleTypes.CRIT, 0.1f, 0.0));
		put("autumn", new P(ParticleTypes.ASH, 0.25f, -0.04), new P(ParticleTypes.HAPPY_VILLAGER, 0.08f, -0.03));
		put("rainbow", new P(ParticleTypes.FIREWORK, 0.25f, 0.02), new P(ParticleTypes.NOTE, 0.2f, 0.04));
		put("dragonfly", new P(ParticleTypes.GLOW, 0.3f, 0.0));
		put("raven", new P(ParticleTypes.ASH, 0.4f, -0.03), new P(ParticleTypes.SMOKE, 0.1f, 0.02));
		put("fairy", new P(ParticleTypes.HAPPY_VILLAGER, 0.3f, 0.01), new P(ParticleTypes.END_ROD, 0.15f, 0.02));
		put("blades", new P(ParticleTypes.ELECTRIC_SPARK, 0.3f, 0.0));
		put("crystal", new P(ParticleTypes.SNOWFLAKE, 0.2f, -0.01), new P(ParticleTypes.END_ROD, 0.2f, 0.0));
		put("ribbon", new P(ParticleTypes.NOTE, 0.15f, 0.03), new P(ParticleTypes.WITCH, 0.2f, 0.0));
		put("monarch", new P(ParticleTypes.HAPPY_VILLAGER, 0.15f, 0.02));
		put("swan", new P(ParticleTypes.END_ROD, 0.12f, -0.02));
		put("astral", new P(ParticleTypes.END_ROD, 0.3f, 0.04), new P(ParticleTypes.ENCHANT, 0.2f, 0.0));
		put("celestial", new P(ParticleTypes.END_ROD, 0.3f, 0.02), new P(ParticleTypes.ENCHANT, 0.2f, 0.0));
		put("eclipse", new P(ParticleTypes.FLAME, 0.2f, 0.03), new P(ParticleTypes.SMOKE, 0.15f, 0.03));
		put("aurora", new P(ParticleTypes.WITCH, 0.3f, 0.02), new P(ParticleTypes.END_ROD, 0.2f, 0.01));
		put("sakura", new P(ParticleTypes.HAPPY_VILLAGER, 0.2f, -0.03));
		put("sunset", new P(ParticleTypes.FLAME, 0.12f, 0.03), new P(ParticleTypes.END_ROD, 0.2f, 0.0));
		put("cosmos", new P(ParticleTypes.END_ROD, 0.4f, 0.0), new P(ParticleTypes.FIREWORK, 0.1f, 0.0));
		put("storm", new P(ParticleTypes.ELECTRIC_SPARK, 0.6f, 0.0), new P(ParticleTypes.CRIT, 0.1f, 0.0));
		put("inferno", new P(ParticleTypes.FLAME, 0.6f, 0.05), new P(ParticleTypes.SMOKE, 0.2f, 0.04));
		put("frost", new P(ParticleTypes.SNOWFLAKE, 0.5f, -0.03));
		put("tech", new P(ParticleTypes.ELECTRIC_SPARK, 0.4f, 0.0), new P(ParticleTypes.CRIT, 0.1f, 0.0));
		put("wither", new P(ParticleTypes.ASH, 0.4f, -0.03), new P(ParticleTypes.SCULK_SOUL, 0.08f, 0.04));
		put("ender", new P(ParticleTypes.PORTAL, 0.5f, 0.0));
		put("shadow", new P(ParticleTypes.SMOKE, 0.4f, 0.02), new P(ParticleTypes.PORTAL, 0.2f, 0.0));
		put("demon", new P(ParticleTypes.FLAME, 0.3f, 0.04), new P(ParticleTypes.SMOKE, 0.15f, 0.04));
		put("angel", new P(ParticleTypes.END_ROD, 0.12f, -0.02));
		put("icedragon", new P(ParticleTypes.SNOWFLAKE, 0.3f, -0.03));
		put("phoenix", new P(ParticleTypes.FLAME, 0.45f, 0.05), new P(ParticleTypes.SMOKE, 0.1f, 0.04));
		put("magic", new P(ParticleTypes.WITCH, 0.4f, 0.0), new P(ParticleTypes.ENCHANT, 0.2f, 0.0));
		put("valkyrie", new P(ParticleTypes.END_ROD, 0.25f, 0.01));
		put("butterfly", new P(ParticleTypes.GLOW, 0.2f, 0.0));
		put("nature", new P(ParticleTypes.HAPPY_VILLAGER, 0.3f, -0.02));
	}

	private static final Map<String, P[]> GEN = new HashMap<>();

	static {
		GEN.put("flame", new P[] {new P(ParticleTypes.FLAME, 0.3f, 0.04), new P(ParticleTypes.SMOKE, 0.1f, 0.03)});
		GEN.put("rod", new P[] {new P(ParticleTypes.END_ROD, 0.3f, 0.01)});
		GEN.put("happy", new P[] {new P(ParticleTypes.HAPPY_VILLAGER, 0.3f, 0.0)});
		GEN.put("glow", new P[] {new P(ParticleTypes.GLOW, 0.3f, 0.0)});
		GEN.put("snow", new P[] {new P(ParticleTypes.SNOWFLAKE, 0.35f, -0.03)});
		GEN.put("witch", new P[] {new P(ParticleTypes.WITCH, 0.35f, 0.0), new P(ParticleTypes.ENCHANT, 0.15f, 0.0)});
		GEN.put("heart", new P[] {new P(ParticleTypes.HEART, 0.15f, 0.05)});
		GEN.put("ash", new P[] {new P(ParticleTypes.ASH, 0.35f, -0.03), new P(ParticleTypes.SMOKE, 0.1f, 0.02)});
	}

	public static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || mc.player == null) {
			return;
		}
		for (AbstractClientPlayer p : level.players()) {
			if (p.isInvisible() || p.distanceToSqr(mc.player) > 48 * 48) {
				continue;
			}
			String wid = WingStore.forPlayer(p.getUUID(), p == mc.player);
			P[] cfg = CFG.get(wid);
			if (cfg == null) {
				String hint = Gen.hint(wid);
				cfg = hint == null ? null : GEN.get(hint);
			}
			if (cfg == null) {
				continue;
			}
			double yaw = Math.toRadians(p.yBodyRot);
			double backX = Math.sin(yaw);
			double backZ = -Math.cos(yaw);
			double rightX = -Math.cos(yaw);
			double rightZ = -Math.sin(yaw);
			for (P c : cfg) {
				if (level.random.nextFloat() > c.rate()) {
					continue;
				}
				double side = level.random.nextBoolean() ? 1 : -1;
				double out = 0.3 + level.random.nextFloat() * 1.3;
				double x = p.getX() + backX * 0.35 + rightX * side * out;
				double z = p.getZ() + backZ * 0.35 + rightZ * side * out;
				double y = p.getY() + 1.7 - level.random.nextFloat() * 1.1;
				level.addParticle(c.type(), x, y, z, 0.0, c.vy(), 0.0);
			}
		}
	}

	private WingParticles() { }
}
