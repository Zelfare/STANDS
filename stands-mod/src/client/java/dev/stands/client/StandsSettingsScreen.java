package dev.stands.client;

import dev.stands.SoundSettingsPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

public class StandsSettingsScreen extends Screen {
	private static final String[] LABELS = {"Punch sound", "Throw sound", "Time stop sound"};
	private static final String[] DEFAULTS = {
			SoundSettingsPayload.DEFAULT_PUNCH, SoundSettingsPayload.DEFAULT_THROW, SoundSettingsPayload.DEFAULT_TIMESTOP};
	private static final String[] PRESETS = {
			"minecraft:entity.player.attack.strong",
			"minecraft:entity.player.attack.crit",
			"minecraft:entity.iron_golem.attack",
			"minecraft:entity.generic.explode",
			"minecraft:entity.wind_charge.wind_burst",
			"minecraft:entity.firework_rocket.blast",
			"minecraft:entity.lightning_bolt.thunder",
			"minecraft:entity.warden.sonic_boom",
			"minecraft:entity.blaze.shoot",
			"minecraft:block.beacon.deactivate",
			"minecraft:block.beacon.power_select",
			"minecraft:block.bell.resonate"};

	private final @Nullable Screen parent;
	private final String[] values = new String[3];
	private final EditBox[] boxes = new EditBox[3];

	public StandsSettingsScreen(@Nullable Screen parent) {
		super(Component.literal("Stands Settings"));
		this.parent = parent;
		StandsConfig c = StandsConfig.get();
		values[0] = c.punch;
		values[1] = c.throwSound;
		values[2] = c.timestop;
	}

	@Override
	protected void init() {
		StringWidget title = new StringWidget(this.title, this.font);
		title.setPosition(this.width / 2 - title.getWidth() / 2, this.height / 2 - 100);
		this.addRenderableWidget(title);

		int left = this.width / 2 - 150;
		int y = this.height / 2 - 75;
		for (int i = 0; i < 3; i++) {
			final int idx = i;
			StringWidget label = new StringWidget(Component.literal(LABELS[i] + "  (sound id)"), this.font);
			label.setPosition(left, y);
			this.addRenderableWidget(label);

			EditBox box = new EditBox(this.font, left, y + 12, 150, 20, Component.literal(LABELS[i]));
			box.setMaxLength(128);
			box.setValue(values[i]);
			box.setResponder(v -> values[idx] = v);
			boxes[i] = this.addRenderableWidget(box);

			this.addRenderableWidget(Button.builder(Component.literal("Preset"), b -> cycle(idx))
					.pos(left + 155, y + 12).size(50, 20).build());
			this.addRenderableWidget(Button.builder(Component.literal("Play"), b -> preview(idx))
					.pos(left + 210, y + 12).size(40, 20).build());
			y += 38;
		}

		this.addRenderableWidget(Button.builder(Component.literal("Reset"), b -> {
			for (int i = 0; i < 3; i++) {
				values[i] = DEFAULTS[i];
				boxes[i].setValue(DEFAULTS[i]);
			}
		}).pos(left, y + 5).size(120, 20).build());
		this.addRenderableWidget(Button.builder(Component.literal("Save & Close"), b -> {
			save();
			this.onClose();
		}).pos(left + 130, y + 5).size(120, 20).build());
	}

	private void cycle(int i) {
		int next = 0;
		for (int p = 0; p < PRESETS.length; p++) {
			if (PRESETS[p].equals(values[i])) { next = (p + 1) % PRESETS.length; break; }
		}
		values[i] = PRESETS[next];
		boxes[i].setValue(PRESETS[next]);
	}

	private void preview(int i) {
		Minecraft.getInstance().getSoundManager()
				.play(SimpleSoundInstance.forUI(StandsConfig.toEvent(values[i], DEFAULTS[i]), 1.0F, 1.0F));
	}

	private void save() {
		StandsConfig c = StandsConfig.get();
		c.punch = values[0].trim();
		c.throwSound = values[1].trim();
		c.timestop = values[2].trim();
		StandsConfig.save();
		if (ClientPlayNetworking.canSend(SoundSettingsPayload.TYPE)) {
			ClientPlayNetworking.send(c.toPayload());
		}
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}
}
