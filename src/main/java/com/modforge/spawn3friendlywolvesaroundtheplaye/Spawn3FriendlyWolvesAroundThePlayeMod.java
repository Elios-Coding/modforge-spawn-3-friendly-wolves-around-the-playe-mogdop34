package com.modforge.spawn3friendlywolvesaroundtheplaye;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public class Spawn3FriendlyWolvesAroundThePlayeMod implements ModInitializer {
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(
            "spawn-3-friendly-wolves-around-the-playe-mogdop34"
    );

    private static final int COOLDOWN_TICKS = 20 * 8;
    private static final Map<UUID, Integer> cooldownTicks = new HashMap<>();

    @Override
    public void onInitialize() {
        try {
            ServerTickEvents.END_SERVER_TICK.register(server -> {
                try {
                    // Decrement cooldowns
                    if (!cooldownTicks.isEmpty()) {
                        Iterator<Map.Entry<UUID, Integer>> it = cooldownTicks.entrySet().iterator();
                        while (it.hasNext()) {
                            Map.Entry<UUID, Integer> e = it.next();
                            int v = e.getValue().intValue() - 1;
                            if (v <= 0) {
                                it.remove();
                            } else {
                                e.setValue(Integer.valueOf(v));
                            }
                        }
                    }

                    for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                        if (player == null || player.isRemoved()) {
                            continue;
                        }

                        // Must be sneaking and holding a bone in main hand
                        if (!player.isSneaking()) {
                            continue;
                        }
                        if (!player.getMainHandStack().isOf(Items.BONE)) {
                            continue;
                        }

                        UUID id = player.getUuid();
                        if (cooldownTicks.containsKey(id)) {
                            continue;
                        }

                        // Yarn mappings can vary; use getEntityWorld() and guard the cast.
                        ServerWorld serverWorld;
                        try {
                            if (!(player.getEntityWorld() instanceof ServerWorld sw)) {
                                continue;
                            }
                            serverWorld = sw;
                        } catch (Throwable t) {
                            LOGGER.error("Failed to get ServerWorld from player entity world.", t);
                            continue;
                        }

                        spawnThreeFriendlyWolves(serverWorld, player);
                        cooldownTicks.put(id, Integer.valueOf(COOLDOWN_TICKS));
                    }
                } catch (Throwable t) {
                    LOGGER.error("Error during END_SERVER_TICK handler.", t);
                }
            });
        } catch (Throwable t) {
            LOGGER.error("Failed to initialize mod.", t);
        }
    }

    private static void spawnThreeFriendlyWolves(ServerWorld serverWorld, ServerPlayerEntity player) {
        try {
            double px = player.getX();
            double py = player.getY();
            double pz = player.getZ();

            // Simple fixed offsets around the player; avoids relying on random APIs.
            Vec3d[] offsets = new Vec3d[] {
                    new Vec3d(2.0, 0.0, 0.0),
                    new Vec3d(-2.0, 0.0, 0.0),
                    new Vec3d(0.0, 0.0, 2.0)
            };

            int spawned = 0;
            for (Vec3d o : offsets) {
                double x = px + o.x;
                double y = py;
                double z = pz + o.z;

                try {
                    // Avoid EntityType#create/spawn overloads; use constructor + spawnEntity.
                    WolfEntity wolf = new WolfEntity(EntityType.WOLF, serverWorld);
                    wolf.refreshPositionAndAngles(x, y, z, 0f, 0f);
                    // Avoid unstable setTame/setTamed APIs.
                    wolf.setOwner(player);

                    if (serverWorld.spawnEntity(wolf)) {
                        spawned++;
                    }
                } catch (Throwable t) {
                    LOGGER.error("Failed to spawn/assign owner to a wolf.", t);
                }
            }

            if (spawned > 0) {
                try {
                    serverWorld.spawnParticles(ParticleTypes.HEART, px, py + 1.0, pz, 8, 0.6, 0.6, 0.6, 0.0);
                } catch (Throwable t) {
                    LOGGER.error("Failed to spawn particles.", t);
                }
            }
        } catch (Throwable t) {
            LOGGER.error("Error while spawning friendly wolves.", t);
        }
    }
}
