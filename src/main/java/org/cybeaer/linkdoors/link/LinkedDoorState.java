package org.cybeaer.linkdoors.link;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

import org.cybeaer.linkdoors.LinkDoors;

public class LinkedDoorState extends PersistentState {
	private static final String LINKS_KEY = "links";
	private static final String LINK_ID_KEY = "id";
	private static final String FIRST_KEY = "first";
	private static final String SECOND_KEY = "second";
	private static final String PENDING_KEY = "pending";
	private static final String PAIR_ID_KEY = "pair_id";
	private static final String DIMENSION_KEY = "dimension";
	private static final String POS_KEY = "pos";

	private final Map<UUID, LinkedDoorRecord> links = new HashMap<>();
	private final Map<UUID, LinkedDoorEndpoint> pendingByPair = new HashMap<>();

	public static final PersistentState.Type<LinkedDoorState> TYPE = new PersistentState.Type<>(
		LinkedDoorState::new,
		LinkedDoorState::fromNbt,
		null
	);

	public static LinkedDoorState get(MinecraftServer server) {
		return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, LinkDoors.MOD_ID + "_linked_doors");
	}

	private static LinkedDoorState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
		LinkedDoorState state = new LinkedDoorState();

		NbtList linksList = nbt.getList(LINKS_KEY, NbtElement.COMPOUND_TYPE);
		for (int i = 0; i < linksList.size(); i++) {
			NbtCompound entry = linksList.getCompound(i);
			UUID linkId = entry.getUuid(LINK_ID_KEY);
			LinkedDoorEndpoint first = readEndpoint(entry, FIRST_KEY);
			LinkedDoorEndpoint second = readEndpoint(entry, SECOND_KEY);
			state.links.put(linkId, new LinkedDoorRecord(first, second));
		}

		NbtList pendingList = nbt.getList(PENDING_KEY, NbtElement.COMPOUND_TYPE);
		for (int i = 0; i < pendingList.size(); i++) {
			NbtCompound entry = pendingList.getCompound(i);
			UUID pairId = entry.getUuid(PAIR_ID_KEY);
			LinkedDoorEndpoint endpoint = readEndpoint(entry, POS_KEY);
			if (endpoint != null) {
				state.pendingByPair.put(pairId, endpoint);
			}
		}

		return state;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
		NbtList linksList = new NbtList();
		for (Map.Entry<UUID, LinkedDoorRecord> entry : links.entrySet()) {
			NbtCompound linkEntry = new NbtCompound();
			linkEntry.putUuid(LINK_ID_KEY, entry.getKey());
			writeEndpoint(linkEntry, FIRST_KEY, entry.getValue().first());
			writeEndpoint(linkEntry, SECOND_KEY, entry.getValue().second());
			linksList.add(linkEntry);
		}
		nbt.put(LINKS_KEY, linksList);

		NbtList pendingList = new NbtList();
		for (Map.Entry<UUID, LinkedDoorEndpoint> entry : pendingByPair.entrySet()) {
			NbtCompound pendingEntry = new NbtCompound();
			pendingEntry.putUuid(PAIR_ID_KEY, entry.getKey());
			writeEndpoint(pendingEntry, POS_KEY, entry.getValue());
			pendingList.add(pendingEntry);
		}
		nbt.put(PENDING_KEY, pendingList);

		return nbt;
	}

	public void registerPlacedDoor(UUID pairId, ServerWorld world, BlockPos lowerPos) {
		LinkedDoorEndpoint placedEndpoint = new LinkedDoorEndpoint(world.getRegistryKey(), lowerPos.toImmutable());
		LinkedDoorRecord existing = links.get(pairId);
		if (existing != null && existing.isComplete()) {
			return;
		}

		LinkedDoorEndpoint pending = pendingByPair.get(pairId);

		if (pending == null) {
			pendingByPair.put(pairId, placedEndpoint);
			markDirty();
			return;
		}

		if (pending.dimension().equals(placedEndpoint.dimension()) && pending.lowerPos().equals(placedEndpoint.lowerPos())) {
			return;
		}

		links.put(pairId, new LinkedDoorRecord(pending, placedEndpoint));
		pendingByPair.remove(pairId);
		markDirty();
	}

	public LinkedDoorEndpoint findLinkedEndpoint(ServerWorld world, BlockPos lowerPos) {
		for (LinkedDoorRecord record : links.values()) {
			if (!record.isComplete()) {
				continue;
			}
			LinkedDoorEndpoint first = record.first();
			LinkedDoorEndpoint second = record.second();
			if (matches(first, world.getRegistryKey(), lowerPos)) {
				return second;
			}
			if (matches(second, world.getRegistryKey(), lowerPos)) {
				return first;
			}
		}
		return null;
	}

	public boolean isActive(ServerWorld world, BlockPos lowerPos) {
		return findLinkedEndpoint(world, lowerPos) != null;
	}

	public Collection<LinkedDoorRecord> getLinks() {
		return links.values();
	}

	public void unregisterDoor(ServerWorld world, BlockPos lowerPos) {
		UUID removeId = null;
		for (Map.Entry<UUID, LinkedDoorRecord> entry : links.entrySet()) {
			LinkedDoorRecord record = entry.getValue();
			if (matches(record.first(), world.getRegistryKey(), lowerPos) || matches(record.second(), world.getRegistryKey(), lowerPos)) {
				removeId = entry.getKey();
				break;
			}
		}

		if (removeId != null) {
			links.remove(removeId);
			markDirty();
		}

		pendingByPair.entrySet().removeIf(entry -> matches(entry.getValue(), world.getRegistryKey(), lowerPos));
	}

	private static boolean matches(LinkedDoorEndpoint endpoint, RegistryKey<World> dimension, BlockPos lowerPos) {
		return endpoint != null && endpoint.dimension().equals(dimension) && endpoint.lowerPos().equals(lowerPos);
	}

	private static LinkedDoorEndpoint readEndpoint(NbtCompound parent, String key) {
		if (!parent.contains(key, NbtElement.COMPOUND_TYPE)) {
			return null;
		}
		NbtCompound entry = parent.getCompound(key);
		Identifier id = Identifier.tryParse(entry.getString(DIMENSION_KEY));
		if (id == null) {
			return null;
		}
		RegistryKey<World> dimension = RegistryKey.of(RegistryKeys.WORLD, id);
		BlockPos pos = BlockPos.fromLong(entry.getLong(POS_KEY));
		return new LinkedDoorEndpoint(dimension, pos);
	}

	private static void writeEndpoint(NbtCompound parent, String key, LinkedDoorEndpoint endpoint) {
		if (endpoint == null) {
			return;
		}
		NbtCompound entry = new NbtCompound();
		entry.putString(DIMENSION_KEY, endpoint.dimension().getValue().toString());
		entry.putLong(POS_KEY, endpoint.lowerPos().asLong());
		parent.put(key, entry);
	}
}
