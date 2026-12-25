package dev.aero.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/** DonutSMP base hunting. Reads only what the server has already sent to the client. */
public final class Donut {
    private static final int RADIUS = 8;
    private static final int DIAMETER = RADIUS * 2 + 1;

    private record Sus(int chunkX, int chunkZ) {}

    private final List<BlockPos> spawners = new ArrayList<>();
    private final Set<BlockPos> reportedSpawners = new HashSet<>();
    private final Set<Sus> susChunks = new HashSet<>();
    private Object world;
    private int spawnerTimer;
    private int cursor;

    public void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.getNetworkHandler() == null) {
            world = null;
            return;
        }
        if (world != client.world) {
            world = client.world;
            spawners.clear();
            reportedSpawners.clear();
            susChunks.clear();
            spawnerTimer = 0;
        }
        Config config = AeroClient.config;
        if (config.playerAlarm && alarm(client, player)) return;
        if (config.spawnerEsp && spawnerTimer-- <= 0) {
            spawnerTimer = 20;
            scanSpawners(client, player);
        }
        if (config.susChunks) scanOneChunk(client, player);
        draw(client, player);
    }

    private boolean alarm(MinecraftClient client, ClientPlayerEntity player) {
        for (PlayerEntity other : client.world.getPlayers()) {
            if (other == player) continue;
            String message = "Aero alarm: " + other.getName().getString() + " @ "
                    + BlockPos.ofFloored(other.getX(), other.getY(), other.getZ()).toShortString();
            // One shot, so rejoining near the same player does not loop.
            AeroClient.config.playerAlarm = false;
            AeroClient.saveConfig();
            client.getNetworkHandler().getConnection().disconnect(Text.literal(message));
            return true;
        }
        return false;
    }

    private void scanSpawners(MinecraftClient client, ClientPlayerEntity player) {
        spawners.clear();
        int centerX = (int) Math.floor(player.getX()) >> 4;
        int centerZ = (int) Math.floor(player.getZ()) >> 4;
        for (int x = centerX - RADIUS; x <= centerX + RADIUS; x++) {
            for (int z = centerZ - RADIUS; z <= centerZ + RADIUS; z++) {
                WorldChunk chunk = client.world.getChunkManager().getWorldChunk(x, z);
                if (chunk == null) continue;
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (!(entity instanceof MobSpawnerBlockEntity)) continue;
                    spawners.add(entity.getPos());
                    if (reportedSpawners.add(entity.getPos())) {
                        player.sendMessage(Text.literal("[Aero] Spawner @ " + entity.getPos().toShortString()), false);
                    }
                }
            }
        }
    }

    private void scanOneChunk(MinecraftClient client, ClientPlayerEntity player) {
        int x = ((int) Math.floor(player.getX()) >> 4) - RADIUS + cursor % DIAMETER;
        int z = ((int) Math.floor(player.getZ()) >> 4) - RADIUS + cursor / DIAMETER;
        cursor = (cursor + 1) % (DIAMETER * DIAMETER);
        WorldChunk chunk = client.world.getChunkManager().getWorldChunk(x, z);
        if (chunk == null || susChunks.contains(new Sus(x, z))) return;
        String reasons = SusScan.check(client.world, chunk);
        if (!reasons.isEmpty() && susChunks.add(new Sus(x, z))) {
            player.sendMessage(Text.literal("[Aero] Sus chunk @ " + (x * 16 + 8) + " " + (z * 16 + 8)
                    + ": " + reasons), false);
        }
    }

    private void draw(MinecraftClient client, ClientPlayerEntity player) {
        Config config = AeroClient.config;
        try (var scope = client.newGizmoScope()) {
            if (config.spawnerEsp) {
                for (BlockPos pos : spawners) {
                    GizmoDrawing.box(pos, DrawStyle.stroked(0xFFFF2222)).ignoreOcclusion();
                }
            }
            if (config.susChunks) {
                for (Sus sus : susChunks) {
                    double x = sus.chunkX() * 16;
                    double z = sus.chunkZ() * 16;
                    GizmoDrawing.box(new Box(x, 63, z, x + 16, 64, z + 16),
                            DrawStyle.stroked(0xFF22FF88)).ignoreOcclusion();
                }
            }
            if (config.tracers) {
                Vec3d start = player.getEyePos().add(player.getRotationVec(1f));
                for (PlayerEntity other : client.world.getPlayers()) {
                    if (other == player) continue;
                    Vec3d end = new Vec3d(other.getX(), other.getY() + 1, other.getZ());
                    GizmoDrawing.line(start, end, 0xFFFF5555).ignoreOcclusion();
                }
            }
        }
    }
}
