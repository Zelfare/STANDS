package dev.stands.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.stands.StandEntity;
import dev.stands.StandsMod;
import dev.stands.SoundSettingsPayload;
import dev.stands.ThrowStandPayload;
import dev.stands.TimestopStandPayload;
import dev.stands.ToggleStandPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;

public class StandsClient implements ClientModInitializer {
	private static KeyMapping summonKey;
	private static KeyMapping timestopKey;
	private static KeyMapping throwKey;
	private static KeyMapping settingsKey;

	private boolean jumpWasDown;
	private int lastJumpPress = -100;

	@Override
	public void onInitializeClient() {
		StandsConfig.load();

		// The stand is an armor stand wearing the Star Platinum model, so vanilla draws it.
		ResourceKey<EntityRendererProvider<?>> key = ResourceKey.create(
				ClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(StandsMod.STAND_ENTITY));
		EntityRendererProvider<StandEntity> provider = ArmorStandRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, key, provider);

		// These are normal Minecraft keybinds: Options > Controls > Stands.
		// Click one, then press ANY key or mouse button (Mouse 4 / Mouse 5 work).
		KeyMapping.Category cat = KeyMapping.Category.register(StandsMod.id("main"));
		summonKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.stands.summon", InputConstants.KEY_R, cat));
		timestopKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.stands.timestop", InputConstants.UNKNOWN.getValue(), cat)); // unbound until you set it
		throwKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.stands.throw", InputConstants.UNKNOWN.getValue(), cat));       // optional extra way to throw
		settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.stands.settings", InputConstants.KEY_K, cat));

		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			if (ClientPlayNetworking.canSend(SoundSettingsPayload.TYPE)) {
				ClientPlayNetworking.send(StandsConfig.get().toPayload());
			}
		});

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.player == null || mc.getConnection() == null) return;

			while (summonKey.consumeClick()) ClientPlayNetworking.send(new ToggleStandPayload());
			while (timestopKey.consumeClick()) ClientPlayNetworking.send(new TimestopStandPayload());
			while (throwKey.consumeClick()) ClientPlayNetworking.send(new ThrowStandPayload());
			while (settingsKey.consumeClick()) mc.gui.setScreen(new StandsSettingsScreen(null));

			// Double tap space (with the stand out) = throw. The server ignores it otherwise.
			boolean down = mc.options.keyJump.isDown();
			if (down && !jumpWasDown) {
				int now = mc.player.tickCount;
				if (now - lastJumpPress <= 8) {
					ClientPlayNetworking.send(new ThrowStandPayload());
					lastJumpPress = -100;
				} else {
					lastJumpPress = now;
				}
			}
			jumpWasDown = down;
		});
	}
}
