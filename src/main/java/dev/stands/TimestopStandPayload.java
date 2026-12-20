package dev.stands;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record TimestopStandPayload() implements CustomPacketPayload {
	public static final Type<TimestopStandPayload> TYPE = new Type<>(StandsMod.id("timestop"));
	public static final StreamCodec<RegistryFriendlyByteBuf, TimestopStandPayload> CODEC = StreamCodec.unit(new TimestopStandPayload());

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
