package dev.aero.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

public final class Smp {
    private static final int CHUNK_RADIUS = 8;
    private static final int MAX_BOXES = 512;
    private static final int EAT_AT_FOOD = 14;

    private record Box(BlockPos pos, int color) {}

    private final List<Box> storage = new ArrayList<>();
    private int scanTimer;
    private int totemCooldown;
    private int slotBeforeEating = -1;
    private boolean dead;
    public static BlockPos deathPos;
    public static String deathDimension;

    public void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.interactionManager == null) {
            stopEating(client);
            storage.clear();
            scanTimer = 0;
            return;
        }
        trackDeath(client, player);
        if (player.getHealth() <= 0) {
            stopEating(client);
            return;
        }
        Config config = AeroClient.config;
        if (config.autoTotem) autoTotem(client, player);
        if (config.autoEat) autoEat(client, player);
        else stopEating(client);
        if (config.autoTool && slotBeforeEating < 0) autoTool(client, player);
        if (config.storageEsp) storageEsp(client, player);
    }

    private void trackDeath(MinecraftClient client, ClientPlayerEntity player) {
        boolean nowDead = player.getHealth() <= 0;
        if (nowDead && !dead) {
            deathPos = BlockPos.ofFloored(player.getX(), player.getY(), player.getZ());
            deathDimension = client.world.getRegistryKey().getValue().getPath();
        }
        dead = nowDead;
    }

    private void autoTotem(MinecraftClient client, ClientPlayerEntity player) {
        if (totemCooldown > 0) { totemCooldown--; return; }
        if (client.currentScreen != null || player.currentScreenHandler != player.playerScreenHandler) return;
        if (player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        for (int i = 0; i < 36; i++) {
            if (!player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) continue;
            int screenSlot = i < 9 ? 36 + i : i;
            // Button 40 swaps the clicked slot with the offhand.
            client.interactionManager.clickSlot(player.playerScreenHandler.syncId, screenSlot, 40,
                    SlotActionType.SWAP, player);
            totemCooldown = 5;
            return;
        }
    }

    private static boolean isSafeFood(ItemStack stack) {
        return stack.get(DataComponentTypes.FOOD) != null
                && !stack.isOf(Items.ROTTEN_FLESH) && !stack.isOf(Items.SPIDER_EYE)
                && !stack.isOf(Items.POISONOUS_POTATO) && !stack.isOf(Items.PUFFERFISH)
                && !stack.isOf(Items.CHICKEN) && !stack.isOf(Items.SUSPICIOUS_STEW)
                && !stack.isOf(Items.CHORUS_FRUIT) && !stack.isOf(Items.GOLDEN_APPLE)
                && !stack.isOf(Items.ENCHANTED_GOLDEN_APPLE);
    }

    private void autoEat(MinecraftClient client, ClientPlayerEntity player) {
        int food = player.getHungerManager().getFoodLevel();
        if (slotBeforeEating >= 0) {
            ItemStack held = player.getInventory().getStack(player.getInventory().getSelectedSlot());
            if (client.currentScreen != null || food >= 18 || !isSafeFood(held)) stopEating(client);
            else eat(client, player);
            return;
        }
        if (food > EAT_AT_FOOD || client.currentScreen != null || player.isUsingItem()
                || client.options.attackKey.isPressed()) return;
        for (int i = 0; i < 9; i++) {
            if (!isSafeFood(player.getInventory().getStack(i))) continue;
            slotBeforeEating = player.getInventory().getSelectedSlot();
            player.getInventory().setSelectedSlot(i);
            eat(client, player);
            return;
        }
    }

    private void eat(MinecraftClient client, ClientPlayerEntity player) {
        // interactItem never opens the block in front; the held key keeps the use going.
        client.options.useKey.setPressed(true);
        if (!player.isUsingItem()) client.interactionManager.interactItem(player, Hand.MAIN_HAND);
    }

    private void stopEating(MinecraftClient client) {
        if (slotBeforeEating < 0) return;
        client.options.useKey.setPressed(false);
        if (client.player != null) client.player.getInventory().setSelectedSlot(slotBeforeEating);
        slotBeforeEating = -1;
    }

    private void autoTool(MinecraftClient client, ClientPlayerEntity player) {
        if (client.currentScreen != null || !client.options.attackKey.isPressed()) return;
        if (!(client.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockState state = client.world.getBlockState(hit.getBlockPos());
        int best = player.getInventory().getSelectedSlot();
        float bestSpeed = player.getInventory().getStack(best).getMiningSpeedMultiplier(state);
        for (int i = 0; i < 9; i++) {
            float speed = player.getInventory().getStack(i).getMiningSpeedMultiplier(state);
            if (speed > bestSpeed) { best = i; bestSpeed = speed; }
        }
        player.getInventory().setSelectedSlot(best);
    }

    private void storageEsp(MinecraftClient client, ClientPlayerEntity player) {
        if (scanTimer-- <= 0) {
            scanTimer = 20;
            scan(client, player);
        }
        try (var scope = client.newGizmoScope()) {
            for (Box box : storage) {
                GizmoDrawing.box(box.pos(), DrawStyle.stroked(box.color())).ignoreOcclusion();
            }
        }
    }

    private void scan(MinecraftClient client, ClientPlayerEntity player) {
        storage.clear();
        int centerX = (int) Math.floor(player.getX()) >> 4;
        int centerZ = (int) Math.floor(player.getZ()) >> 4;
        for (int x = centerX - CHUNK_RADIUS; x <= centerX + CHUNK_RADIUS; x++) {
            for (int z = centerZ - CHUNK_RADIUS; z <= centerZ + CHUNK_RADIUS; z++) {
                WorldChunk chunk = client.world.getChunkManager().getWorldChunk(x, z);
                if (chunk == null) continue;
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    int color = colorFor(entity);
                    if (color == 0) continue;
                    storage.add(new Box(entity.getPos(), color));
                    if (storage.size() >= MAX_BOXES) return;
                }
            }
        }
    }

    private static int colorFor(BlockEntity entity) {
        if (entity instanceof ShulkerBoxBlockEntity) return 0xFFFF55FF;
        if (entity instanceof EnderChestBlockEntity) return 0xFFAA00FF;
        if (entity instanceof ChestBlockEntity) return 0xFFFFAA00;
        if (entity instanceof BarrelBlockEntity) return 0xFFC08040;
        return 0;
    }
}
