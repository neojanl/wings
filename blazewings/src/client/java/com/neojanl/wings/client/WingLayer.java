package com.neojanl.wings.client;

import java.util.HashMap;
import java.util.Map;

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
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

import com.neojanl.wings.Wings;

/** Tekent de 3D-vleugels op de rug van een speler. */
public class WingLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	// Model-ruimte van de speler: y omlaag, rug = +z
	private static final float ATTACH_X = 0.10f;
	private static final float SHOULDER_Y = 0.16f;
	private static final float BACK_Z = 0.17f;
	private static final float SCALE = 1.0f;
	private static final float ROLL = 0.38f;

	private static final Identifier FEATHER = Wings.id("textures/wings/feather.png");
	private static final Identifier PLAIN = Wings.id("textures/wings/plain.png");
	private static final Map<String, WingMesh> CACHE = new HashMap<>();
	private static final Map<Integer, float[]> PHASE = new java.util.concurrent.ConcurrentHashMap<>();

	public WingLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	private static final float[] SIN = new float[4096];

	static {
		for (int i = 0; i < 4096; i++) {
			SIN[i] = (float) Math.sin(i * Math.PI * 2 / 4096.0);
		}
	}

	private static float sinT(float a) {
		return SIN[((int) (a * 651.8987f)) & 4095];
	}

	private static float cosT(float a) {
		return SIN[((int) (a * 651.8987f) + 1024) & 4095];
	}

	private static WingMesh mesh(String id) {
		WingMesh m = CACHE.get(id);
		if (m == null && !CACHE.containsKey(id)) {
			m = WingMesh.forId(id);
			CACHE.put(id, m);
		}
		return m;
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
		if (entity != mc.player && entity.distanceToSqr(mc.player) > 40.0 * 40.0) {
			return;
		}
		String id = WingStore.forPlayer(entity.getUUID(), entity == mc.player);
		WingMesh mesh = mesh(id);
		if (mesh == null) {
			return;
		}

		// Fase loopt soepel door; in de lucht klapt hij sneller en groter
		final boolean air = !entity.onGround();
		final float age = state.ageInTicks;
		float[] st = PHASE.computeIfAbsent(state.id, k -> new float[] {0f, age, 0f});
		float dt = age - st[1];
		if (dt < 0f || dt > 5f) {
			dt = 0f;
		}
		st[1] = age;
		// zacht overgaan tussen grond en lucht
		st[2] += ((air ? 1f : 0f) - st[2]) * Math.min(1f, dt * 0.12f);
		st[0] += mesh.speed * dt;
		if (st[0] > 6283f) {
			st[0] -= 6283f;
		}
		final float ph = st[0];
		final float boost = 1f;
		final float[] flapA = new float[3];
		final float[] rollA = new float[3];
		for (int k = 0; k < 3; k++) {
			flapA[k] = mesh.flapBase + mesh.flapAmp * boost * (float) Math.sin(ph + k * mesh.phase - 0.5f);
			rollA[k] = mesh.roll + mesh.partRoll[k] + mesh.rollAmp * boost * (float) Math.sin(ph + k * mesh.phase);
		}

		final float[] foldA = new float[3];
		for (int k = 0; k < 3; k++) {
			foldA[k] = mesh.foldBase[k] + mesh.foldAmp[k] * boost * (float) Math.sin(ph - 1.6f);
		}

		final int lightFinal = mesh.glow ? 15728880 : light;
		queue.order(0).submitCustomGeometry(matrices, RenderTypes.armorCutoutNoCull(mesh.useFeatherTexture ? FEATHER : PLAIN), (pose, vc) -> {
			float[] px = new float[4];
			float[] py = new float[4];
			float[] pz = new float[4];
			for (int side = -1; side <= 1; side += 2) {
				for (WingMesh.Quad q : mesh.quads) {
					for (int i = 0; i < 4; i++) {
						float x = q.p[i * 3];
						float y = q.p[i * 3 + 1];
						float z = q.p[i * 3 + 2];
						int pt = q.part;
						if (mesh.foldSpan[pt] > 0f) {
							float wgt = (x - (mesh.pivX[pt] - mesh.foldSpan[pt])) / (2f * mesh.foldSpan[pt]);
							wgt = Math.max(0f, Math.min(1f, wgt));
							wgt = wgt * wgt * (3f - 2f * wgt);
							float fa1 = foldA[pt] * wgt;
							float fs = sinT(fa1), fc = cosT(fa1);
							float dx0 = x - mesh.pivX[pt];
							float dy0 = y - mesh.pivY[pt];
							x = mesh.pivX[pt] + dx0 * fc - dy0 * fs;
							y = mesh.pivY[pt] + dx0 * fs + dy0 * fc;
						}
						// golf: hoe verder van de schouder, hoe later de beweging
						float r = (float) Math.sqrt(x * x + y * y);
						float ex = mesh.wave * r * sinT(ph - r * mesh.waveK + pt * mesh.phase);
						float fa = flapA[pt] + ex;
						float ra = rollA[pt] + ex * 0.6f;
						float cR = cosT(ra), sR = sinT(ra), cF = cosT(fa), sF = sinT(fa);
						float xr = x * cR - y * sR;
						float yr = x * sR + y * cR;
						float x2 = xr * cF - z * sF;
						float z2 = xr * sF + z * cF + mesh.curl * x2 * x2;
						px[i] = side * (ATTACH_X + x2 * SCALE);
						py[i] = SHOULDER_Y - (yr - mesh.curl * 0.4f * x2 * x2) * SCALE;
						pz[i] = BACK_Z + z2 * SCALE;
					}
					// normaal uit de hoekpunten
					float ux = px[1] - px[0];
					float uy = py[1] - py[0];
					float uz = pz[1] - pz[0];
					float vx = px[2] - px[0];
					float vy = py[2] - py[0];
					float vz = pz[2] - pz[0];
					float nx = uy * vz - uz * vy;
					float ny = uz * vx - ux * vz;
					float nz = ux * vy - uy * vx;
					float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
					if (l < 1e-8f) {
						nx = 0f;
						ny = 0f;
						nz = 1f;
					} else {
						nx /= l;
						ny /= l;
						nz /= l;
					}
					if (nz < 0f) {
						nx = -nx;
						ny = -ny;
						nz = -nz;
					}
					for (int i = 0; i < 4; i++) {
						emit(vc, pose, lightFinal, px[i], py[i], pz[i], flowColor(mesh, q.c[i], q.fl[i], ph), q.uv[i * 2], q.uv[i * 2 + 1], nx, ny, nz);
					}
				}
			}
		});
	}

	private static int flowColor(WingMesh mesh, int col, float f, float ph) {
		if (!mesh.flowing) {
			return col;
		}
		// paars <-> blauw <-> cyaan golft door de schicht
		float v = 0.5f + 0.5f * sinT(f * 3.2f - ph * 1.1f);
		int tint = WingMesh.mix(WingMesh.rgb(130, 60, 255), WingMesh.rgb(60, 210, 255), v);
		int c2 = WingMesh.mix(col, tint, 0.45f);
		// felle witte/gele stroomstoten die langs de schicht naar buiten lopen
		float s = Math.max(0f, sinT(f * 7f - ph * 1.3f));
		float pulse = s * s * s;
		c2 = WingMesh.mix(c2, WingMesh.rgb(255, 250, 215), pulse * 0.9f);
		// af en toe flitst alles even op
		float g = Math.max(0f, sinT(ph * 0.9f) * sinT(ph * 0.37f + 1f));
		c2 = WingMesh.mix(c2, WingMesh.rgb(255, 255, 255), g * g * 0.6f);
		return c2;
	}

	private static void emit(VertexConsumer vc, PoseStack.Pose pose, int light, float x, float y, float z, int color, float u, float v, float nx, float ny, float nz) {
		vc.addVertex(pose, x, y, z)
				.setColor(color)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(pose, nx, ny, nz);
	}
}
