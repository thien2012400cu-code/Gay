package dev.aero.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.WorldChunk;

/** Chat notices for storage-heavy chunks and for the places where players log out. */
public final class BaseFinder {
    private static final int RADIUS = 10;
    private static final int STASH_SIZE = 8;

    private record Seen(String name, BlockPos pos) {}

    private final Set<Long> reported = new HashSet<>();
    private final Map<UUID, Seen> nearby = new HashMap<>();
    private Object world;
    private int timer;

    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null || client.getNetworkHandler() == null) {
            world = null;
            return;
        }
        if (world != client.world) {
            world = client.world;
            reported.clear();
            nearby.clear();
        }
        if (AeroClient.config.logoutSpots) logoutSpots(client);
        else nearby.clear();
        if (AeroClient.config.stashFinder && timer-- <= 0) {
            timer = 40;
            stashes(client);
        }
    }

    private void logoutSpots(MinecraftClient client) {
        nearby.entrySet().removeIf(entry -> {
            if (client.getNetworkHandler().getPlayerListEntry(entry.getKey()) != null) return false;
            say(client, "Logout: " + entry.getValue().name() + " @ " + entry.getValue().pos().toShortString());
            return true;
        });
        for (PlayerEntity other : client.world.getPlayers()) {
            if (other == client.player) continue;
            nearby.put(other.getUuid(), new Seen(other.getName().getString(),
                    BlockPos.ofFloored(other.getX(), other.getY(), other.getZ())));
        }
    }

    private void stashes(MinecraftClient client) {
        int centerX = (int) Math.floor(client.player.getX()) >> 4;
        int centerZ = (int) Math.floor(client.player.getZ()) >> 4;
        for (int x = centerX - RADIUS; x <= centerX + RADIUS; x++) {
            for (int z = centerZ - RADIUS; z <= centerZ + RADIUS; z++) {
                WorldChunk chunk = client.world.getChunkManager().getWorldChunk(x, z);
                if (chunk == null) continue;
                int count = 0;
                BlockPos first = null;
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (entity instanceof ChestBlockEntity || entity instanceof BarrelBlockEntity
                            || entity instanceof ShulkerBoxBlockEntity) {
                        count++;
                        first = entity.getPos();
                    }
                }
                long key = ((long) x << 32) | (z & 0xFFFFFFFFL);
                if (count >= STASH_SIZE && reported.add(key)) {
                    say(client, "Stash: " + count + " containers @ " + first.toShortString());
                }
            }
        }
    }

    private static void say(MinecraftClient client, String message) {
        client.player.sendMessage(Text.literal("[Aero] " + message), false);
    }
}
