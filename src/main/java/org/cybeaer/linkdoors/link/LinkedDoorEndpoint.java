package org.cybeaer.linkdoors.link;

import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public record LinkedDoorEndpoint(RegistryKey<World> dimension, BlockPos lowerPos) {
}
