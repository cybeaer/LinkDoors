package org.cybeaer.linkdoors.link;

import java.util.UUID;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;

public final class LinkDoorPairing {
	private static final String ROOT_KEY = "linkdoors";
	private static final String PAIR_ID_KEY = "pair_id";

	private LinkDoorPairing() {
	}

	public static UUID ensurePairId(ItemStack stack) {
		UUID existing = getPairId(stack);
		if (existing != null) {
			return existing;
		}

		UUID created = UUID.randomUUID();
		setPairId(stack, created);
		return created;
	}

	public static UUID getPairId(ItemStack stack) {
		NbtComponent customData = stack.get(DataComponentTypes.CUSTOM_DATA);
		if (customData == null) {
			return null;
		}

		NbtCompound root = customData.copyNbt();
		if (!root.contains(ROOT_KEY, NbtElement.COMPOUND_TYPE)) {
			return null;
		}

		NbtCompound linkdoors = root.getCompound(ROOT_KEY);
		if (!linkdoors.contains(PAIR_ID_KEY, NbtElement.STRING_TYPE)) {
			return null;
		}

		String value = linkdoors.getString(PAIR_ID_KEY);
		try {
			return UUID.fromString(value);
		} catch (IllegalArgumentException ignored) {
			return null;
		}
	}

	public static void setPairId(ItemStack stack, UUID pairId) {
		NbtComponent customData = stack.get(DataComponentTypes.CUSTOM_DATA);
		NbtCompound root = customData == null ? new NbtCompound() : customData.copyNbt();
		NbtCompound linkdoors = root.contains(ROOT_KEY, NbtElement.COMPOUND_TYPE) ? root.getCompound(ROOT_KEY) : new NbtCompound();
		linkdoors.putString(PAIR_ID_KEY, pairId.toString());
		root.put(ROOT_KEY, linkdoors);
		stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(root));
	}
}
