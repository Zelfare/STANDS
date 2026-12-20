package dev.stands;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public class StandsMod implements ModInitializer {
	public static final String MOD_ID = "stands";

	public static EntityType<StandEntity> STAND_ENTITY;
	public static Item STAND_ARROW;

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id("stand_arrow"));
		STAND_ARROW = Registry.register(BuiltInRegistries.ITEM, itemKey,
				new StandArrowItem(new Item.Properties().setId(itemKey).stacksTo(16)));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(content -> content.accept(STAND_ARROW));

		ResourceKey<EntityType<?>> typeKey = ResourceKey.create(Registries.ENTITY_TYPE, id("stand"));
		STAND_ENTITY = Registry.register(BuiltInRegistries.ENTITY_TYPE, typeKey,
				EntityType.Builder.<StandEntity>of(StandEntity::new, MobCategory.MISC)
						.sized(0.6f, 1.9f).clientTrackingRange(8).build(typeKey));
		FabricDefaultAttributeRegistry.register(STAND_ENTITY, ArmorStand.createAttributes());

		PayloadTypeRegistry.playC2S().register(ToggleStandPayload.TYPE, ToggleStandPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(ThrowStandPayload.TYPE, ThrowStandPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(TimestopStandPayload.TYPE, TimestopStandPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(SoundSettingsPayload.TYPE, SoundSettingsPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(ToggleStandPayload.TYPE, (p, ctx) -> StandManager.toggle(ctx.player()));
		ServerPlayNetworking.registerGlobalReceiver(ThrowStandPayload.TYPE, (p, ctx) -> StandManager.throwOwner(ctx.player()));
		ServerPlayNetworking.registerGlobalReceiver(TimestopStandPayload.TYPE, (p, ctx) -> StandManager.startTimestop(ctx.player()));
		ServerPlayNetworking.registerGlobalReceiver(SoundSettingsPayload.TYPE, (p, ctx) -> StandManager.setSounds(ctx.player(), p));

		AttackEntityCallback.EVENT.register(StandManager::onAttack);
		// While time is stopped, everyone except the stand user can't interact.
		UseItemCallback.EVENT.register((player, level, hand) ->
				StandManager.isFrozen(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseBlockCallback.EVENT.register((player, level, hand, hit) ->
				StandManager.isFrozen(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		AttackBlockCallback.EVENT.register((player, level, hand, pos, dir) ->
				StandManager.isFrozen(player) ? InteractionResult.FAIL : InteractionResult.PASS);

		ServerTickEvents.END_SERVER_TICK.register(StandManager::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> StandManager.remove(listener.getPlayer()));
	}
}
