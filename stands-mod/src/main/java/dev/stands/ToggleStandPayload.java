package dev.stands;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ToggleStandPayload() implements CustomPacketPayload {
	public static final Type<ToggleStandPayload> TYPE = new Type<>(StandsMod.id("toggle"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ToggleStandPayload> CODEC = StreamCodec.unit(new ToggleStandPayload());

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
