package dev.stands.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.stands.SoundSettingsPayload;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import java.nio.file.Files;
import java.nio.file.Path;

/** Saved to .minecraft/config/stands.json (inside Lunar's game folder). */
public final class StandsConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("stands.json");

	public String punch = SoundSettingsPayload.DEFAULT_PUNCH;
	public String throwSound = SoundSettingsPayload.DEFAULT_THROW;
	public String timestop = SoundSettingsPayload.DEFAULT_TIMESTOP;

	private static StandsConfig instance = new StandsConfig();

	public static StandsConfig get() { return instance; }

	public static void load() {
		try {
			if (Files.exists(FILE)) {
				StandsConfig c = GSON.fromJson(Files.readString(FILE), StandsConfig.class);
				if (c != null) instance = c;
			}
		} catch (Exception ignored) {
			instance = new StandsConfig();
		}
	}

	public static void save() {
		try {
			Files.writeString(FILE, GSON.toJson(instance));
		} catch (Exception ignored) {
		}
	}

	public SoundSettingsPayload toPayload() {
		return new SoundSettingsPayload(punch, throwSound, timestop);
	}

	/** Any sound id works, including custom ones from a resource pack (e.g. mypack:ora). */
	public static SoundEvent toEvent(String id, String fallback) {
		try {
			return SoundEvent.createVariableRangeEvent(Identifier.parse(id));
		} catch (RuntimeException e) {
			return SoundEvent.createVariableRangeEvent(Identifier.parse(fallback));
		}
	}
}
