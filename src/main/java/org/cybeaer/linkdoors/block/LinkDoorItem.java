package org.cybeaer.linkdoors.block;

import org.cybeaer.linkdoors.link.LinkDoorPairing;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.TallBlockItem;
import net.minecraft.world.World;

public class LinkDoorItem extends TallBlockItem {
	public LinkDoorItem(LinkDoorBlock block, Item.Settings settings) {
		super(block, settings);
	}

	@Override
	public void onCraftByPlayer(ItemStack stack, World world, PlayerEntity player) {
		super.onCraftByPlayer(stack, world, player);
		LinkDoorPairing.ensurePairId(stack);
	}
}
