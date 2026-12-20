package dev.stands;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The player's chosen sounds (sound event ids), sent from the settings screen. */
public record SoundSettingsPayload(String punch, String throwSound, String timestop) implements CustomPacketPayload {
	public static final String DEFAULT_PUNCH = "minecraft:entity.player.attack.strong";
	public static final String DEFAULT_THROW = "minecraft:entity.wind_charge.wind_burst";
	public static final String DEFAULT_TIMESTOP = "minecraft:block.beacon.deactivate";

	public static final Type<SoundSettingsPayload> TYPE = new Type<>(StandsMod.id("sound_settings"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SoundSettingsPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, SoundSettingsPayload::punch,
			ByteBufCodecs.STRING_UTF8, SoundSettingsPayload::throwSound,
			ByteBufCodecs.STRING_UTF8, SoundSettingsPayload::timestop,
			SoundSettingsPayload::new);

	public static SoundSettingsPayload defaults() {
		return new SoundSettingsPayload(DEFAULT_PUNCH, DEFAULT_THROW, DEFAULT_TIMESTOP);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
