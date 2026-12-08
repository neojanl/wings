package com.neojanl.wings.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;

/** Tekent de vleugels op de rug van een speler. */
public class WingLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	// Afmetingen in blokken (model-ruimte: y omlaag, rug van de speler = +z)
	private static final float ATTACH_X = 0.10f;
	private static final float Y_TOP = -0.28f;
	private static final float Y_BOTTOM = 0.92f;
	private static final float BACK_Z = 0.16f;
	private static final float SPAN = 1.2f;
	private static final int SEGMENTS = 6;

	public WingLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, float limbAngle, float limbDistance) {
		if (state.isInvisible) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			return;
		}
		Entity entity = mc.level.getEntity(state.id);
		if (entity == null) {
			return;
		}
		String id = WingStore.forPlayer(entity.getUUID(), entity == mc.player);
		WingDef def = WingDefs.byId(id);
		if (def == null) {
			return;
		}

		// Zachte flap-animatie: de vleugel is gebogen (tip staat verder naar achteren)
		float flap = 0.5f + 0.10f * (float) Math.sin(state.ageInTicks * 0.2f);
		float cosA = (float) Math.cos(flap);
		float sinA = (float) Math.sin(flap);

		queue.order(0).submitCustomGeometry(matrices, RenderTypes.armorCutoutNoCull(def.texture()), (pose, vc) -> {
			for (int side = -1; side <= 1; side += 2) {
				for (int s = 0; s < SEGMENTS; s++) {
					float f0 = (float) s / SEGMENTS;
					float f1 = (float) (s + 1) / SEGMENTS;
					float x0 = side * (ATTACH_X + SPAN * cosA * f0);
					float x1 = side * (ATTACH_X + SPAN * cosA * f1);
					float z0 = BACK_Z + SPAN * sinA * f0 * f0 * 1.1f;
					float z1 = BACK_Z + SPAN * sinA * f1 * f1 * 1.1f;
					// Binnenkant = midden van het plaatje (u = 0.5), buitenkant = rand
					float u0 = side > 0 ? 0.5f + 0.5f * f0 : 0.5f - 0.5f * f0;
					float u1 = side > 0 ? 0.5f + 0.5f * f1 : 0.5f - 0.5f * f1;
					vertex(vc, pose, light, x0, Y_TOP, z0, u0, 0f);
					vertex(vc, pose, light, x1, Y_TOP, z1, u1, 0f);
					vertex(vc, pose, light, x1, Y_BOTTOM, z1, u1, 1f);
					vertex(vc, pose, light, x0, Y_BOTTOM, z0, u0, 1f);
				}
			}
		});
	}

	private static void vertex(VertexConsumer vc, PoseStack.Pose pose, int light, float x, float y, float z, float u, float v) {
		vc.addVertex(pose, x, y, z)
				.setColor(-1)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(pose, 0.0f, 0.0f, 1.0f);
	}
}
