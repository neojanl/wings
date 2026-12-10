package com.neojanl.wings.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

/** Laat deeltjes om de vleugels zweven (alleen visueel, alleen op jouw scherm). */
public final class WingParticles {
	private static ParticleOptions typeFor(String id) {
		switch (id) {
			case "astral": return ParticleTypes.END_ROD;
			case "ender": case "shadow": return ParticleTypes.PORTAL;
			case "demon": case "phoenix": case "fire": return ParticleTypes.FLAME;
			case "icedragon": case "ice": case "candy": return ParticleTypes.SNOWFLAKE;
			case "magic": return ParticleTypes.WITCH;
			case "valkyrie": case "golden": case "angel": case "double_angel": case "pixie": return ParticleTypes.END_ROD;
			case "tech": case "mech": return ParticleTypes.ELECTRIC_SPARK;
			case "nature": case "emerald": case "butterfly": return ParticleTypes.HAPPY_VILLAGER;
			case "wither": return ParticleTypes.ASH;
			case "warden": return ParticleTypes.SOUL_FIRE_FLAME;
			default: return null;
		}
	}

	public static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || mc.player == null) {
			return;
		}
		for (AbstractClientPlayer p : level.players()) {
			if (p.isInvisible()) {
				continue;
			}
			if (p.distanceToSqr(mc.player) > 48 * 48) {
				continue;
			}
			ParticleOptions type = typeFor(WingStore.forPlayer(p.getUUID(), p == mc.player));
			if (type == null || level.random.nextFloat() > 0.35f) {
				continue;
			}
			double yaw = Math.toRadians(p.yBodyRot);
			double backX = Math.sin(yaw);
			double backZ = -Math.cos(yaw);
			double rightX = -Math.cos(yaw);
			double rightZ = -Math.sin(yaw);
			double side = level.random.nextBoolean() ? 1 : -1;
			double out = 0.3 + level.random.nextFloat() * 1.1;
			double x = p.getX() + backX * 0.35 + rightX * side * out;
			double z = p.getZ() + backZ * 0.35 + rightZ * side * out;
			double y = p.getY() + 1.55 - level.random.nextFloat() * 0.9;
			level.addParticle(type, x, y, z, 0.0, 0.01, 0.0);
		}
	}

	private WingParticles() { }
}
