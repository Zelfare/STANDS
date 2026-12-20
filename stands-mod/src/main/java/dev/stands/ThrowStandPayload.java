package dev.stands;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ThrowStandPayload() implements CustomPacketPayload {
	public static final Type<ThrowStandPayload> TYPE = new Type<>(StandsMod.id("throw"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ThrowStandPayload> CODEC = StreamCodec.unit(new ThrowStandPayload());

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
