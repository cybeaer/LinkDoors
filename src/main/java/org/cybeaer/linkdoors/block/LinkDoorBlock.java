package org.cybeaer.linkdoors.block;

import java.util.UUID;

import org.cybeaer.linkdoors.link.LinkDoorPairing;
import org.cybeaer.linkdoors.link.LinkedDoorEndpoint;
import org.cybeaer.linkdoors.link.LinkedDoorState;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.BlockSetType;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.world.World;

public class LinkDoorBlock extends DoorBlock {
	public LinkDoorBlock(Settings settings) {
		super(BlockSetType.DARK_OAK, settings);
	}

	@Override
	protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
		ActionResult result = super.onUse(state, world, pos, player, hit);
		if (world.isClient || !(world instanceof ServerWorld serverWorld)) {
			return result;
		}

		BlockPos lowerPos = getLowerPos(state, pos);
		LinkedDoorState linkState = LinkedDoorState.get(serverWorld.getServer());
		LinkedDoorEndpoint linked = linkState.findLinkedEndpoint(serverWorld, lowerPos);
		if (linked == null) {
			return result;
		}

		ServerWorld otherWorld = serverWorld.getServer().getWorld(linked.dimension());
		if (otherWorld == null) {
			return result;
		}

		boolean open = serverWorld.getBlockState(lowerPos).get(OPEN);
		setOpen(serverWorld, lowerPos, open);
		setOpen(otherWorld, linked.lowerPos(), open);
		return result;
	}

	@Override
	public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack itemStack) {
		super.onPlaced(world, pos, state, placer, itemStack);
		if (world.isClient || !(world instanceof ServerWorld serverWorld) || !(placer instanceof PlayerEntity)) {
			return;
		}

		UUID pairId = LinkDoorPairing.getPairId(itemStack);
		if (pairId == null) {
			return;
		}

		BlockPos lowerPos = getLowerPos(state, pos);
		LinkedDoorState.get(serverWorld.getServer()).registerPlacedDoor(pairId, serverWorld, lowerPos);
	}

	@Override
	protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
		if (!(world instanceof ServerWorld serverWorld)) {
			super.onStateReplaced(state, world, pos, newState, moved);
			return;
		}

		if (!state.isOf(newState.getBlock()) && state.get(HALF) == DoubleBlockHalf.LOWER) {
			LinkedDoorState.get(serverWorld.getServer()).unregisterDoor(serverWorld, pos);
		}

		super.onStateReplaced(state, world, pos, newState, moved);
	}

	public static BlockPos getLowerPos(BlockState state, BlockPos pos) {
		return state.get(HALF) == DoubleBlockHalf.LOWER ? pos : pos.down();
	}

	public static void setOpen(World world, BlockPos lowerPos, boolean open) {
		BlockState lowerState = world.getBlockState(lowerPos);
		if (!(lowerState.getBlock() instanceof LinkDoorBlock) || lowerState.get(HALF) != DoubleBlockHalf.LOWER) {
			return;
		}
		BlockPos upperPos = lowerPos.up();
		BlockState upperState = world.getBlockState(upperPos);
		if (!(upperState.getBlock() instanceof LinkDoorBlock) || upperState.get(HALF) != DoubleBlockHalf.UPPER) {
			return;
		}

		world.setBlockState(lowerPos, lowerState.with(OPEN, open), Block.NOTIFY_LISTENERS);
		world.setBlockState(upperPos, upperState.with(OPEN, open), Block.NOTIFY_LISTENERS);

		if (world instanceof ServerWorld serverWorld) {
			serverWorld.playSound(null, lowerPos, open ? SoundEvents.BLOCK_WOODEN_DOOR_OPEN : SoundEvents.BLOCK_WOODEN_DOOR_CLOSE, SoundCategory.BLOCKS, 1.0F, 1.0F);
		}
	}

	public static boolean isOpenLinkDoor(BlockState state) {
		return state.getBlock() instanceof LinkDoorBlock && state.contains(OPEN) && state.get(OPEN);
	}
}
