package com.neojanl.wings;

import java.util.UUID;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> clients: "speler X draagt vleugels Y". */
public record WingSyncPayload(UUID player, String wing) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<WingSyncPayload> TYPE = new CustomPacketPayload.Type<>(Wings.id("sync"));
	public static final StreamCodec<RegistryFriendlyByteBuf, WingSyncPayload> CODEC =
			StreamCodec.composite(UUIDUtil.STREAM_CODEC, WingSyncPayload::player, ByteBufCodecs.STRING_UTF8, WingSyncPayload::wing, WingSyncPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
