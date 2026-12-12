package com.neojanl.wings;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: "ik heb deze vleugels gekozen" ("none" = geen vleugels). */
public record WingSelectPayload(String wing) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<WingSelectPayload> TYPE = new CustomPacketPayload.Type<>(Wings.id("select"));
	public static final StreamCodec<RegistryFriendlyByteBuf, WingSelectPayload> CODEC =
			StreamCodec.composite(ByteBufCodecs.STRING_UTF8, WingSelectPayload::wing, WingSelectPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
