package dev.stands;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Right click to awaken your stand. One per player. */
public class StandArrowItem extends Item {
	public StandArrowItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer sp) {
			if (StandManager.hasStand(sp)) {
				sp.sendSystemMessage(Component.literal("You already have a stand."), true);
				return InteractionResult.FAIL;
			}
			StandManager.grant(sp);
			player.getItemInHand(hand).consume(1, player);
			sp.hurtServer(serverLevel, serverLevel.damageSources().magic(), 2.0f);
			serverLevel.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 0.6f);
			sp.sendSystemMessage(Component.literal("Star Platinum awakens. Press R to summon it."), true);
		}
		return InteractionResult.SUCCESS;
	}
}
