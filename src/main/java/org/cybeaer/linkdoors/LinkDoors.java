package org.cybeaer.linkdoors;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.cybeaer.linkdoors.block.LinkDoorBlock;
import org.cybeaer.linkdoors.block.LinkDoorItem;
import org.cybeaer.linkdoors.link.LinkedDoorEndpoint;
import org.cybeaer.linkdoors.link.LinkedDoorRecord;
import org.cybeaer.linkdoors.link.LinkedDoorState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public class LinkDoors implements ModInitializer {
	public static final String MOD_ID = "linkdoors";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final int TELEPORT_DELAY_TICKS = 25;

	public static final LinkDoorBlock LINK_DOOR_BLOCK = Registry.register(
		Registries.BLOCK,
		id("link_door"),
		new LinkDoorBlock(AbstractBlock.Settings.copy(Blocks.DARK_OAK_DOOR))
	);

	public static final Item LINK_DOOR_ITEM = Registry.register(
		Registries.ITEM,
		id("link_door"),
		new LinkDoorItem(LINK_DOOR_BLOCK, new Item.Settings())
	);

	private final Map<UUID, TeleportTracker> teleportTrackers = new HashMap<>();

	@Override
	public void onInitialize() {
		ServerTickEvents.END_SERVER_TICK.register(this::onEndServerTick);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.REDSTONE).register(entries -> entries.add(LINK_DOOR_ITEM));
		LOGGER.info("LinkDoors initialized");
	}

	private void onEndServerTick(MinecraftServer server) {
		LinkedDoorState linkState = LinkedDoorState.get(server);

		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
			handlePlayerTick(player, linkState);
		}

		spawnPortalParticles(server, linkState);
	}

	private void handlePlayerTick(ServerPlayerEntity player, LinkedDoorState linkState) {
		TeleportTracker tracker = teleportTrackers.computeIfAbsent(player.getUuid(), ignored -> new TeleportTracker());

		LinkedDoorEndpoint currentDoor = findCurrentDoor(player, linkState);
		if (currentDoor == null) {
			tracker.lastTeleportedDoor = null;
			tracker.resetProgress();
			return;
		}

		if (currentDoor.equals(tracker.lastTeleportedDoor)) {
			tracker.resetProgress();
			return;
		}

		if (!currentDoor.equals(tracker.currentDoor)) {
			tracker.currentDoor = currentDoor;
			tracker.progress = 0;
		}

		tracker.progress++;
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 5, 0, true, false, false));

		if (tracker.progress < TELEPORT_DELAY_TICKS) {
			return;
		}

		ServerWorld sourceWorld = player.getServerWorld();
		LinkedDoorEndpoint target = linkState.findLinkedEndpoint(sourceWorld, currentDoor.lowerPos());
		if (target == null) {
			tracker.resetProgress();
			return;
		}

		ServerWorld targetWorld = player.getServer().getWorld(target.dimension());
		if (targetWorld == null) {
			tracker.resetProgress();
			return;
		}

		LinkDoorBlock.setOpen(targetWorld, target.lowerPos(), true);
		Vec3d destination = Vec3d.ofBottomCenter(target.lowerPos()).add(0.0, 0.05, 0.0);
		player.teleport(targetWorld, destination.x, destination.y, destination.z, player.getYaw(), player.getPitch());

		tracker.lastTeleportedDoor = target;
		tracker.resetProgress();
	}

	private LinkedDoorEndpoint findCurrentDoor(ServerPlayerEntity player, LinkedDoorState linkState) {
		ServerWorld world = player.getServerWorld();
		BlockPos feet = BlockPos.ofFloored(player.getPos());
		BlockPos head = feet.up();

		LinkedDoorEndpoint feetDoor = getOpenDoorAt(world, feet, linkState);
		if (feetDoor != null) {
			return feetDoor;
		}

		return getOpenDoorAt(world, head, linkState);
	}

	private LinkedDoorEndpoint getOpenDoorAt(ServerWorld world, BlockPos pos, LinkedDoorState linkState) {
		BlockState state = world.getBlockState(pos);
		if (!LinkDoorBlock.isOpenLinkDoor(state)) {
			return null;
		}

		BlockPos lowerPos = LinkDoorBlock.getLowerPos(state, pos);
		if (!linkState.isActive(world, lowerPos)) {
			return null;
		}
		return new LinkedDoorEndpoint(world.getRegistryKey(), lowerPos);
	}

	private void spawnPortalParticles(MinecraftServer server, LinkedDoorState linkState) {
		for (LinkedDoorRecord record : linkState.getLinks()) {
			if (!record.isComplete()) {
				continue;
			}
			spawnPortalParticlesAt(server, record.first());
			spawnPortalParticlesAt(server, record.second());
		}
	}

	private void spawnPortalParticlesAt(MinecraftServer server, LinkedDoorEndpoint endpoint) {
		ServerWorld world = server.getWorld(endpoint.dimension());
		if (world == null) {
			return;
		}

		BlockState lowerState = world.getBlockState(endpoint.lowerPos());
		if (!LinkDoorBlock.isOpenLinkDoor(lowerState)) {
			return;
		}

		double x = endpoint.lowerPos().getX() + 0.5;
		double y = endpoint.lowerPos().getY() + 1.0;
		double z = endpoint.lowerPos().getZ() + 0.5;
		world.spawnParticles(ParticleTypes.PORTAL, x, y, z, 6, 0.3, 0.7, 0.3, 0.05);
	}

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}

	private static final class TeleportTracker {
		private LinkedDoorEndpoint currentDoor;
		private LinkedDoorEndpoint lastTeleportedDoor;
		private int progress;

		private void resetProgress() {
			this.currentDoor = null;
			this.progress = 0;
		}
	}
}
