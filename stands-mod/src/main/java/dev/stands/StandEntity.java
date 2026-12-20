package dev.stands;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * The stand is an invisible armor stand wearing an item whose model is the Star Platinum
 * model (assets/stands/models/item/star_platinum.json). This reuses vanilla rendering,
 * so there is no custom renderer code that could break between Minecraft versions.
 */
public class StandEntity extends ArmorStand {
	public StandEntity(EntityType<StandEntity> type, Level level) {
		super(type, level);
		this.setNoGravity(true);
		this.setInvulnerable(true);
		this.setInvisible(true);
	}

	public void dress() {
		ItemStack body = new ItemStack(Items.PAPER);
		body.set(DataComponents.ITEM_MODEL, StandsMod.id("star_platinum"));
		this.setItemSlot(EquipmentSlot.HEAD, body);
	}

	// Ghost-like: can't be clicked, pushed or targeted. (No @Override so a rename can't break compiling.)
	public boolean isPickable() { return false; }
	public boolean isPushable() { return false; }
}
